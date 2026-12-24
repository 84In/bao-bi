package com.stapimex.baobi.model;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class UserSession {

    public record Permission(boolean xem, boolean them, boolean sua, boolean xoa, boolean khoaCa) {
    }

    private static int userId;
    private static String maNhanVien = "";
    private static String hoTen = "";
    private static String tenDangNhap = "";
    private static String maVaiTro = "XEM_BAO_CAO";
    private static String tenVaiTro = "Xem báo cáo";
    private static final Map<String, Permission> permissions = new ConcurrentHashMap<>();

    private UserSession() {
    }

    public static void set(int id, String maNv, String fullName, String username,
                           String roleCode, String roleName, Map<String, Permission> perms) {
        userId = id;
        maNhanVien = maNv;
        hoTen = fullName;
        tenDangNhap = username;
        maVaiTro = roleCode;
        tenVaiTro = roleName;
        permissions.clear();
        if (perms != null) {
            permissions.putAll(perms);
        }
    }

    public static void clear() {
        userId = 0;
        maNhanVien = "";
        hoTen = "";
        tenDangNhap = "";
        maVaiTro = "XEM_BAO_CAO";
        tenVaiTro = "Xem báo cáo";
        permissions.clear();
    }

    public static String displayLabel() {
        return hoTen.isBlank() ? tenDangNhap : hoTen + " (" + maNhanVien + ")";
    }

    public static boolean canView(String feature) {
        Permission p = permissions.get(feature);
        return p != null && p.xem();
    }

    public static boolean canDelete(String feature) {
        Permission p = permissions.get(feature);
        return p != null && p.xoa();
    }

    public static boolean canLockShift() {
        Permission p = permissions.get("DOI_CHIEU");
        return p != null && p.khoaCa();
    }

    public static boolean isAdmin() {
        return maVaiTro != null && "ADMIN".equalsIgnoreCase(maVaiTro.trim());
    }

    public static boolean canManageUsers() {
        return isAdmin() || canView("NGUOI_DUNG");
    }

    public static int getUserId() { return userId; }
    public static String getMaNhanVien() { return maNhanVien; }
    public static String getHoTen() { return hoTen; }
    public static String getTenDangNhap() { return tenDangNhap; }
    public static String getMaVaiTro() { return maVaiTro; }
    public static String getTenVaiTro() { return tenVaiTro; }
}