package com.stapimex.baobi.model;

import java.util.Locale;

public enum TrangThaiDonHang {
    DANG_XU_LY("dang_xu_ly", "Đang xử lý"),
    DA_HOAN_THANH("da_hoan_thanh", "Đã hoàn thành"),
    TAM_NGUNG("tam_ngung", "Tạm ngưng");

    private final String value;
    private final String label;

    TrangThaiDonHang(String value, String label) {
        this.value = value;
        this.label = label;
    }

    /** Giá trị lưu đúng với ENUM trong MariaDB */
    public String getValue() {
        return value;
    }

    /** Nhãn tiếng Việt hiển thị trên TableView / ComboBox */
    public String getLabel() {
        return label;
    }

    public static TrangThaiDonHang fromValue(String value) {
        if (value == null || value.isBlank()) {
            return DANG_XU_LY;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (TrangThaiDonHang tt : values()) {
            if (tt.value.equals(normalized)) {
                return tt;
            }
        }
        throw new IllegalArgumentException("Giá trị trang_thai không hợp lệ: " + value);
    }

    @Override
    public String toString() {
        return label;
    }
}