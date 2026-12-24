-- Migration: Bổ sung cột xóa mềm (soft delete) cho bảng nguoi_dung
-- Chạy thủ công trên máy chủ MariaDB nếu tài khoản DB của ứng dụng không có quyền ALTER TABLE.

ALTER TABLE nguoi_dung
    ADD COLUMN IF NOT EXISTS da_xoa TINYINT(1) NOT NULL DEFAULT 0 AFTER trang_thai,
    ADD COLUMN IF NOT EXISTS thoi_gian_xoa DATETIME NULL DEFAULT NULL AFTER da_xoa;
