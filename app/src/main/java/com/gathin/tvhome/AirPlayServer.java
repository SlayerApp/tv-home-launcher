package com.gathin.tvhome;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

/** The bundled receiver stays an independent, user-installed application. */
final class AirPlayServer {
    static final String PACKAGE = "io.github.jqssun.airplay";
    static final String ASSET = "airplay/AirPlay-Server.apk";
    static final String SHA256 = "b8c7c595ed93f91562feedce92c27800f08f9c84df424f6ac2045e82324cf2a4";
    static final long BYTES = 27335496L;
    static final int VERSION = 36;

    private AirPlayServer() {}

    static boolean supported() {
        for (String abi : Build.SUPPORTED_ABIS) {
            if ("arm64-v8a".equals(abi) || "armeabi-v7a".equals(abi) || "x86_64".equals(abi)) return true;
        }
        return false;
    }

    static boolean installed(Context context) {
        try {
            context.getPackageManager().getApplicationInfo(PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException absent) {
            return false;
        }
    }

    static void open(AppleUi settings) {
        if (installed(settings)) settings.openPackage(PACKAGE);
        else settings.open(new Intent(settings, AirPlayActivity.class));
    }
}
