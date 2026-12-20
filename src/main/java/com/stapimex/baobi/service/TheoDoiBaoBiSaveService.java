package com.stapimex.baobi.service;

import com.stapimex.baobi.model.TheoDoiBaoBiFull;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class TheoDoiBaoBiSaveService {

    public enum SaveStatus { SAVED, CONFLICT, NOT_FOUND }

    public record FieldConflict(String label, String baseVal, String mineVal, String dbVal) {}

    public record SaveOutcome(
            SaveStatus status,
            TheoDoiBaoBiFull dbRow,
            List<FieldConflict> conflicts
    ) {}

    private record PbSnapshot(
            long version,
            String updatedBy,
            Timestamp updatedAt,
            BigDecimal dinhMuc,
            BigDecimal tonRaKiem,
            String ghiChu
    ) {}

    private record ClSnapshot(
            boolean exists,
            long version,
            String updatedBy,
            Timestamp updatedAt,
            BigDecimal soLuongCanLay,
            String soPhieu
    ) {}

    private static final List<DateTimeFormatter> DATE_FMTS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy")
    );

    public SaveOutcome saveWithConflictCheck(
            Connection conn,
            TheoDoiBaoBiFull base,
            TheoDoiBaoBiFull mine,
            String actor
    ) throws SQLException {
        return saveInternal(conn, base, mine, actor, false);
    }

    public SaveOutcome saveForceOverride(
            Connection conn,
            TheoDoiBaoBiFull mine,
            String actor
    ) throws SQLException {
        return saveInternal(conn, null, mine, actor, true);
    }

    private SaveOutcome saveInternal(
            Connection conn,
            TheoDoiBaoBiFull base,
            TheoDoiBaoBiFull mine,
            String actor,
            boolean forceOverride
    ) throws SQLException {
        if (conn == null) {
            throw new SQLException("Connection bị null.");
        }
        if (mine == null) {
            throw new SQLException("Dữ liệu chỉnh sửa (mine) bị null.");
        }
        TheoDoiBaoBiFull safeBase = (base != null) ? base : copyRow(mine);
        String safeActor = (actor == null || actor.isBlank()) ? "system" : actor.trim();

        long idDonHang = mine.getIdDonHang();
        long idVatTu = mine.getIdVatTu();
        String maVatTu = trimOrNull(mine.getMaVatTu());

        if (idDonHang <= 0 || idVatTu <= 0) {
            long[] resolved = resolveKeysFromContractAndCode(conn, safeBase.getHopDong(), safeBase.getMaVatTu());
            if (resolved == null) {
                resolved = resolveKeysFromContractAndCode(conn, mine.getHopDong(), maVatTu);
            }
            if (resolved != null) {
                idDonHang = resolved[0];
                idVatTu = resolved[1];
                mine.setIdDonHang(idDonHang);
                mine.setIdVatTu(idVatTu);
                safeBase.setIdDonHang(idDonHang);
                safeBase.setIdVatTu(idVatTu);
            }
        }

        if (idDonHang <= 0 || idVatTu <= 0) {
            throw new SQLException("Thiếu khóa id_don_hang/id_vat_tu (idDonHang=" + idDonHang + ", idVatTu=" + idVatTu + ").");
        }

        boolean pbChanged = forceOverride
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getSoLuongTheoDinhMuc)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getTonRaKiem)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getGhiChu);

        boolean clChanged = forceOverride
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getSoLuongCanLay)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getLoaiPhieu);

        boolean dhChanged = forceOverride
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getTenHang)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getHieuBaoBi)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getKhachHang)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getHopDong)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getQuiCach)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getSize)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getApsx)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getTlsx)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getChungNhan)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getThoiGianHoanThanh);

        boolean dotChanged = forceOverride
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getDot1Ngay)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getDot1SoLuong)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getDot2Ngay)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getDot2SoLuong)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getDot3Ngay)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getDot3SoLuong);

        boolean vtChanged = forceOverride
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getMaVatTu)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getTenVatTu)
                || fieldChanged(safeBase, mine, TheoDoiBaoBiFull::getDvt);

        if (!pbChanged && !clChanged && !dhChanged && !dotChanged && !vtChanged) {
            TheoDoiBaoBiFull current = reloadFromView(conn, idDonHang, idVatTu, mine);
            return new SaveOutcome(SaveStatus.SAVED, current, List.of());
        }

        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            if (!existsDonHang(conn, idDonHang)) {
                conn.rollback();
                return new SaveOutcome(SaveStatus.NOT_FOUND, null, List.of());
            }

            PbSnapshot pbDb = pbChanged ? lockPhanBo(conn, idDonHang, idVatTu) : null;
            if (pbChanged && pbDb == null) {
                insertPhanBoInitial(
                        conn,
                        idDonHang,
                        idVatTu,
                        mine.getSoLuongTheoDinhMuc(),
                        mine.getTonRaKiem(),
                        mine.getGhiChu(),
                        safeActor
                );
                pbDb = lockPhanBo(conn, idDonHang, idVatTu);
                if (pbDb == null) {
                    conn.rollback();
                    return new SaveOutcome(SaveStatus.NOT_FOUND, null, List.of());
                }
            }

            String lookupMaVatTu = trimOrNull(safeBase.getMaVatTu());
            if (lookupMaVatTu == null) {
                lookupMaVatTu = maVatTu;
            }
            ClSnapshot clDb = (clChanged && lookupMaVatTu != null) ? lockCanLay(conn, idDonHang, lookupMaVatTu) : null;

            TheoDoiBaoBiFull dbSnapshotForUi = reloadFromView(conn, idDonHang, idVatTu, copyRow(mine));
            if (pbDb != null) {
                dbSnapshotForUi.setPbVersion(pbDb.version());
                dbSnapshotForUi.setPbUpdatedBy(pbDb.updatedBy());
                dbSnapshotForUi.setSoLuongTheoDinhMuc(pbDb.dinhMuc());
                dbSnapshotForUi.setTonRaKiem(pbDb.tonRaKiem());
                dbSnapshotForUi.setGhiChu(pbDb.ghiChu());
            }
            if (clDb != null && clDb.exists()) {
                dbSnapshotForUi.setClVersion(clDb.version());
                dbSnapshotForUi.setClUpdatedBy(clDb.updatedBy());
                dbSnapshotForUi.setSoLuongCanLay(clDb.soLuongCanLay());
                dbSnapshotForUi.setLoaiPhieu(clDb.soPhieu());
            }

            if (!forceOverride) {
                List<FieldConflict> conflicts = new ArrayList<>();
                if (pbChanged) {
                    checkFieldConflict("SL định mức (xuất phiếu)", safeBase.getSoLuongTheoDinhMuc(), mine.getSoLuongTheoDinhMuc(), pbDb.dinhMuc(), conflicts);
                    checkFieldConflict("Tồn/Rà kiểm (14)", safeBase.getTonRaKiem(), mine.getTonRaKiem(), pbDb.tonRaKiem(), conflicts);
                    checkFieldConflict("Ghi chú (32)", safeBase.getGhiChu(), mine.getGhiChu(), pbDb.ghiChu(), conflicts);
                }
                if (clChanged && clDb != null && clDb.exists()) {
                    checkFieldConflict("SL cần lấy (30)", safeBase.getSoLuongCanLay(), mine.getSoLuongCanLay(), clDb.soLuongCanLay(), conflicts);
                    checkFieldConflict("Loại phiếu (31)", safeBase.getLoaiPhieu(), mine.getLoaiPhieu(), clDb.soPhieu(), conflicts);
                }
                if (!conflicts.isEmpty()) {
                    conn.rollback();
                    return new SaveOutcome(SaveStatus.CONFLICT, dbSnapshotForUi, conflicts);
                }
            }

            TheoDoiBaoBiFull mergedForFallback = copyRow(mine);

            if (dhChanged) {
                updateDonHang(conn, idDonHang, mine, safeActor);
            }

            if (dotChanged) {
                upsertDotGiao(conn, idDonHang, idVatTu, 1, mine.getDot1Ngay(), mine.getDot1SoLuong());
                upsertDotGiao(conn, idDonHang, idVatTu, 2, mine.getDot2Ngay(), mine.getDot2SoLuong());
                upsertDotGiao(conn, idDonHang, idVatTu, 3, mine.getDot3Ngay(), mine.getDot3SoLuong());
            }

            if (vtChanged) {
                updateVatTu(conn, idVatTu, mine);
            }

            if (pbChanged) {
                BigDecimal targetDinhMuc = forceOverride
                        ? mine.getSoLuongTheoDinhMuc()
                        : mergeValue(safeBase.getSoLuongTheoDinhMuc(), mine.getSoLuongTheoDinhMuc(), pbDb.dinhMuc());
                BigDecimal targetTonRaKiem = forceOverride
                        ? mine.getTonRaKiem()
                        : mergeValue(safeBase.getTonRaKiem(), mine.getTonRaKiem(), pbDb.tonRaKiem());
                String targetGhiChu = forceOverride
                        ? mine.getGhiChu()
                        : mergeValue(safeBase.getGhiChu(), mine.getGhiChu(), pbDb.ghiChu());

                int updatedPb = updatePhanBoDirect(
                        conn, idDonHang, idVatTu,
                        targetDinhMuc, targetTonRaKiem, targetGhiChu, safeActor
                );
                if (updatedPb == 0) {
                    conn.rollback();
                    return new SaveOutcome(SaveStatus.NOT_FOUND, null, List.of());
                }
                mergedForFallback.setSoLuongTheoDinhMuc(targetDinhMuc);
                mergedForFallback.setTonRaKiem(targetTonRaKiem);
                mergedForFallback.setGhiChu(targetGhiChu);
                mergedForFallback.setPbVersion(pbDb.version() + 1);
                mergedForFallback.setPbUpdatedBy(safeActor);
            }

            if (clChanged) {
                if (maVatTu == null) {
                    throw new SQLException("Thiếu mã vật tư (ma_vat_tu) để lưu bảng so_luong_bao_bi_can_lay.");
                }
                BigDecimal dbCanLay = (clDb != null && clDb.exists()) ? clDb.soLuongCanLay() : null;
                String dbPhieu = (clDb != null && clDb.exists()) ? clDb.soPhieu() : "";
                BigDecimal targetCanLay = forceOverride
                        ? mine.getSoLuongCanLay()
                        : mergeValue(safeBase.getSoLuongCanLay(), mine.getSoLuongCanLay(), dbCanLay);
                String targetPhieu = forceOverride
                        ? mine.getLoaiPhieu()
                        : mergeValue(safeBase.getLoaiPhieu(), mine.getLoaiPhieu(), dbPhieu);

                if (clDb != null && clDb.exists()) {
                    int updatedCl = updateCanLayDirect(
                            conn, idDonHang, lookupMaVatTu, maVatTu,
                            targetCanLay, targetPhieu, safeActor
                    );
                    if (updatedCl == 0) {
                        conn.rollback();
                        return new SaveOutcome(SaveStatus.NOT_FOUND, null, List.of());
                    }
                    mergedForFallback.setClVersion(clDb.version() + 1);
                } else {
                    upsertCanLay(conn, idDonHang, maVatTu, targetCanLay, targetPhieu, safeActor);
                    mergedForFallback.setClVersion(1L);
                }
                mergedForFallback.setSoLuongCanLay(targetCanLay);
                mergedForFallback.setLoaiPhieu(targetPhieu);
                mergedForFallback.setClUpdatedBy(safeActor);
            }

            List<String> touchedTables = new ArrayList<>();
            if (dhChanged) touchedTables.add("don_hang_hop_dong");
            if (dotChanged) touchedTables.add("ke_hoach_cap_bao_bi");
            if (vtChanged) touchedTables.add("danh_muc_vat_tu");
            if (pbChanged) touchedTables.add("phan_bo_vat_tu_chi_tiet");
            if (clChanged) touchedTables.add("so_luong_bao_bi_can_lay");

            insertAuditLog(
                    conn, idDonHang, idVatTu, maVatTu, mine.getHopDong(), safeActor,
                    forceOverride ? "FORCE_OVERRIDE_ROW" : "SAVE_FULL_ROW",
                    String.join(",", touchedTables), mergedForFallback
            );
            conn.commit();

            TheoDoiBaoBiFull refreshed = reloadFromView(conn, idDonHang, idVatTu, mergedForFallback);
            return new SaveOutcome(SaveStatus.SAVED, refreshed, List.of());
        } catch (Exception ex) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
            if (ex instanceof SQLException sqlEx) {
                throw sqlEx;
            }
            throw new SQLException("Lỗi lưu dữ liệu bao bì: " + ex.getMessage(), ex);
        } finally {
            try {
                conn.setAutoCommit(prevAutoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    private void updateDonHang(Connection conn, long idDonHang, TheoDoiBaoBiFull m, String actor) throws SQLException {
        String sql = """
                UPDATE don_hang_hop_dong
                SET ten_hang = ?,
                    hieu_bao_bi = ?,
                    khach_hang = ?,
                    hop_dong = ?,
                    qui_cach = ?,
                    size = ?,
                    apsx = ?,
                    tlsx = ?,
                    chung_nhan = ?,
                    thoi_gian_hoan_thanh = ?,
                    nguoi_cap_nhat = ?,
                    version = version + 1,
                    updated_by = ?,
                    updated_at = CURRENT_TIMESTAMP(3)
                WHERE id_don_hang = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getTenHang());
            ps.setString(2, m.getHieuBaoBi());
            ps.setString(3, m.getKhachHang());
            ps.setString(4, m.getHopDong());
            ps.setString(5, m.getQuiCach());
            ps.setString(6, m.getSize());
            ps.setString(7, m.getApsx() != null ? m.getApsx().toPlainString() : null);
            ps.setBigDecimal(8, m.getTlsx());
            ps.setString(9, m.getChungNhan());
            ps.setDate(10, parseSqlDateSafe(m.getThoiGianHoanThanh()));
            ps.setString(11, actor);
            ps.setString(12, actor);
            ps.setLong(13, idDonHang);
            ps.executeUpdate();
        }
    }

    private Date parseSqlDateSafe(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String s = raw.trim();
        for (DateTimeFormatter fmt : DATE_FMTS) {
            try {
                return Date.valueOf(LocalDate.parse(s, fmt));
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private void upsertDotGiao(
            Connection conn,
            long idDonHang,
            long idVatTu,
            int dotSo,
            String ngayCoBaoBi,
            BigDecimal soLuongBaoBi
    ) throws SQLException {
        String cleanNgay = (ngayCoBaoBi == null || ngayCoBaoBi.isBlank()) ? null : ngayCoBaoBi.trim();
        if (cleanNgay == null && soLuongBaoBi == null) {
            return;
        }

        String sql = """
                INSERT INTO ke_hoach_cap_bao_bi
                    (id_don_hang, id_vat_tu, dot_so, ngay_co_bao_bi, so_luong_bao_bi)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    ngay_co_bao_bi = VALUES(ngay_co_bao_bi),
                    so_luong_bao_bi = VALUES(so_luong_bao_bi)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, idVatTu);
            ps.setInt(3, dotSo);
            ps.setString(4, cleanNgay);
            ps.setBigDecimal(5, soLuongBaoBi != null ? soLuongBaoBi : BigDecimal.ZERO);
            ps.executeUpdate();
        }
    }

    private void updateVatTu(Connection conn, long idVatTu, TheoDoiBaoBiFull m) throws SQLException {
        String sql = """
                UPDATE danh_muc_vat_tu
                SET ma_vat_tu = ?,
                    ten_vat_tu = ?,
                    dvt = ?
                WHERE id_vat_tu = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getMaVatTu());
            ps.setString(2, m.getTenVatTu());
            ps.setString(3, m.getDvt());
            ps.setLong(4, idVatTu);
            ps.executeUpdate();
        }
    }

    private long[] resolveKeysFromContractAndCode(Connection conn, String hopDong, String maVatTu) throws SQLException {
        if (hopDong == null || hopDong.isBlank() || maVatTu == null || maVatTu.isBlank()) {
            return null;
        }
        String sql = """
                SELECT o.id_don_hang, m.id_vat_tu
                FROM don_hang_hop_dong o
                JOIN danh_muc_vat_tu m
                  ON TRIM(m.ma_vat_tu) = TRIM(?)
                WHERE TRIM(o.hop_dong) = TRIM(?)
                ORDER BY o.id_don_hang DESC
                LIMIT 1
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maVatTu.trim());
            ps.setString(2, hopDong.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new long[]{rs.getLong(1), rs.getLong(2)};
            }
        }
    }

    private boolean existsDonHang(Connection conn, long idDonHang) throws SQLException {
        String sql = "SELECT 1 FROM don_hang_hop_dong WHERE id_don_hang = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void insertPhanBoInitial(
            Connection conn,
            long idDonHang,
            long idVatTu,
            BigDecimal dinhMuc,
            BigDecimal tonRaKiem,
            String ghiChu,
            String actor
    ) throws SQLException {
        String sql = """
                INSERT INTO phan_bo_vat_tu_chi_tiet
                    (id_don_hang, id_vat_tu, so_luong_theo_dinh_muc, ton_ra_kiem, ghi_chu, version, updated_by, updated_at)
                VALUES (?, ?, ?, ?, ?, 1, ?, CURRENT_TIMESTAMP(3))
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, idVatTu);
            ps.setBigDecimal(3, dinhMuc != null ? dinhMuc : BigDecimal.ONE);
            ps.setBigDecimal(4, tonRaKiem != null ? tonRaKiem : BigDecimal.ZERO);
            ps.setString(5, ghiChu);
            ps.setString(6, actor);
            ps.executeUpdate();
        }
    }

    private <T> boolean fieldChanged(
            TheoDoiBaoBiFull base,
            TheoDoiBaoBiFull mine,
            Function<TheoDoiBaoBiFull, T> getter
    ) {
        return !valuesEqual(getter.apply(base), getter.apply(mine));
    }

    private void checkFieldConflict(
            String label,
            Object baseVal,
            Object mineVal,
            Object dbVal,
            List<FieldConflict> conflicts
    ) {
        boolean mineChanged = !valuesEqual(baseVal, mineVal);
        boolean dbChanged = !valuesEqual(baseVal, dbVal);
        if (mineChanged && dbChanged && !valuesEqual(mineVal, dbVal)) {
            conflicts.add(new FieldConflict(label, str(baseVal), str(mineVal), str(dbVal)));
        }
    }

    private <T> T mergeValue(T baseVal, T mineVal, T dbVal) {
        boolean mineChanged = !valuesEqual(baseVal, mineVal);
        if (mineChanged) {
            return mineVal;
        }
        return dbVal;
    }

    private boolean valuesEqual(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a instanceof BigDecimal bdA && b instanceof BigDecimal bdB) {
            return bdA.compareTo(bdB) == 0;
        }
        if (a instanceof String sA && b instanceof String sB) {
            return sA.trim().equals(sB.trim());
        }
        return Objects.equals(a, b);
    }

    private String str(Object v) {
        return v == null ? "" : v.toString();
    }

    private String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private PbSnapshot lockPhanBo(Connection conn, long idDonHang, long idVatTu) throws SQLException {
        String sql = """
                SELECT version, updated_by, updated_at,
                       so_luong_theo_dinh_muc, ton_ra_kiem, ghi_chu
                FROM phan_bo_vat_tu_chi_tiet
                WHERE id_don_hang = ? AND id_vat_tu = ?
                FOR UPDATE
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, idVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new PbSnapshot(
                        rs.getLong("version"),
                        rs.getString("updated_by"),
                        rs.getTimestamp("updated_at"),
                        rs.getBigDecimal("so_luong_theo_dinh_muc"),
                        rs.getBigDecimal("ton_ra_kiem"),
                        rs.getString("ghi_chu")
                );
            }
        }
    }

    private int updatePhanBoDirect(
            Connection conn,
            long idDonHang,
            long idVatTu,
            BigDecimal dinhMuc,
            BigDecimal tonRaKiem,
            String ghiChu,
            String actor
    ) throws SQLException {
        String sql = """
                UPDATE phan_bo_vat_tu_chi_tiet
                SET so_luong_theo_dinh_muc = ?,
                    ton_ra_kiem = ?,
                    ghi_chu = ?,
                    version = version + 1,
                    updated_by = ?,
                    updated_at = CURRENT_TIMESTAMP(3)
                WHERE id_don_hang = ?
                  AND id_vat_tu = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, dinhMuc);
            ps.setBigDecimal(2, tonRaKiem);
            ps.setString(3, ghiChu);
            ps.setString(4, actor);
            ps.setLong(5, idDonHang);
            ps.setLong(6, idVatTu);
            return ps.executeUpdate();
        }
    }

    private ClSnapshot lockCanLay(Connection conn, long idDonHang, String maVatTu) throws SQLException {
        String sql = """
                SELECT version, updated_by, updated_at, so_luong_can_lay, so_phieu
                FROM so_luong_bao_bi_can_lay
                WHERE id_don_hang = ? AND TRIM(ma_vat_tu) = TRIM(?)
                FOR UPDATE
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setString(2, maVatTu.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new ClSnapshot(false, 0L, null, null, null, null);
                }
                return new ClSnapshot(
                        true,
                        rs.getLong("version"),
                        rs.getString("updated_by"),
                        rs.getTimestamp("updated_at"),
                        rs.getBigDecimal("so_luong_can_lay"),
                        rs.getString("so_phieu")
                );
            }
        }
    }

    private int updateCanLayDirect(
            Connection conn,
            long idDonHang,
            String oldMaVatTu,
            String newMaVatTu,
            BigDecimal soLuongCanLay,
            String soPhieu,
            String actor
    ) throws SQLException {
        String sql = """
                UPDATE so_luong_bao_bi_can_lay
                SET ma_vat_tu = ?,
                    so_luong_can_lay = ?,
                    so_phieu = ?,
                    version = version + 1,
                    updated_by = ?,
                    updated_at = CURRENT_TIMESTAMP(3)
                WHERE id_don_hang = ?
                  AND TRIM(ma_vat_tu) = TRIM(?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newMaVatTu.trim());
            ps.setBigDecimal(2, soLuongCanLay);
            ps.setString(3, soPhieu);
            ps.setString(4, actor);
            ps.setLong(5, idDonHang);
            ps.setString(6, oldMaVatTu.trim());
            return ps.executeUpdate();
        }
    }

    private void upsertCanLay(
            Connection conn,
            long idDonHang,
            String maVatTu,
            BigDecimal soLuongCanLay,
            String soPhieu,
            String actor
    ) throws SQLException {
        String sql = """
                INSERT INTO so_luong_bao_bi_can_lay
                    (id_don_hang, ma_vat_tu, so_luong_can_lay, so_phieu, version, updated_by, updated_at)
                VALUES (?, ?, ?, ?, 1, ?, CURRENT_TIMESTAMP(3))
                ON DUPLICATE KEY UPDATE
                    so_luong_can_lay = VALUES(so_luong_can_lay),
                    so_phieu = VALUES(so_phieu),
                    version = version + 1,
                    updated_by = VALUES(updated_by),
                    updated_at = CURRENT_TIMESTAMP(3)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setString(2, maVatTu.trim());
            ps.setBigDecimal(3, soLuongCanLay);
            ps.setString(4, soPhieu);
            ps.setString(5, actor);
            ps.executeUpdate();
        }
    }

    private void insertAuditLog(
            Connection conn,
            long idDonHang,
            long idVatTu,
            String maVatTu,
            String hopDong,
            String actor,
            String action,
            String targetTable,
            TheoDoiBaoBiFull savedRow
    ) throws SQLException {
        String sql = """
            INSERT INTO audit_logs
                (action_time, app_user, action_type, target_table, record_ref, action_desc, ip_address, status)
            VALUES (CURRENT_TIMESTAMP, ?, ?, ?, ?, ?, ?, ?)
            """;

        String recordRef = idDonHang + ":" + idVatTu + ":" + (maVatTu == null ? "" : maVatTu.trim());
        String desc = "HĐ=" + safe(hopDong)
                + " | TenHang=" + safe(savedRow.getTenHang())
                + " | DM=" + safe(savedRow.getSoLuongTheoDinhMuc())
                + " | TonRK=" + safe(savedRow.getTonRaKiem())
                + " | CanLay=" + safe(savedRow.getSoLuongCanLay())
                + " | Phieu=" + safe(savedRow.getLoaiPhieu())
                + " | GhiChu=" + safe(savedRow.getGhiChu());

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, actor);
            ps.setString(2, action);
            ps.setString(3, targetTable.isBlank() ? "phan_bo_vat_tu_chi_tiet" : targetTable);
            ps.setString(4, recordRef);
            ps.setString(5, desc);
            ps.setString(6, resolveLocalIp());
            ps.setString(7, "SUCCESS");
            ps.executeUpdate();
        }
    }

    private String resolveLocalIp() {
        try {
            return java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String safe(Object v) {
        return v == null ? "" : v.toString();
    }

    private TheoDoiBaoBiFull reloadFromView(
            Connection conn,
            long idDonHang,
            long idVatTu,
            TheoDoiBaoBiFull fallback
    ) throws SQLException {
        String sql = """
                SELECT *
                FROM view_bang_theo_doi_bao_bi_full
                WHERE id_don_hang = ? AND id_vat_tu = ?
                LIMIT 1
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, idVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return fallback;
                TheoDoiBaoBiFull row = copyRow(fallback);
                row.setTenHang(getStringSafe(rs, "1_ten_hang", row.getTenHang()));
                row.setHieuBaoBi(getStringSafe(rs, "2_hieu_bao_bi", row.getHieuBaoBi()));
                row.setKhachHang(getStringSafe(rs, "3_khach_hang", row.getKhachHang()));
                row.setHopDong(getStringSafe(rs, "4_hop_dong", row.getHopDong()));
                row.setQuiCach(getStringSafe(rs, "5_qui_cach", row.getQuiCach()));
                row.setSize(getStringSafe(rs, "6_size", row.getSize()));
                row.setApsx(getBigDecimalSafe(rs, "7_apsx", row.getApsx()));
                row.setTlsx(getBigDecimalSafe(rs, "8_tlsx", row.getTlsx()));
                row.setDot1Ngay(getStringSafe(rs, "9_dot_1_ngay", row.getDot1Ngay()));
                row.setDot1SoLuong(getBigDecimalSafe(rs, "9_dot_1_so_luong", row.getDot1SoLuong()));
                row.setDot2Ngay(getStringSafe(rs, "9_dot_2_ngay", row.getDot2Ngay()));
                row.setDot2SoLuong(getBigDecimalSafe(rs, "9_dot_2_so_luong", row.getDot2SoLuong()));
                row.setDot3Ngay(getStringSafe(rs, "9_dot_3_ngay", row.getDot3Ngay()));
                row.setDot3SoLuong(getBigDecimalSafe(rs, "9_dot_3_so_luong", row.getDot3SoLuong()));
                row.setTonRaKiem(getBigDecimalSafe(rs, "10_ton_ra_kiem", row.getTonRaKiem()));
                row.setNhap(getBigDecimalSafe(rs, "11_nhap", row.getNhap()));
                row.setXuat(getBigDecimalSafe(rs, "12_xuat", row.getXuat()));
                row.setSlChuyenAnPhu(getBigDecimalSafe(rs, "13_sl_chuyen_an_phu", row.getSlChuyenAnPhu()));
                row.setSlThungCanBaoGoiThem(getBigDecimalSafe(rs, "14_sl_thung_can_bao_goi_them", row.getSlThungCanBaoGoiThem()));
                row.setSlThungCanNhanThem(getBigDecimalSafe(rs, "15_sl_thung_can_nhan_them", row.getSlThungCanNhanThem()));
                row.setChungNhan(getStringSafe(rs, "16_chung_nhan", row.getChungNhan()));
                row.setThoiGianHoanThanh(getStringSafe(rs, "17_thoi_gian_hoan_thanh", row.getThoiGianHoanThanh()));
                row.setMaVatTu(getStringSafe(rs, "18_ma_vat_tu", row.getMaVatTu()));
                row.setTenVatTu(getStringSafe(rs, "19_ten_vat_tu", row.getTenVatTu()));
                row.setDvt(getStringSafe(rs, "20_dvt", row.getDvt()));
                row.setSoLuongTheoDinhMuc(getBigDecimalSafe(rs, "21_so_luong_theo_dinh_muc", row.getSoLuongTheoDinhMuc()));
                row.setSoLuongLanhTheoHd(getBigDecimalSafe(rs, "22_so_luong_lanh_theo_hd", row.getSoLuongLanhTheoHd()));
                row.setTongSlGoiYLanhBb(getBigDecimalSafe(rs, "29_tong_sl_goi_y_lanh_bb", row.getTongSlGoiYLanhBb()));
                row.setSoLuongCanLay(getBigDecimalSafe(rs, "30_so_luong_can_lay", row.getSoLuongCanLay()));
                row.setLoaiPhieu(getStringSafe(rs, "31_loai_phieu", row.getLoaiPhieu()));
                row.setChuaThayBaoBi(getStringSafe(rs, "32_chua_thay_bao_bi", row.getChuaThayBaoBi()));
                row.setGhiChu(getStringSafe(rs, "33_ghi_chu", row.getGhiChu()));
                row.setTonKhoVatTu(getBigDecimalSafe(rs, "35_ton_kho_vat_tu", row.getTonKhoVatTu()));
                row.setTonKhoTong(getBigDecimalSafe(rs, "36_ton_kho_tong", row.getTonKhoTong()));
                row.setIdDonHang(getLongSafe(rs, "id_don_hang", idDonHang));
                row.setIdVatTu(getLongSafe(rs, "id_vat_tu", idVatTu));
                row.setPbVersion(getLongSafe(rs, "pb_version", row.getPbVersion()));
                row.setPbUpdatedBy(getStringSafe(rs, "pb_updated_by", row.getPbUpdatedBy()));
                row.setClVersion(getLongSafe(rs, "cl_version", row.getClVersion()));
                row.setClUpdatedBy(getStringSafe(rs, "cl_updated_by", row.getClUpdatedBy()));
                return row;
            }
        }
    }

    private BigDecimal getBigDecimalSafe(ResultSet rs, String col, BigDecimal fallback) {
        try {
            return rs.getBigDecimal(col);
        } catch (SQLException ignored) {
            return fallback;
        }
    }

    private String getStringSafe(ResultSet rs, String col, String fallback) {
        try {
            return rs.getString(col);
        } catch (SQLException ignored) {
            return fallback;
        }
    }

    private long getLongSafe(ResultSet rs, String col, long fallback) {
        try {
            return rs.getLong(col);
        } catch (SQLException ignored) {
            return fallback;
        }
    }

    public static TheoDoiBaoBiFull copyRow(TheoDoiBaoBiFull src) {
        TheoDoiBaoBiFull dst = new TheoDoiBaoBiFull();
        dst.setId(src.getId());
        dst.setVersion(src.getVersion());
        dst.setUpdatedBy(src.getUpdatedBy());
        dst.setUpdatedAt(src.getUpdatedAt());

        dst.setIdDonHang(src.getIdDonHang());
        dst.setIdVatTu(src.getIdVatTu());
        dst.setPbVersion(src.getPbVersion());
        dst.setPbUpdatedBy(src.getPbUpdatedBy());
        dst.setClVersion(src.getClVersion());
        dst.setClUpdatedBy(src.getClUpdatedBy());

        dst.setTenHang(src.getTenHang());
        dst.setHieuBaoBi(src.getHieuBaoBi());
        dst.setKhachHang(src.getKhachHang());
        dst.setHopDong(src.getHopDong());
        dst.setQuiCach(src.getQuiCach());
        dst.setSize(src.getSize());
        dst.setApsx(src.getApsx());
        dst.setTlsx(src.getTlsx());
        dst.setDot1Ngay(src.getDot1Ngay());
        dst.setDot1SoLuong(src.getDot1SoLuong());
        dst.setDot2Ngay(src.getDot2Ngay());
        dst.setDot2SoLuong(src.getDot2SoLuong());
        dst.setDot3Ngay(src.getDot3Ngay());
        dst.setDot3SoLuong(src.getDot3SoLuong());
        dst.setTonRaKiem(src.getTonRaKiem());
        dst.setNhap(src.getNhap());
        dst.setXuat(src.getXuat());
        dst.setSlChuyenAnPhu(src.getSlChuyenAnPhu());
        dst.setSlThungCanBaoGoiThem(src.getSlThungCanBaoGoiThem());
        dst.setSlThungCanNhanThem(src.getSlThungCanNhanThem());
        dst.setChungNhan(src.getChungNhan());
        dst.setThoiGianHoanThanh(src.getThoiGianHoanThanh());
        dst.setMaVatTu(src.getMaVatTu());
        dst.setTenVatTu(src.getTenVatTu());
        dst.setDvt(src.getDvt());
        dst.setSoLuongTheoDinhMuc(src.getSoLuongTheoDinhMuc());
        dst.setSoLuongLanhTheoHd(src.getSoLuongLanhTheoHd());
        dst.setTonNgam(src.getTonNgam());
        dst.setSlPhanBoMoi(src.getSlPhanBoMoi());
        dst.setSlPhanBo(src.getSlPhanBo());
        dst.setLxh(src.getLxh());
        dst.setTbb(src.getTbb());
        dst.setKhPhanBo(src.getKhPhanBo());
        dst.setTongSlGoiYLanhBb(src.getTongSlGoiYLanhBb());
        dst.setSoLuongCanLay(src.getSoLuongCanLay());
        dst.setLoaiPhieu(src.getLoaiPhieu());
        dst.setChuaThayBaoBi(src.getChuaThayBaoBi());
        dst.setGhiChu(src.getGhiChu());
        dst.setTrangThai(src.getTrangThai());
        dst.setTonKhoVatTu(src.getTonKhoVatTu());
        dst.setTonKhoTong(src.getTonKhoTong());
        return dst;
    }
}
