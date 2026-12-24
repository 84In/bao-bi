package com.stapimex.baobi.update;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class UpdateServiceTest {

    @Test
    void testSemanticVersionComparison() {
        assertTrue(AppVersion.isNewer("1.0.4", "1.0.3"));
        assertTrue(AppVersion.isNewer("1.0.10", "1.0.9"));
        assertTrue(AppVersion.isNewer("1.1.0", "1.0.99"));
        assertTrue(AppVersion.isNewer("v2.0.0", "1.9.9"));
        assertFalse(AppVersion.isNewer("1.0.3", "1.0.3"));
        assertFalse(AppVersion.isNewer("1.0.2", "1.0.3"));
    }

    @Test
    void testManifestParsingWithEscapesAndVietnamese() {
        String json = """
                {
                  "version": "1.0.4",
                  "file": "StapimexBaoBi-1.0.4.msi",
                  "sha256": "ABCDEF123456",
                  "mandatory": true,
                  "releaseNotes": "- Thêm quản lý người dùng\\n- Tự động cập nhật LAN",
                  "releasedAt": "2026-12-24 09:00:00"
                }
                """;
        UpdateManifest m = UpdateManifest.parse(json, "\\\\192.168.1.109\\baobi-update\\StapimexBaoBi-1.0.4.msi");
        assertEquals("1.0.4", m.version());
        assertEquals("StapimexBaoBi-1.0.4.msi", m.file());
        assertEquals("abcdef123456", m.sha256());
        assertTrue(m.mandatory());
        assertEquals("- Thêm quản lý người dùng\n- Tự động cập nhật LAN", m.releaseNotes());
        assertEquals("2026-12-24 09:00:00", m.releasedAt());
    }

    @Test
    void testFolderShareCheckAndDownloadWithSha256(@TempDir Path shareDir) throws Exception {
        Path fakeMsi = shareDir.resolve("StapimexBaoBi-9.9.9.msi");
        byte[] payload = "FAKE-MSI-BINARY-CONTENT-STAPIMEX-BAOBI".getBytes(StandardCharsets.UTF_8);
        Files.write(fakeMsi, payload);
        String expectedSha = UpdateService.computeSha256(fakeMsi);

        String manifestJson = """
                {
                  "version": "9.9.9",
                  "file": "StapimexBaoBi-9.9.9.msi",
                  "sha256": "%s",
                  "mandatory": false,
                  "releaseNotes": "Bản thử nghiệm tự động cập nhật"
                }
                """.formatted(expectedSha);
        Files.writeString(shareDir.resolve("update.json"), manifestJson, StandardCharsets.UTF_8);

        UpdateService.CheckResult res = UpdateService.checkForUpdate(shareDir.toString(), 5);
        assertEquals(UpdateService.CheckStatus.UPDATE_AVAILABLE, res.status());
        assertTrue(res.hasUpdate());
        assertEquals("9.9.9", res.manifest().version());

        AtomicLong copiedBytes = new AtomicLong(0);
        Path downloaded = UpdateService.downloadInstaller(
                res.manifest(),
                (copied, total, stage) -> copiedBytes.set(copied),
                () -> false
        );
        try {
            assertTrue(Files.exists(downloaded));
            assertEquals(payload.length, Files.size(downloaded));
            assertEquals(payload.length, copiedBytes.get());
        } finally {
            Files.deleteIfExists(downloaded);
        }
    }

    @Test
    void testCorruptedSha256IsRejected(@TempDir Path shareDir) throws Exception {
        Path fakeMsi = shareDir.resolve("StapimexBaoBi-9.9.8.msi");
        Files.writeString(fakeMsi, "CORRUPTED", StandardCharsets.UTF_8);

        String manifestJson = """
                {
                  "version": "9.9.8",
                  "file": "StapimexBaoBi-9.9.8.msi",
                  "sha256": "0000000000000000000000000000000000000000000000000000000000000000"
                }
                """;
        Files.writeString(shareDir.resolve("update.json"), manifestJson, StandardCharsets.UTF_8);

        UpdateService.CheckResult res = UpdateService.checkForUpdate(shareDir.toString(), 5);
        assertTrue(res.hasUpdate());

        assertThrows(IOException.class, () ->
                UpdateService.downloadInstaller(res.manifest(), null, () -> false)
        );
    }

    @Test
    void testUpdatesDirectoryIsOutsidePerUserInstallDir() {
        Path updatesDir = UpdateService.getUpdatesDirectory().toAbsolutePath().normalize();
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            Path defaultInstallDir = Path.of(localAppData, "StapimexBaoBi").toAbsolutePath().normalize();
            assertFalse(
                    updatesDir.startsWith(defaultInstallDir),
                    "Thư mục tải cập nhật không được nằm trong thư mục cài đặt " + defaultInstallDir
            );
        }
    }

    @Test
    void testApplyUpdateScriptFormatting() {
        String script = UpdateService.buildApplyUpdateScript(
                12345L,
                "C:\\Users\\Test\\.stapimex-baobi\\updates\\StapimexBaoBi-1.0.1.msi",
                "C:\\Users\\Test\\AppData\\Local\\StapimexBaoBi\\StapimexBaoBi.exe",
                "C:\\Users\\Test\\.stapimex-baobi\\updates\\update.log",
                "1.0.1"
        );
        assertTrue(script.contains("System.Windows.Forms"));
        assertTrue(script.contains("ProgressBar"));
        assertTrue(script.contains("1.0.1"));
        assertTrue(script.contains("15%"));
        assertTrue(script.contains("msi-install.log"));
        assertTrue(script.contains("/L*v"));
        assertFalse(script.contains("15%%"), "Không được còn dấu %% thừa sau String.formatted()");
    }
}
