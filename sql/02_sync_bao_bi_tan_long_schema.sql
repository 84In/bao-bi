-- ============================================================================
-- SCRIPT NÂNG CẤP CẤU TRÚC AN TOÀN CHO CSDL: bao_bi_tan_long
-- Đồng bộ các phần còn thiếu so với bao_bi_tan_long_demo
--
-- CAM KẾT AN TOÀN DỮ LIỆU:
--   • KHÔNG có DROP TABLE / DELETE / TRUNCATE / UPDATE dữ liệu cũ.
--   • Chỉ dùng CREATE TABLE IF NOT EXISTS, ADD COLUMN IF NOT EXISTS,
--     ALTER COLUMN ... SET DEFAULT, INSERT IGNORE và CREATE OR REPLACE VIEW.
--   • Có thể chạy lại nhiều lần (idempotent) mà không gây lỗi hay mất dữ liệu.
--   • Khuyến nghị: Vẫn sao lưu (backup) trước khi chạy như thông lệ vận hành.
-- ============================================================================

USE `bao_bi_tan_long`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- PHẦN 1: TẠO 3 BẢNG QUẢN LÝ NGƯỜI DÙNG & PHÂN QUYỀN (CHƯA CÓ Ở bao_bi_tan_long)
-- ----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `vai_tro` (
    `id_vai_tro`  INT(11) NOT NULL AUTO_INCREMENT,
    `ma_vai_tro`  VARCHAR(50) NOT NULL,
    `ten_vai_tro` VARCHAR(100) NOT NULL,
    `mo_ta`       VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`id_vai_tro`),
    UNIQUE KEY `uq_ma_vai_tro` (`ma_vai_tro`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `phan_quyen_vai_tro` (
    `id`           INT(11) NOT NULL AUTO_INCREMENT,
    `id_vai_tro`   INT(11) NOT NULL,
    `ma_chuc_nang` VARCHAR(80) NOT NULL,
    `duoc_xem`     TINYINT(1) NOT NULL DEFAULT 0,
    `duoc_them`    TINYINT(1) NOT NULL DEFAULT 0,
    `duoc_sua`     TINYINT(1) NOT NULL DEFAULT 0,
    `duoc_xoa`     TINYINT(1) NOT NULL DEFAULT 0,
    `duoc_khoa_ca` TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_vaitro_chucnang` (`id_vai_tro`, `ma_chuc_nang`),
    CONSTRAINT `fk_pq_vai_tro`
        FOREIGN KEY (`id_vai_tro`) REFERENCES `vai_tro` (`id_vai_tro`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `nguoi_dung` (
    `id_nguoi_dung`      INT(11) NOT NULL AUTO_INCREMENT,
    `ma_nhan_vien`       VARCHAR(30) NOT NULL,
    `ho_ten`             VARCHAR(150) NOT NULL,
    `ten_dang_nhap`      VARCHAR(80) NOT NULL,
    `mat_khau_hash`      VARCHAR(255) NOT NULL,
    `bo_phan`            VARCHAR(100) DEFAULT 'Bao bì Tân Long',
    `id_vai_tro`         INT(11) NOT NULL,
    `trang_thai`         ENUM('hoat_dong','tam_khoa') NOT NULL DEFAULT 'hoat_dong',
    `da_xoa`             TINYINT(1) NOT NULL DEFAULT 0,
    `thoi_gian_xoa`      DATETIME DEFAULT NULL,
    `lan_dang_nhap_cuoi` DATETIME DEFAULT NULL,
    `ngay_tao`           DATETIME DEFAULT CURRENT_TIMESTAMP(),
    `nguoi_cap_nhat`     VARCHAR(100) DEFAULT NULL,
    `thoi_gian_cap_nhat` DATETIME DEFAULT CURRENT_TIMESTAMP() ON UPDATE CURRENT_TIMESTAMP(),
    PRIMARY KEY (`id_nguoi_dung`),
    UNIQUE KEY `uq_ma_nhan_vien` (`ma_nhan_vien`),
    UNIQUE KEY `uq_ten_dang_nhap` (`ten_dang_nhap`),
    KEY `idx_nguoi_dung_vaitro` (`id_vai_tro`),
    CONSTRAINT `fk_nguoi_dung_vai_tro`
        FOREIGN KEY (`id_vai_tro`) REFERENCES `vai_tro` (`id_vai_tro`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bổ sung 2 cột xóa mềm phòng trường hợp bảng nguoi_dung đã tồn tại từ bản cũ
ALTER TABLE `nguoi_dung`
    ADD COLUMN IF NOT EXISTS `da_xoa`        TINYINT(1) NOT NULL DEFAULT 0 AFTER `trang_thai`,
    ADD COLUMN IF NOT EXISTS `thoi_gian_xoa` DATETIME DEFAULT NULL AFTER `da_xoa`;

-- ----------------------------------------------------------------------------
-- PHẦN 2: KHỞI TẠO DỮ LIỆU VAI TRÒ, PHÂN QUYỀN & TÀI KHOẢN ADMIN MẶC ĐỊNH
-- (Dùng INSERT IGNORE: bỏ qua nếu đã có, tuyệt đối không ghi đè dữ liệu cũ)
-- ----------------------------------------------------------------------------

INSERT IGNORE INTO `vai_tro` (`id_vai_tro`, `ma_vai_tro`, `ten_vai_tro`, `mo_ta`) VALUES
    (1, 'ADMIN',       'Quản trị hệ thống', 'Toàn quyền danh mục, hợp đồng, đối chiếu và audit logs'),
    (2, 'BAO_BI',      'Nhân viên Bao bì',  'Nhập hợp đồng, phân bổ vật tư, theo dõi tiến độ'),
    (3, 'THU_KHO',     'Thủ kho Bao bì',    'Nhập/xuất phiếu lãnh, đối chiếu và khóa ca'),
    (4, 'XEM_BAO_CAO', 'Xem báo cáo',       'Chỉ đọc dữ liệu tổng hợp');

INSERT IGNORE INTO `phan_quyen_vai_tro`
    (`id_vai_tro`, `ma_chuc_nang`, `duoc_xem`, `duoc_them`, `duoc_sua`, `duoc_xoa`, `duoc_khoa_ca`)
VALUES
    -- ADMIN (1)
    (1, 'HOP_DONG',      1, 1, 1, 1, 1),
    (1, 'VAT_TU',        1, 1, 1, 1, 1),
    (1, 'DINH_MUC',      1, 1, 1, 1, 1),
    (1, 'QUY_DOI_PE',    1, 1, 1, 1, 1),
    (1, 'THEO_DOI_FULL', 1, 1, 1, 1, 1),
    (1, 'DOI_CHIEU',     1, 1, 1, 1, 1),
    (1, 'AUDIT_LOGS',    1, 1, 1, 1, 1),
    (1, 'NGUOI_DUNG',    1, 1, 1, 1, 1),
    -- BAO_BI (2)
    (2, 'HOP_DONG',      1, 1, 1, 0, 0),
    (2, 'VAT_TU',        1, 1, 1, 0, 0),
    (2, 'DINH_MUC',      1, 1, 1, 0, 0),
    (2, 'QUY_DOI_PE',    1, 1, 1, 0, 0),
    (2, 'THEO_DOI_FULL', 1, 1, 1, 0, 0),
    (2, 'DOI_CHIEU',     1, 1, 1, 0, 0),
    (2, 'AUDIT_LOGS',    1, 1, 1, 0, 0),
    -- THU_KHO (3)
    (3, 'HOP_DONG',      1, 0, 0, 0, 1),
    (3, 'VAT_TU',        1, 0, 0, 0, 1),
    (3, 'DINH_MUC',      1, 0, 0, 0, 1),
    (3, 'QUY_DOI_PE',    1, 0, 0, 0, 1),
    (3, 'THEO_DOI_FULL', 1, 0, 0, 0, 1),
    (3, 'DOI_CHIEU',     1, 0, 0, 0, 1),
    (3, 'AUDIT_LOGS',    1, 0, 0, 0, 1),
    -- XEM_BAO_CAO (4)
    (4, 'HOP_DONG',      1, 0, 0, 0, 0),
    (4, 'VAT_TU',        1, 0, 0, 0, 0),
    (4, 'DINH_MUC',      1, 0, 0, 0, 0),
    (4, 'QUY_DOI_PE',    1, 0, 0, 0, 0),
    (4, 'THEO_DOI_FULL', 1, 0, 0, 0, 0),
    (4, 'DOI_CHIEU',     1, 0, 0, 0, 0),
    (4, 'AUDIT_LOGS',    1, 0, 0, 0, 0);

-- Tạo 1 tài khoản ADMIN khởi tạo để đăng nhập lần đầu (mật khẩu mặc định: admin123)
-- Khuyến nghị đổi mật khẩu ngay sau khi đăng nhập trong mục Quản lý Người dùng!
INSERT IGNORE INTO `nguoi_dung`
    (`ma_nhan_vien`, `ho_ten`, `ten_dang_nhap`, `mat_khau_hash`, `bo_phan`, `id_vai_tro`, `trang_thai`, `da_xoa`, `nguoi_cap_nhat`)
VALUES
    ('NV001', 'Quản trị viên Tân Long', 'admin', SHA2('admin123', 256), 'IT / Hệ thống', 1, 'hoat_dong', 0, 'MIGRATION');

-- ----------------------------------------------------------------------------
-- PHẦN 3: BỔ SUNG 3 CỘT KIỂM SOÁT XUNG ĐỘT (version, updated_by, updated_at)
-- TRÊN 4 BẢNG NGHIỆP VỤ — KHÔNG LÀM THAY ĐỔI DỮ LIỆU ĐANG CÓ
-- ----------------------------------------------------------------------------

ALTER TABLE `don_hang_hop_dong`
    ADD COLUMN IF NOT EXISTS `version`    BIGINT(20) NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS `updated_by` VARCHAR(100) DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3);

ALTER TABLE `phan_bo_vat_tu_chi_tiet`
    ADD COLUMN IF NOT EXISTS `version`    BIGINT(20) NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS `updated_by` VARCHAR(100) DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3);

ALTER TABLE `so_luong_bao_bi_can_lay`
    ADD COLUMN IF NOT EXISTS `version`    BIGINT(20) NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS `updated_by` VARCHAR(100) DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3);

ALTER TABLE `tien_do_san_xuat_giao_nhan`
    ADD COLUMN IF NOT EXISTS `version`    BIGINT(20) NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS `updated_by` VARCHAR(100) DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3);

-- Giữ nguyên DEFAULT NULL cho so_luong_can_lay và so_phieu trên so_luong_bao_bi_can_lay theo đúng cấu trúc production

-- ----------------------------------------------------------------------------
-- PHẦN 4: CẬP NHẬT VIEW view_bang_theo_doi_bao_bi_full (BỔ SUNG 4 CỘT VERSION)
-- Dùng SQL SECURITY INVOKER để tránh lỗi thiếu DEFINER trên máy chủ đích
-- ----------------------------------------------------------------------------

CREATE OR REPLACE SQL SECURITY INVOKER VIEW `view_bang_theo_doi_bao_bi_full` AS
SELECT
    `o`.`ten_hang`                                     AS `1_ten_hang`,
    `o`.`hieu_bao_bi`                                  AS `2_hieu_bao_bi`,
    `o`.`khach_hang`                                   AS `3_khach_hang`,
    `o`.`hop_dong`                                     AS `4_hop_dong`,
    `o`.`qui_cach`                                     AS `5_qui_cach`,
    `o`.`size`                                         AS `6_size`,
    `o`.`apsx`                                         AS `7_apsx`,
    COALESCE(`o`.`tlsx`, 0)                            AS `8_tlsx`,
    COALESCE(`bb`.`ngay_dot_1`, '')                    AS `9_dot_1_ngay`,
    `bb`.`sl_dot_1`                                    AS `9_dot_1_so_luong`,
    COALESCE(`bb`.`ngay_dot_2`, '')                    AS `9_dot_2_ngay`,
    `bb`.`sl_dot_2`                                    AS `9_dot_2_so_luong`,
    COALESCE(`bb`.`ngay_dot_3`, '')                    AS `9_dot_3_ngay`,
    `bb`.`sl_dot_3`                                    AS `9_dot_3_so_luong`,
    COALESCE(`pb`.`ton_ra_kiem`, 0)                    AS `10_ton_ra_kiem`,
    COALESCE(`tn`.`da_thuc_nhan`, 0)                   AS `11_nhap`,
    COALESCE(`v`.`tong_xuat`, 0)                       AS `12_xuat`,
    COALESCE(`cap`.`sl_chuyen_an_phu`, 0)              AS `13_sl_chuyen_an_phu`,
    CAST(
        COALESCE(`o`.`tlsx`, 0)
        - COALESCE(`pb`.`ton_ra_kiem`, 0)
        - COALESCE(`tn_thung`.`da_thuc_nhan`, 0)
        - COALESCE(`cap`.`sl_chuyen_an_phu`, 0)
        AS DECIMAL(15,2)
    )                                                  AS `14_sl_thung_can_bao_goi_them`,
    CAST(
        COALESCE(`o`.`tlsx`, 0)
        - COALESCE(`pb`.`ton_ra_kiem`, 0)
        - COALESCE(`tn_thung`.`da_thuc_nhan`, 0)
        AS DECIMAL(15,2)
    )                                                  AS `15_sl_thung_can_nhan_them`,
    `o`.`chung_nhan`                                   AS `16_chung_nhan`,
    `o`.`thoi_gian_hoan_thanh`                         AS `17_thoi_gian_hoan_thanh`,
    `m`.`ma_vat_tu`                                    AS `18_ma_vat_tu`,
    `m`.`ten_vat_tu`                                   AS `19_ten_vat_tu`,
    `m`.`dvt`                                          AS `20_dvt`,
    COALESCE(`pb`.`so_luong_theo_dinh_muc`, 1.0000)    AS `21_so_luong_theo_dinh_muc`,
    COALESCE(`pb`.`so_luong_lanh_theo_hd`, 0)          AS `22_so_luong_lanh_theo_hd`,
    COALESCE(`td`.`ton_ngam`, 0)                       AS `23_ton_ngam`,
    COALESCE(`td`.`sl_phan_bo_moi`, 0)                 AS `24_sl_phan_bo_moi`,
    COALESCE(`td`.`sl_phan_bo`, 0)                     AS `25_sl_phan_bo`,
    `td`.`lxh`                                         AS `26_lxh`,
    `td`.`tbb`                                         AS `27_tbb`,
    `td`.`kh_phan_bo`                                  AS `28_kh_phan_bo`,
    CAST(0.00 AS DECIMAL(15,2))                        AS `29_tong_sl_goi_y_lanh_bb`,
    COALESCE(`cl`.`so_luong_can_lay`, 0)               AS `30_so_luong_can_lay`,
    COALESCE(`cl`.`so_phieu`, '')                      AS `31_loai_phieu`,
    `td`.`chua_thay_bao_bi`                            AS `32_chua_thay_bao_bi`,
    COALESCE(NULLIF(TRIM(`pb`.`ghi_chu`), ''), '')     AS `33_ghi_chu`,
    `o`.`trang_thai`                                   AS `34_trang_thai`,
    COALESCE(`tk`.`so_luong_ton`, 0)                   AS `35_ton_kho_vat_tu`,
    COALESCE(`tk`.`so_luong_ton_kho_tong`, 0)          AS `36_ton_kho_tong`,
    `o`.`id_don_hang`                                  AS `id_don_hang`,
    `m`.`id_vat_tu`                                    AS `id_vat_tu`,
    COALESCE(`pb`.`version`, 1)                        AS `pb_version`,
    `pb`.`updated_by`                                  AS `pb_updated_by`,
    COALESCE(`cl`.`version`, 0)                        AS `cl_version`,
    `cl`.`updated_by`                                  AS `cl_updated_by`
FROM `don_hang_hop_dong` `o`
JOIN (
    SELECT `id_don_hang`, `id_vat_tu` FROM `phan_bo_vat_tu_chi_tiet`
    UNION
    SELECT `id_don_hang`, `id_vat_tu` FROM `nhat_ky_chuyen_kho_bao_bi`
) `dh_vt`
    ON `o`.`id_don_hang` = `dh_vt`.`id_don_hang`
JOIN `danh_muc_vat_tu` `m`
    ON `dh_vt`.`id_vat_tu` = `m`.`id_vat_tu`
LEFT JOIN (
    SELECT
        `p`.`id_don_hang`,
        `p`.`id_vat_tu`,
        MAX(`p`.`so_luong_lanh_theo_hd`)              AS `so_luong_lanh_theo_hd`,
        COALESCE(MAX(`p`.`so_luong_theo_dinh_muc`), 1.0000) AS `so_luong_theo_dinh_muc`,
        COALESCE(MAX(`p`.`ton_ra_kiem`), 0)           AS `ton_ra_kiem`,
        MAX(NULLIF(TRIM(`p`.`ghi_chu`), ''))          AS `ghi_chu`,
        COALESCE(MAX(`p`.`version`), 1)               AS `version`,
        SUBSTRING_INDEX(
            GROUP_CONCAT(COALESCE(`p`.`updated_by`, '') ORDER BY `p`.`updated_at` DESC SEPARATOR '|||'),
            '|||', 1
        )                                             AS `updated_by`
    FROM `phan_bo_vat_tu_chi_tiet` `p`
    GROUP BY `p`.`id_don_hang`, `p`.`id_vat_tu`
) `pb`
    ON `o`.`id_don_hang` = `pb`.`id_don_hang` AND `m`.`id_vat_tu` = `pb`.`id_vat_tu`
LEFT JOIN (
    SELECT
        `id_don_hang`,
        MAX(`ton_ra_kiem`)      AS `ton_ra_kiem`,
        MAX(`ton_ngam`)         AS `ton_ngam`,
        MAX(`sl_phan_bo_moi`)   AS `sl_phan_bo_moi`,
        MAX(`sl_phan_bo`)       AS `sl_phan_bo`,
        MAX(`lxh`)              AS `lxh`,
        MAX(`tbb`)              AS `tbb`,
        MAX(`kh_phan_bo`)       AS `kh_phan_bo`,
        MAX(`chua_thay_bao_bi`) AS `chua_thay_bao_bi`
    FROM `tien_do_san_xuat_giao_nhan`
    GROUP BY `id_don_hang`
) `td`
    ON `o`.`id_don_hang` = `td`.`id_don_hang`
LEFT JOIN `ton_kho_vat_tu` `tk`
    ON `m`.`id_vat_tu` = `tk`.`id_vat_tu`
LEFT JOIN (
    SELECT
        `id_don_hang`,
        `id_vat_tu`,
        MAX(CASE WHEN `dot_so` = 1 THEN CAST(`ngay_co_bao_bi` AS CHAR(50) CHARSET utf8mb4) END) AS `ngay_dot_1`,
        MAX(CASE WHEN `dot_so` = 1 THEN `so_luong_bao_bi` END)                                  AS `sl_dot_1`,
        MAX(CASE WHEN `dot_so` = 2 THEN CAST(`ngay_co_bao_bi` AS CHAR(50) CHARSET utf8mb4) END) AS `ngay_dot_2`,
        MAX(CASE WHEN `dot_so` = 2 THEN `so_luong_bao_bi` END)                                  AS `sl_dot_2`,
        MAX(CASE WHEN `dot_so` = 3 THEN CAST(`ngay_co_bao_bi` AS CHAR(50) CHARSET utf8mb4) END) AS `ngay_dot_3`,
        MAX(CASE WHEN `dot_so` = 3 THEN `so_luong_bao_bi` END)                                  AS `sl_dot_3`
    FROM `ke_hoach_cap_bao_bi`
    GROUP BY `id_don_hang`, `id_vat_tu`
) `bb`
    ON `o`.`id_don_hang` = `bb`.`id_don_hang` AND `m`.`id_vat_tu` = `bb`.`id_vat_tu`
LEFT JOIN (
    SELECT `id_don_hang`, `id_vat_tu`, SUM(`sl_chuyen_an_phu`) AS `sl_chuyen_an_phu`
    FROM `sl_chuyen_an_phu_chi_tiet`
    GROUP BY `id_don_hang`, `id_vat_tu`
) `cap`
    ON `o`.`id_don_hang` = `cap`.`id_don_hang` AND `m`.`id_vat_tu` = `cap`.`id_vat_tu`
LEFT JOIN (
    SELECT `id_don_hang`, `id_vat_tu`, SUM(`so_luong_thung`) AS `tong_xuat`
    FROM `nhat_ky_cap_phat_bb`
    GROUP BY `id_don_hang`, `id_vat_tu`
) `v`
    ON `o`.`id_don_hang` = `v`.`id_don_hang` AND `m`.`id_vat_tu` = `v`.`id_vat_tu`
LEFT JOIN (
    SELECT `id_don_hang`, `id_vat_tu`, SUM(`so_luong_thuc_nhan`) AS `da_thuc_nhan`
    FROM `nhat_ky_chuyen_kho_bao_bi`
    GROUP BY `id_don_hang`, `id_vat_tu`
) `tn`
    ON `o`.`id_don_hang` = `tn`.`id_don_hang` AND `m`.`id_vat_tu` = `tn`.`id_vat_tu`
LEFT JOIN (
    SELECT `tn_sub`.`id_don_hang`, SUM(`tn_sub`.`da_thuc_nhan`) AS `da_thuc_nhan`
    FROM `view_tong_hop_thuc_nhan_bao_bi` `tn_sub`
    JOIN `danh_muc_vat_tu` `vt_sub`
        ON `tn_sub`.`id_vat_tu` = `vt_sub`.`id_vat_tu`
    WHERE LCASE(TRIM(`vt_sub`.`ten_vat_tu`)) LIKE 'thùng%'
       OR LCASE(TRIM(`vt_sub`.`ten_vat_tu`)) LIKE 'thung%'
    GROUP BY `tn_sub`.`id_don_hang`
) `tn_thung`
    ON `o`.`id_don_hang` = `tn_thung`.`id_don_hang`
LEFT JOIN (
    SELECT
        `id_don_hang`,
        `ma_vat_tu`,
        MAX(`so_luong_can_lay`)         AS `so_luong_can_lay`,
        MAX(`so_phieu`)                 AS `so_phieu`,
        COALESCE(MAX(`version`), 0)     AS `version`,
        SUBSTRING_INDEX(
            GROUP_CONCAT(COALESCE(`updated_by`, '') ORDER BY `updated_at` DESC SEPARATOR '|||'),
            '|||', 1
        )                               AS `updated_by`
    FROM `so_luong_bao_bi_can_lay`
    GROUP BY `id_don_hang`, `ma_vat_tu`
) `cl`
    ON `o`.`id_don_hang` = `cl`.`id_don_hang` AND `m`.`ma_vat_tu` = `cl`.`ma_vat_tu`;

-- ----------------------------------------------------------------------------
-- PHẦN 5: KIỂM TRA NHANH SAU KHI CHẠY (CHỈ ĐỌC)
-- ----------------------------------------------------------------------------

SELECT 'vai_tro'            AS bang, COUNT(*) AS so_dong FROM `vai_tro`
UNION ALL
SELECT 'phan_quyen_vai_tro' AS bang, COUNT(*) AS so_dong FROM `phan_quyen_vai_tro`
UNION ALL
SELECT 'nguoi_dung'         AS bang, COUNT(*) AS so_dong FROM `nguoi_dung`;

SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'bao_bi_tan_long'
  AND TABLE_NAME IN ('don_hang_hop_dong', 'phan_bo_vat_tu_chi_tiet', 'so_luong_bao_bi_can_lay', 'tien_do_san_xuat_giao_nhan')
  AND COLUMN_NAME IN ('version', 'updated_by', 'updated_at')
ORDER BY TABLE_NAME, ORDINAL_POSITION;
