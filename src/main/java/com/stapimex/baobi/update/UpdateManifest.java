package com.stapimex.baobi.update;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record UpdateManifest(
        String version,
        String file,
        String sha256,
        boolean mandatory,
        String releaseNotes,
        String releasedAt,
        String resolvedInstallerSource
) {

    public static UpdateManifest parse(String json, String resolvedInstallerSource) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Nội dung file update.json bị trống.");
        }
        String version = extractString(json, "version");
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("File update.json thiếu trường 'version'.");
        }
        String file = firstNonBlank(extractString(json, "file"), extractString(json, "url"));
        if (file == null || file.isBlank()) {
            throw new IllegalArgumentException("File update.json thiếu trường 'file' (hoặc 'url').");
        }
        String sha256 = extractString(json, "sha256");
        boolean mandatory = extractBoolean(json, "mandatory", false);
        String notes = firstNonBlank(extractString(json, "releaseNotes"), extractString(json, "notes"));
        String releasedAt = extractString(json, "releasedAt");

        return new UpdateManifest(
                version.trim(),
                file.trim(),
                sha256 == null ? "" : sha256.trim().toLowerCase(),
                mandatory,
                notes == null ? "" : notes,
                releasedAt == null ? "" : releasedAt.trim(),
                resolvedInstallerSource
        );
    }

    public UpdateManifest withResolvedInstallerSource(String resolved) {
        return new UpdateManifest(version, file, sha256, mandatory, releaseNotes, releasedAt, resolved);
    }

    static String extractString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            return null;
        }
        return unescapeJsonString(matcher.group(1));
    }

    static boolean extractBoolean(String json, String key, boolean defaultVal) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(true|false)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            return defaultVal;
        }
        return Boolean.parseBoolean(matcher.group(1));
    }

    private static String unescapeJsonString(String raw) {
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char next = raw.charAt(++i);
                switch (next) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'u' -> {
                        if (i + 4 < raw.length()) {
                            String hex = raw.substring(i + 1, i + 5);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                                i += 4;
                            } catch (NumberFormatException e) {
                                sb.append("\\u").append(hex);
                                i += 4;
                            }
                        }
                    }
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return null;
    }
}
