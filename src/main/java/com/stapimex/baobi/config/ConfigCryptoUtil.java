package com.stapimex.baobi.config;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;

public final class ConfigCryptoUtil {

    private static final byte[] MAGIC = {'S', 'T', 'P', 'C', 'F', 'G', 1}; // version 1
    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final SecureRandom RNG = new SecureRandom();

    private ConfigCryptoUtil() {}

    public static byte[] encrypt(String plainText, char[] passphrase) {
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
            throw new IllegalStateException("Không thể mã hóa file cấu hình", e);
        }
    }

    public static String decrypt(byte[] payload, char[] passphrase) {
        try {
            if (!isEncryptedPayload(payload)) {
                throw new IllegalArgumentException("File cấu hình không đúng định dạng mã hóa");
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
            throw new IllegalStateException("Không thể giải mã file cấu hình (sai khóa hoặc file bị sửa)", e);
        }
    }

    public static boolean isEncryptedPayload(byte[] data) {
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
}
