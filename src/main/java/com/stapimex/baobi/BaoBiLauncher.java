package com.stapimex.baobi;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BaoBiLauncher {

    private static final String MANIFEST_URL = "http://192.168.1.109/baobi/update.json";
    private static final Path BASE_DIR = Paths.get(System.getProperty("user.dir"));
    private static final Path VERSION_FILE = BASE_DIR.resolve("version.txt");
    private static final Path APP_JAR = BASE_DIR.resolve("app").resolve("bao-bi-app.jar");
    private static final Path TEMP_JAR = BASE_DIR.resolve("updates").resolve("bao-bi-app.new.jar");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(APP_JAR.getParent());
        Files.createDirectories(TEMP_JAR.getParent());

        try {
            checkAndUpdate();
        } catch (Exception e) {
            // Mất mạng / server tắt thì vẫn mở bản cũ để không gián đoạn sản xuất
            System.err.println("Bỏ qua cập nhật: " + e.getMessage());
        }

        launchApp();
    }

    private static void checkAndUpdate() throws Exception {
        String localVersion = Files.exists(VERSION_FILE)
                ? Files.readString(VERSION_FILE, StandardCharsets.UTF_8).trim()
                : "0.0.0";

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest req = HttpRequest.newBuilder(URI.create(MANIFEST_URL)).GET().build();
        String json = client.send(req, HttpResponse.BodyHandlers.ofString()).body();

        String remoteVersion = extractJson(json, "version");
        String downloadUrl = extractJson(json, "url");
        String expectedSha = extractJson(json, "sha256").toLowerCase();

        if (remoteVersion == null || remoteVersion.equals(localVersion)) {
            return;
        }

        // 1. Tải bản mới về thư mục tạm
        HttpRequest dlReq = HttpRequest.newBuilder(URI.create(downloadUrl)).GET().build();
        client.send(dlReq, HttpResponse.BodyHandlers.ofFile(TEMP_JAR));

        // 2. Kiểm tra SHA-256 tránh file tải lỗi
        String actualSha = sha256(TEMP_JAR);
        if (!actualSha.equals(expectedSha)) {
            Files.deleteIfExists(TEMP_JAR);
            throw new IOException("SHA-256 không khớp! Mong đợi: " + expectedSha + ", thực tế: " + actualSha);
        }

        // 3. Ghi đè file app chính và lưu version mới
        Files.move(TEMP_JAR, APP_JAR, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        Files.writeString(VERSION_FILE, remoteVersion, StandardCharsets.UTF_8);
    }

    private static void launchApp() throws IOException {
        Path javaExe = BASE_DIR.resolve("jre").resolve("bin").resolve("javaw.exe");
        String javaCmd = Files.exists(javaExe) ? javaExe.toString() : "javaw";

        new ProcessBuilder(javaCmd, "-jar", APP_JAR.toString())
                .directory(BASE_DIR.toFile())
                .start();
    }

    private static String sha256(Path file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(file)) {
            in.transferTo(new java.io.OutputStream() {
                @Override
                public void write(int b) {
                    md.update((byte) b);
                }
                @Override
                public void write(byte[] b, int off, int len) {
                    md.update(b, off, len);
                }
            });
        }
        return HexFormat.of().formatHex(md.digest());
    }

    private static String extractJson(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }
}