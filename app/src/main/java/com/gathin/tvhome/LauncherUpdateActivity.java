package com.gathin.tvhome;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.core.content.FileProvider;

import org.json.JSONException;

import java.io.File;
import java.io.IOException;

public final class LauncherUpdateActivity extends ApkInstallActivity {
    private LinearLayout checkRow;
    private LinearLayout installRow;
    private long installedCode;
    private LauncherRelease offer;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        screen(getString(R.string.launcher_update_title));
        PackageInfo installed;
        try {
            installed = getPackageManager().getPackageInfo(getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException unavailable) {
            finish();
            return;
        }
        installedCode = LauncherUpdates.versionCode(installed);
        previewLabel.setText(getString(R.string.launcher_update_current, LauncherRelease.displayName(installed.versionName)));
        checkRow = row(getString(R.string.launcher_update_check), "›", this::check);
        installRow = row(getString(R.string.launcher_update_install), "›", this::install);
        installRow.setVisibility(View.GONE);
        addStatus();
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

    @Override void install() {
        if (busy || offer == null || !requestInstallPermission(R.string.launcher_update_allow_source)) return;
        LauncherRelease release = offer;
        setBusy(true);
        status.setText(R.string.launcher_update_downloading);
        work.execute(() -> {
            try {
                File file = LauncherUpdates.download(getApplicationContext(), release);
                runOnUiThread(() -> startInstaller(file));
            } catch (SecurityException | PackageManager.NameNotFoundException failure) {
                runOnUiThread(() -> showError(R.string.launcher_update_validation_failed));
            } catch (IOException failure) {
                runOnUiThread(() -> showError(R.string.launcher_update_download_failed));
            }
        });
    }

    @Override void installFinished() {
        if (offer != null) showOffer();
    }

    @Override void enableActions(boolean enabled) {
        checkRow.setEnabled(enabled);
        installRow.setEnabled(enabled);
    }

    private void showOffer() {
        installRow.setVisibility(View.VISIBLE);
        status.setText(getString(R.string.launcher_update_available, LauncherRelease.displayName(offer.versionName)));
    }

    public static final class ApkProvider extends FileProvider {}
}
