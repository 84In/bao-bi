package com.stapimex.baobi.update;

import java.io.InputStream;
import java.util.Properties;

public final class AppVersion {

    private static final String FALLBACK_VERSION = "1.0.3";
    private static final String CURRENT_VERSION = loadVersion();

    private AppVersion() {
    }

    private static String loadVersion() {
        try (InputStream in = AppVersion.class.getResourceAsStream("/app-version.properties")) {
            if (in != null) {
                Properties props = new Properties();
                props.load(in);
                String v = props.getProperty("app.version");
                if (v != null && !v.isBlank() && !v.contains("${")) {
                    return v.trim();
                }
            }
        } catch (Exception ignored) {
        }
        Package pkg = AppVersion.class.getPackage();
        if (pkg != null && pkg.getImplementationVersion() != null && !pkg.getImplementationVersion().isBlank()) {
            return pkg.getImplementationVersion().trim();
        }
        return FALLBACK_VERSION;
    }

    public static String getCurrentVersion() {
        return CURRENT_VERSION;
    }

    /**
     * Trả về > 0 nếu v1 mới hơn v2, < 0 nếu v1 cũ hơn v2, 0 nếu bằng nhau.
     */
    public static int compare(String v1, String v2) {
        int[] a = parseNumericParts(v1);
        int[] b = parseNumericParts(v2);
        int max = Math.max(a.length, b.length);
        for (int i = 0; i < max; i++) {
            int pa = i < a.length ? a[i] : 0;
            int pb = i < b.length ? b[i] : 0;
            if (pa != pb) {
                return Integer.compare(pa, pb);
            }
        }
        return 0;
    }

    public static boolean isNewer(String candidateVersion, String currentVersion) {
        if (candidateVersion == null || candidateVersion.isBlank()) {
            return false;
        }
        return compare(candidateVersion, currentVersion) > 0;
    }

    private static int[] parseNumericParts(String raw) {
        if (raw == null || raw.isBlank()) {
            return new int[]{0};
        }
        String cleaned = raw.trim();
        if (cleaned.startsWith("v") || cleaned.startsWith("V")) {
            cleaned = cleaned.substring(1);
        }
        int dashIdx = cleaned.indexOf('-');
        if (dashIdx > 0) {
            cleaned = cleaned.substring(0, dashIdx);
        }
        String[] tokens = cleaned.split("\\.");
        int[] result = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            String digits = tokens[i].replaceAll("[^0-9]", "");
            if (digits.isEmpty()) {
                result[i] = 0;
            } else {
                try {
                    result[i] = Integer.parseInt(digits);
                } catch (NumberFormatException e) {
                    result[i] = 0;
                }
            }
        }
        return result;
    }
}
