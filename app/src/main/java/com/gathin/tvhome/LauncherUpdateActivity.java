package com.gathin.tvhome;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.FileProvider;

import org.json.JSONException;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class LauncherUpdateActivity extends AppleUi {
    private static final int INSTALL_UPDATE = 1;
    private static final int INSTALL_AIRPLAY = 2;
    private static final int ALLOW_AIRPLAY = 3;
    private static final String APK_MIME = "application/vnd.android.package-archive";

    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private TextView status;
    private LinearLayout checkRow;
    private LinearLayout installRow;
    private LinearLayout airPlayRow;
    private TextView airPlayLabel;
    private long installedCode;
    private LauncherRelease offer;
    private File installerFile;
    private boolean busy;
    private boolean resumed;
    private boolean continueReceiver;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (!LauncherRelease.PACKAGE_NAME.equals(getPackageName())) {
            finish();
            return;
        }
        screen(getString(R.string.launcher_update_title));
        PackageInfo installed;
        try {
            installed = getPackageManager().getPackageInfo(getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException unavailable) {
            finish();
            return;
        }
        installedCode = LauncherUpdates.versionCode(installed);
        previewLabel.setText(getString(R.string.launcher_update_current, installed.versionName));
        checkRow = row(getString(R.string.launcher_update_check), "›", this::check);
        installRow = row(getString(R.string.launcher_update_install), "›", this::install);
        installRow.setVisibility(View.GONE);
        airPlayLabel = text("›", 15, 0xff737c8d);
        airPlayRow = row("AirPlay Server", airPlayLabel);
        airPlayRow.setOnClickListener(v -> airPlay());
        status = text("", 16, 0xff404b5c);
        status.setPadding(dp(12), dp(12), dp(12), 0);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        rows.addView(status);
        if (getIntent().getBooleanExtra(AirPlayServer.SHOW_RECEIVER, false)) {
            airPlayRow.requestFocus();
            status.setText(AirPlayServer.installed(this) ? R.string.airplay_ready : R.string.airplay_info);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        airPlayLabel.setText(AirPlayServer.installed(this) ? R.string.airplay_open : R.string.airplay_install);
        airPlayRow.setContentDescription("AirPlay Server, " + airPlayLabel.getText());
        if (continueReceiver) {
            continueReceiver = false;
            airPlay();
        }
    }

    @Override protected void onPause() {
        resumed = false;
        super.onPause();
    }

    @Override protected void onDestroy() {
        work.shutdownNow();
        super.onDestroy();
    }

    private void check() {
        if (busy) return;
        offer = null;
        installRow.setVisibility(View.GONE);
        setBusy(true);
        status.setText(R.string.launcher_update_checking);
        work.execute(() -> {
            try {
                LauncherRelease release = LauncherUpdates.check();
                runOnUiThread(() -> showRelease(release));
            } catch (IOException | JSONException | IllegalArgumentException failure) {
                runOnUiThread(() -> showError(R.string.launcher_update_check_failed));
            }
        });
    }

    private void showRelease(LauncherRelease release) {
        if (!isAlive()) return;
        setBusy(false);
        if (!release.isNewerThan(installedCode)) {
            status.setText(R.string.launcher_update_latest);
        } else if (Build.VERSION.SDK_INT < release.minSdk) {
            status.setText(R.string.launcher_update_android_too_old);
        } else {
            offer = release;
            showOffer();
            if (resumed) installRow.requestFocus();
        }
    }

    private void airPlay() {
        if (busy) return;
        if (AirPlayServer.installed(this)) {
            openPackage(AirPlayServer.PACKAGE);
        } else if (!AirPlayServer.supported()) {
            status.setText(R.string.airplay_unsupported);
        } else {
            prepareInstall(INSTALL_AIRPLAY);
        }
    }

    private void install() {
        if (!busy && offer != null) prepareInstall(INSTALL_UPDATE);
    }

    private void prepareInstall(int request) {
        boolean receiver = request == INSTALL_AIRPLAY;
        PackageManager pm = getPackageManager();
        if (!pm.canRequestPackageInstalls()) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.fromParts("package", getPackageName(), null));
            ActivityInfo handler = systemHandler(permission);
            if (handler != null) {
                permission.setClassName(handler.packageName, handler.name);
                status.setText(receiver ? R.string.airplay_allow : R.string.launcher_update_allow_source);
                if (receiver) {
                    try {
                        startActivityForResult(permission, ALLOW_AIRPLAY);
                    } catch (ActivityNotFoundException | SecurityException unavailable) {
                        showError(R.string.launcher_update_installer_unavailable);
                    }
                } else open(permission);
                return;
            }
        }
        LauncherRelease release = offer;
        setBusy(true);
        status.setText(receiver ? R.string.airplay_checking : R.string.launcher_update_downloading);
        work.execute(() -> {
            try {
                File file = receiver ? LauncherUpdates.unpackAirPlay(getApplicationContext())
                        : LauncherUpdates.download(getApplicationContext(), release);
                runOnUiThread(() -> startInstaller(file, request));
            } catch (SecurityException | PackageManager.NameNotFoundException failure) {
                runOnUiThread(() -> showError(receiver ? R.string.airplay_invalid : R.string.launcher_update_validation_failed));
            } catch (IOException failure) {
                runOnUiThread(() -> showError(receiver ? R.string.airplay_failed : R.string.launcher_update_download_failed));
            }
        });
    }

    @SuppressWarnings("deprecation") // Android TV implementations also expose ACTION_INSTALL_PACKAGE.
    private void startInstaller(File file, int request) {
        if (!isAlive() || !resumed) {
            file.delete();
            if (isAlive()) {
                setBusy(false);
                if (request == INSTALL_UPDATE) showOffer();
                else status.setText(R.string.airplay_info);
            }
            return;
        }
        try {
            Uri apk = FileProvider.getUriForFile(this, getPackageName() + ".updates", file);
            Intent intent = new Intent(Intent.ACTION_INSTALL_PACKAGE).setData(apk);
            ActivityInfo installer = systemHandler(intent);
            if (installer == null) {
                intent = new Intent(Intent.ACTION_VIEW).setDataAndType(apk, APK_MIME);
                installer = systemHandler(intent);
            }
            if (installer == null) throw new ActivityNotFoundException();
            intent.setClassName(installer.packageName, installer.name)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    .putExtra(Intent.EXTRA_RETURN_RESULT, true);
            startActivityForResult(intent, request);
            installerFile = file;
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException unavailable) {
            file.delete();
            showError(R.string.launcher_update_installer_unavailable);
        }
    }

    private ActivityInfo systemHandler(Intent intent) {
        var handlers = getPackageManager().queryIntentActivities(intent,
                PackageManager.MATCH_DEFAULT_ONLY | PackageManager.MATCH_SYSTEM_ONLY);
        return handlers.isEmpty() ? null : handlers.get(0).activityInfo;
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == ALLOW_AIRPLAY) {
            continueReceiver = getPackageManager().canRequestPackageInstalls();
            if (!continueReceiver) status.setText(R.string.airplay_allow);
            return;
        }
        if (request != INSTALL_UPDATE && request != INSTALL_AIRPLAY) return;
        if (installerFile != null) {
            installerFile.delete();
            installerFile = null;
        }
        setBusy(false);
        if (request == INSTALL_AIRPLAY) {
            status.setText(AirPlayServer.installed(this) ? R.string.airplay_ready : R.string.airplay_retry);
            airPlayRow.requestFocus();
        } else if (offer != null) showOffer();
    }

    private void showOffer() {
        installRow.setVisibility(View.VISIBLE);
        status.setText(getString(R.string.launcher_update_available, offer.versionName));
    }

    private boolean isAlive() {
        return !isFinishing() && !isDestroyed();
    }

    private void setBusy(boolean running) {
        busy = running;
        checkRow.setEnabled(!running);
        installRow.setEnabled(!running);
        airPlayRow.setEnabled(!running);
    }

    private void showError(int message) {
        if (!isAlive()) return;
        setBusy(false);
        status.setText(message);
    }

    public static final class ApkProvider extends FileProvider {}
}
