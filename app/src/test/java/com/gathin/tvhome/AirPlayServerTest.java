package com.gathin.tvhome;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class AirPlayServerTest {
    @Rule public TemporaryFolder cache = new TemporaryFolder();

    @Test public void originalReceiverPassesOfflineValidation() throws IOException {
        File original = new File("src/main/assets", AirPlayServer.ASSET);
        File copy = cache.newFile();
        try (FileInputStream input = new FileInputStream(original)) {
            LauncherUpdates.copyVerified(input, copy, AirPlayServer.BYTES, AirPlayServer.SHA256);
        }
        assertTrue(copy.length() == AirPlayServer.BYTES);
    }

    @Test public void checksumAndBothSizeLimitsAreEnforced() throws IOException {
        File copy = cache.newFile();
        byte[] bytes = {1, 2, 3};
        for (long size : new long[]{2, 3, 4}) {
            assertThrows(SecurityException.class, () -> LauncherUpdates.copyVerified(
                    new ByteArrayInputStream(bytes), copy, size, AirPlayServer.SHA256));
        }
    }
}
