package com.gathin.tvhome;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;

/** Only reachable from Settings → AirPlay, when the receiver is missing. */
public final class AirPlayActivity extends ApkInstallActivity {
    private LinearLayout receiverRow;
    private TextView action;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        screen("AirPlay");
        previewLabel.setText("AirPlay Server");
        action = text("", 15, 0xff737c8d);
        receiverRow = row("AirPlay Server", action);
        receiverRow.setOnClickListener(v -> install());
        addStatus();
        status.setText(R.string.airplay_info);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!isAlive()) return;
        boolean installed = AirPlayServer.installed(this);
        action.setText(installed ? R.string.airplay_open : R.string.airplay_install);
        receiverRow.setContentDescription("AirPlay Server, " + action.getText());
        if (installed) status.setText(R.string.airplay_ready);
    }

    @Override void install() {
        if (busy) return;
        if (AirPlayServer.installed(this)) {
            openPackage(AirPlayServer.PACKAGE);
        } else if (!AirPlayServer.supported()) {
            status.setText(R.string.airplay_unsupported);
        } else if (requestInstallPermission(R.string.airplay_allow)) {
            setBusy(true);
            status.setText(R.string.airplay_checking);
            work.execute(() -> {
                try {
                    File file = LauncherUpdates.unpackAirPlay(getApplicationContext());
                    runOnUiThread(() -> startInstaller(file));
                } catch (SecurityException failure) {
                    runOnUiThread(() -> showError(R.string.airplay_invalid));
                } catch (IOException failure) {
                    runOnUiThread(() -> showError(R.string.airplay_failed));
                }
            });
        }
    }

    @Override void installFinished() {
        status.setText(AirPlayServer.installed(this) ? R.string.airplay_ready : R.string.airplay_retry);
        receiverRow.requestFocus();
    }

    @Override void enableActions(boolean enabled) {
        receiverRow.setEnabled(enabled);
    }
}
