package com.stapimex.baobi.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class DbConfigStore {

    private static final Path CONFIG_DIR = Paths.get(
            System.getProperty("user.home"), ".stapimex-baobi"
    );
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("db-config.properties");

    private DbConfigStore() {
    }

    public static Path getConfigPath() {
        return CONFIG_FILE;
    }

    public static Properties load() {
        Properties props = new Properties();
        if (!Files.exists(CONFIG_FILE)) {
            return props;
        }
        try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
            props.load(in);
        } catch (IOException ex) {
            System.err.println("[DbConfigStore] Không thể đọc file cấu hình: " + ex.getMessage());
        }
        return props;
    }

    /**
     * Ghi đè hoàn toàn file db-config.properties (không giữ khóa cũ dư thừa).
     */
    public static void save(String host, String port, String dbName, String user, String password)
            throws IOException {
        Files.createDirectories(CONFIG_DIR);

        Properties props = new Properties();
        props.setProperty("db.host", valueOrDefault(host, "localhost").trim());
        props.setProperty("db.port", valueOrDefault(port, "3306").trim());
        props.setProperty("db.name", valueOrDefault(dbName, "bao_bi_tan_long_demo").trim());
        props.setProperty("db.user", valueOrDefault(user, "user").trim());
        props.setProperty("db.password", password == null ? "" : password);

        Path tempFile = CONFIG_DIR.resolve("db-config.properties.tmp");
        try (OutputStream out = Files.newOutputStream(tempFile)) {
            props.store(out, "STAPIMEX Bao Bi - MariaDB Connection Config (Overwritten)");
        }

        try {
            Files.move(tempFile, CONFIG_FILE,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicNotSupported) {
            Files.move(tempFile, CONFIG_FILE, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static void applyToSystemProperties() {
        Properties props = load();
        copyIfPresent(props, "db.host");
        copyIfPresent(props, "db.port");
        copyIfPresent(props, "db.name");
        copyIfPresent(props, "db.user");
        if (props.containsKey("db.password")) {
            System.setProperty("db.password", props.getProperty("db.password", ""));
        }
    }

    private static void copyIfPresent(Properties props, String key) {
        String val = props.getProperty(key);
        if (val != null && !val.isBlank()) {
            System.setProperty(key, val.trim());
        }
    }

    private static String valueOrDefault(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val;
    }
}