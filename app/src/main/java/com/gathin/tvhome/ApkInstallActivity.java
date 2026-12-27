package com.gathin.tvhome;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.FileProvider;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shared Android confirmation flow for two independent settings screens. */
abstract class ApkInstallActivity extends AppleUi {
    private static final int INSTALL_APK = 1;
    private static final int ALLOW_INSTALLS = 2;
    private static final String APK_MIME = "application/vnd.android.package-archive";

    final ExecutorService work = Executors.newSingleThreadExecutor();
    TextView status;
    private File installerFile;
    private boolean resumeInstall;
    boolean busy;
    boolean resumed;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (!LauncherRelease.PACKAGE_NAME.equals(getPackageName())) finish();
    }

    void addStatus() {
        status = text("", 16, 0xff404b5c);
        status.setPadding(dp(12), dp(12), dp(12), 0);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        rows.addView(status);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (resumeInstall) {
            resumeInstall = false;
            install();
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

    abstract void install();
    abstract void installFinished();
    abstract void enableActions(boolean enabled);

    boolean requestInstallPermission(int explanation) {
        if (getPackageManager().canRequestPackageInstalls()) return true;
        Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.fromParts("package", getPackageName(), null));
        ActivityInfo handler = systemHandler(settings);
        // Some TV builds handle source approval in the system installer itself.
        if (handler == null) return true;
        settings.setClassName(handler.packageName, handler.name);
        status.setText(explanation);
        try {
            startActivityForResult(settings, ALLOW_INSTALLS);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            showError(R.string.launcher_update_installer_unavailable);
        }
        return false;
    }

    @SuppressWarnings("deprecation") // Android TV implementations also expose ACTION_INSTALL_PACKAGE.
    void startInstaller(File file) {
        if (!isAlive() || !resumed) {
            file.delete();
            if (isAlive()) {
                setBusy(false);
                installFinished();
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
            startActivityForResult(intent, INSTALL_APK);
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
        if (request == ALLOW_INSTALLS) {
            resumeInstall = getPackageManager().canRequestPackageInstalls();
        } else if (request == INSTALL_APK) {
            if (installerFile != null) {
                installerFile.delete();
                installerFile = null;
            }
            setBusy(false);
            installFinished();
        }
    }

    boolean isAlive() {
        return !isFinishing() && !isDestroyed();
    }

    void setBusy(boolean running) {
        busy = running;
        enableActions(!running);
    }

    void showError(int message) {
        if (!isAlive()) return;
        setBusy(false);
        status.setText(message);
    }

}
