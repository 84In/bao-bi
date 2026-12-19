package com.stapimex.baobi.config;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;
import java.util.Properties;

public final class DbConfigStore {

    private static final Path CONFIG_DIR = Paths.get(
            System.getProperty("user.home"), ".stapimex-baobi"
    );
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("db-config.enc");
    private static final Path LEGACY_PLAIN_FILE = CONFIG_DIR.resolve("db-config.properties");

    private static final byte[] MAGIC = {'S', 'T', 'P', 'C', 'F', 'G', 1};
    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final SecureRandom RNG = new SecureRandom();

    private DbConfigStore() {
    }

    public static Path getConfigPath() {
        return CONFIG_FILE;
    }

    public static Properties load() {
        Properties props = new Properties();
        char[] key = resolvePassphrase();

        if (Files.exists(CONFIG_FILE)) {
            try {
                byte[] bytes = Files.readAllBytes(CONFIG_FILE);
                String plain = decrypt(bytes, key);
                props.load(new StringReader(plain));
                return props;
            } catch (Exception ex) {
                System.err.println("[DbConfigStore] Không thể giải mã file cấu hình: " + ex.getMessage());
                return props;
            }
        }

        if (Files.exists(LEGACY_PLAIN_FILE)) {
            try (InputStream in = Files.newInputStream(LEGACY_PLAIN_FILE)) {
                props.load(in);
                if (!props.isEmpty()) {
                    savePropertiesEncrypted(props);
                    Files.deleteIfExists(LEGACY_PLAIN_FILE);
                }
            } catch (Exception ex) {
                System.err.println("[DbConfigStore] Không thể đọc/migrate file cấu hình cũ: " + ex.getMessage());
            }
        }
        return props;
    }

    /**
     * Ghi đè hoàn toàn file db-config.enc (đã mã hóa AES-256-GCM, không giữ khóa cũ dư thừa).
     */
    public static void save(String host, String port, String dbName, String user, String password)
            throws IOException {
        Properties props = new Properties();
        props.setProperty("db.host", valueOrDefault(host, "localhost").trim());
        props.setProperty("db.port", valueOrDefault(port, "3306").trim());
        props.setProperty("db.name", valueOrDefault(dbName, "bao_bi_tan_long_demo").trim());
        props.setProperty("db.user", valueOrDefault(user, "user").trim());
        props.setProperty("db.password", password == null ? "" : password);

        savePropertiesEncrypted(props);
        Files.deleteIfExists(LEGACY_PLAIN_FILE);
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

    private static void savePropertiesEncrypted(Properties props) throws IOException {
        Files.createDirectories(CONFIG_DIR);

        StringWriter sw = new StringWriter();
        props.store(sw, "STAPIMEX Bao Bi - MariaDB Connection Config (Encrypted)");

        byte[] encrypted = encrypt(sw.toString(), resolvePassphrase());
        Path tempFile = CONFIG_DIR.resolve("db-config.enc.tmp");

        Files.write(tempFile, encrypted,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING);

        try {
            Files.move(tempFile, CONFIG_FILE,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicNotSupported) {
            Files.move(tempFile, CONFIG_FILE, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static char[] resolvePassphrase() {
        String env = System.getenv("STAPIMEX_CFG_KEY");
        if (env != null && !env.isBlank()) {
            return env.toCharArray();
        }
        String prop = System.getProperty("stapimex.cfg.key");
        if (prop != null && !prop.isBlank()) {
            return prop.toCharArray();
        }
        return "stapimex-baobi-local-key-change-me".toCharArray();
    }

    private static byte[] encrypt(String plainText, char[] passphrase) {
        try {
            byte[] salt = new byte[SALT_LEN];
            byte[] iv = new byte[IV_LEN];
            RNG.nextBytes(salt);
            RNG.nextBytes(iv);

            SecretKeySpec key = deriveKey(passphrase, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buf = ByteBuffer.allocate(MAGIC.length + salt.length + iv.length + cipherText.length);
            buf.put(MAGIC);
            buf.put(salt);
            buf.put(iv);
            buf.put(cipherText);
            return buf.array();
        } catch (Exception e) {
            throw new IllegalStateException("Không thể mã hóa cấu hình DB", e);
        }
    }

    private static String decrypt(byte[] payload, char[] passphrase) {
        try {
            if (!isEncryptedPayload(payload)) {
                throw new IllegalArgumentException("Header file cấu hình không hợp lệ");
            }
            int offset = MAGIC.length;
            byte[] salt = Arrays.copyOfRange(payload, offset, offset + SALT_LEN);
            offset += SALT_LEN;
            byte[] iv = Arrays.copyOfRange(payload, offset, offset + IV_LEN);
            offset += IV_LEN;
            byte[] cipherText = Arrays.copyOfRange(payload, offset, payload.length);

            SecretKeySpec key = deriveKey(passphrase, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] plain = cipher.doFinal(cipherText);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Sai khóa hoặc file cấu hình đã bị chỉnh sửa", e);
        }
    }

    private static boolean isEncryptedPayload(byte[] data) {
        if (data == null || data.length < MAGIC.length + SALT_LEN + IV_LEN + 16) {
            return false;
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    private static SecretKeySpec deriveKey(char[] passphrase, byte[] salt) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, 256);
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, "AES");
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
