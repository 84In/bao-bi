package com.stapimex.baobi.update;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class UpdateConfigStore {

    private static final String DEFAULT_SOURCE = "\\\\10.1.0.77\\Share\\baobi-update";
    private static final Path CONFIG_DIR = Paths.get(System.getProperty("user.home"), ".stapimex-baobi");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("update-config.properties");

    private UpdateConfigStore() {
    }

    public static Path getConfigPath() {
        return CONFIG_FILE;
    }

    public static String getUpdateSource() {
        String sys = System.getProperty("baobi.update.source");
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String env = System.getenv("BAOBI_UPDATE_SOURCE");
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        Properties userProps = loadUserProperties();
        String userVal = userProps.getProperty("update.source");
        if (userVal != null && !userVal.isBlank()) {
            return userVal.trim();
        }
        Properties bundled = loadBundledDefaults();
        String bundledVal = bundled.getProperty("update.source");
        if (bundledVal != null && !bundledVal.isBlank()) {
            return bundledVal.trim();
        }
        return DEFAULT_SOURCE;
    }

    public static boolean isAutoCheckEnabled() {
        Properties userProps = loadUserProperties();
        if (userProps.containsKey("update.autoCheck")) {
            return Boolean.parseBoolean(userProps.getProperty("update.autoCheck", "true").trim());
        }
        Properties bundled = loadBundledDefaults();
        return Boolean.parseBoolean(bundled.getProperty("update.autoCheck", "true").trim());
    }

    public static void save(String source, boolean autoCheck) throws IOException {
        Files.createDirectories(CONFIG_DIR);
        Properties props = new Properties();
        props.setProperty("update.source", source == null ? "" : source.trim());
        props.setProperty("update.autoCheck", String.valueOf(autoCheck));

        Path tmp = CONFIG_DIR.resolve("update-config.properties.tmp");
        try (OutputStreamWriter writer = new OutputStreamWriter(Files.newOutputStream(tmp), StandardCharsets.UTF_8)) {
            props.store(writer, "STAPIMEX Bao Bi - Auto-Update Configuration");
        }
        try {
            Files.move(tmp, CONFIG_FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(tmp, CONFIG_FILE, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static Properties loadUserProperties() {
        Properties props = new Properties();
        if (Files.exists(CONFIG_FILE)) {
            try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(CONFIG_FILE), StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (Exception ignored) {
            }
        }
        return props;
    }

    private static Properties loadBundledDefaults() {
        Properties props = new Properties();
        // 1. Ưu tiên file update-defaults.properties nằm cạnh JAR hoặc trong thư mục cài đặt jpackage
        java.util.List<Path> candidates = new java.util.ArrayList<>();
        try {
            var codeSource = UpdateConfigStore.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                Path jarPath = Paths.get(codeSource.getLocation().toURI());
                Path appDir = Files.isDirectory(jarPath) ? jarPath : jarPath.getParent();
                if (appDir != null) {
                    candidates.add(appDir.resolve("update-defaults.properties"));
                    if (appDir.getParent() != null) {
                        candidates.add(appDir.getParent().resolve("update-defaults.properties"));
                    }
                }
            }
        } catch (Exception ignored) {
        }
        String jpackageAppPath = System.getProperty("jpackage.app-path");
        if (jpackageAppPath != null && !jpackageAppPath.isBlank()) {
            Path exeDir = Paths.get(jpackageAppPath).getParent();
            if (exeDir != null) {
                candidates.add(exeDir.resolve("app").resolve("update-defaults.properties"));
                candidates.add(exeDir.resolve("update-defaults.properties"));
            }
        }
        candidates.add(Paths.get(System.getProperty("user.dir"), "update-defaults.properties"));
        candidates.add(Paths.get(System.getProperty("user.dir"), "app", "update-defaults.properties"));

        for (Path p : candidates) {
            if (p != null && Files.exists(p)) {
                try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(p), StandardCharsets.UTF_8)) {
                    props.load(reader);
                    if (!props.isEmpty()) {
                        return props;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        // 2. Fallback: resource trong JAR
        try (InputStream in = UpdateConfigStore.class.getResourceAsStream("/update-defaults.properties")) {
            if (in != null) {
                try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    props.load(reader);
                }
            }
        } catch (Exception ignored) {
        }
        return props;
    }
}
