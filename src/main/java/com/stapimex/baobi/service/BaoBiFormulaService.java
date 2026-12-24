package com.stapimex.baobi.service;

import com.stapimex.baobi.model.TheoDoiBaoBiFull;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BaoBiFormulaService {

    private static final Pattern PATTERN_LB_X_COUNT =
            Pattern.compile("(?i)(\\d+(?:\\.\\d+)?)\\s*LB\\s*S?\\s*X\\s*(\\d+(?:\\.\\d+)?)");
    private static final Pattern PATTERN_KG_X_COUNT =
            Pattern.compile("(?i)(\\d+(?:\\.\\d+)?)\\s*KG\\s*X\\s*(\\d+(?:\\.\\d+)?)");
    private static final Pattern PATTERN_TRAILING_NUM =
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*$");

    private static final BigDecimal LB_TO_KG = new BigDecimal("0.45359237");

    /**
     * Áp dụng công thức quy đổi bọc PE, thùng cần báo gói/nhận thêm và gợi ý lãnh BB
     * tương đương logic VBA LoadDataGeneric.
     */
    public void applyFormulas(List<TheoDoiBaoBiFull> rows, Map<String, BigDecimal> heSoQuyDoiMap) {
        if (rows == null || rows.isEmpty()) {
            return;
        }

        for (TheoDoiBaoBiFull row : rows) {
            String maVT = trimToEmpty(row.getMaVatTu()).toUpperCase(Locale.ROOT);
            if (row.getIdVatTu() <= 0 && maVT.isEmpty()) {
                // Hợp đồng chưa gắn vật tư nào: giữ trống các cột tính toán vật tư
                continue;
            }
            String dvt = trimToEmpty(row.getDvt()).toLowerCase(Locale.ROOT);

            BigDecimal heSoPe = BigDecimal.ZERO;
            if ("kg".equals(dvt) && heSoQuyDoiMap != null) {
                BigDecimal mapped = heSoQuyDoiMap.get(maVT);
                if (mapped != null && mapped.compareTo(BigDecimal.ZERO) > 0) {
                    heSoPe = mapped;
                }
            }

            BigDecimal dinhMuc = nz(row.getSoLuongTheoDinhMuc(), BigDecimal.ONE);
            BigDecimal tlsx = nz(row.getTlsx(), BigDecimal.ZERO);
//            BigDecimal tonNgam = nz(row.getTonNgam(), BigDecimal.ZERO);
            BigDecimal nhap = nz(row.getNhap(), BigDecimal.ZERO);
            BigDecimal xuatRaw = nz(row.getXuat(), BigDecimal.ZERO);
            BigDecimal tonRaKiem = nz(row.getTonRaKiem(), BigDecimal.ZERO);
            BigDecimal slChuyenAnPhu = nz(row.getSlChuyenAnPhu(), BigDecimal.ZERO);

            // 1. Quy đổi 12_xuat (cột U) sang KG nếu DVT = kg và có hệ số PE
            BigDecimal xuatQuyDoi = xuatRaw;
            if (heSoPe.compareTo(BigDecimal.ZERO) > 0) {
                xuatQuyDoi = xuatRaw.divide(heSoPe, 2, RoundingMode.HALF_UP);
                row.setXuat(xuatQuyDoi);
            }

            // 2. Tính 22_so_luong_lanh_theo_hd (cột L)
            BigDecimal slLanhTheoHd = tlsx.multiply(dinhMuc);
            if (heSoPe.compareTo(BigDecimal.ZERO) > 0) {
                slLanhTheoHd = slLanhTheoHd.divide(heSoPe, 2, RoundingMode.HALF_UP);
            } else {
                slLanhTheoHd = slLanhTheoHd.setScale(2, RoundingMode.HALF_UP);
            }
            row.setSoLuongLanhTheoHd(slLanhTheoHd);

            // 3. 14_sl_thung_can_bao_goi_them (cột W): (18) = (12) - (16) = SL lãnh theo HĐ - Xuất (không âm)
            BigDecimal baoGoiThem = slLanhTheoHd.subtract(xuatQuyDoi).setScale(2, RoundingMode.HALF_UP);
            if (baoGoiThem.compareTo(BigDecimal.ZERO) < 0) {
                baoGoiThem = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
            row.setSlThungCanBaoGoiThem(baoGoiThem);

            // 4. 15_sl_thung_can_nhan_them (cột X): SL lãnh theo HĐ - Tồn rà kiểm - Nhập + SL chuyển An Phú (không âm)
            BigDecimal nhanThem = slLanhTheoHd
                    .subtract(tonRaKiem)
                    .subtract(nhap)
                    .add(slChuyenAnPhu)
                    .setScale(2, RoundingMode.HALF_UP);
            if (nhanThem.compareTo(BigDecimal.ZERO) < 0) {
                nhanThem = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
            row.setSlThungCanNhanThem(nhanThem);

            // 5. 29_tong_sl_goi_y_lanh_bb (cột AJ): tính từ phân bổ AD:AF + quy cách + hệ số PE
            BigDecimal sumPhanBo = nz(row.getSlPhanBoMoi(), BigDecimal.ZERO)
                    .add(nz(row.getSlPhanBo(), BigDecimal.ZERO))
                    .add(nz(row.getLxh(), BigDecimal.ZERO));

            boolean hasAnyPb = row.getSlPhanBoMoi() != null
                    || row.getSlPhanBo() != null
                    || row.getLxh() != null
                    || row.getTbb() != null
                    || row.getKhPhanBo() != null;

            if (sumPhanBo.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal kgThung = quyCachRaKg(row.getQuiCach());
                if (kgThung.compareTo(BigDecimal.ZERO) <= 0) {
                    kgThung = BigDecimal.ONE;
                }

                BigDecimal goiY = sumPhanBo
                        .divide(kgThung, 8, RoundingMode.HALF_UP)
                        .multiply(dinhMuc);

                if (heSoPe.compareTo(BigDecimal.ZERO) > 0) {
                    goiY = goiY.divide(heSoPe, 8, RoundingMode.HALF_UP);
                }

                row.setTongSlGoiYLanhBb(goiY.setScale(0, RoundingMode.CEILING).setScale(2, RoundingMode.HALF_UP));
            } else if (hasAnyPb) {
                row.setTongSlGoiYLanhBb(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            } else {
                row.setTongSlGoiYLanhBb(null);
            }
        }
    }

    /**
     * Tương đương hàm QuyCachRaKg trong VBA (hỗ trợ 2LBSX16, 1.5LBSX20, KGx..., fallback số cuối).
     */
    public BigDecimal quyCachRaKg(String quiCach) {
        String s = trimToEmpty(quiCach);
        if (s.isEmpty()) {
            return BigDecimal.ONE;
        }

        Matcher mLb = PATTERN_LB_X_COUNT.matcher(s);
        if (mLb.find()) {
            BigDecimal lb = new BigDecimal(mLb.group(1));
            BigDecimal count = new BigDecimal(mLb.group(2));
            return lb.multiply(LB_TO_KG).multiply(count, MathContext.DECIMAL64);
        }

        Matcher mKg = PATTERN_KG_X_COUNT.matcher(s);
        if (mKg.find()) {
            BigDecimal kg = new BigDecimal(mKg.group(1));
            BigDecimal count = new BigDecimal(mKg.group(2));
            return kg.multiply(count, MathContext.DECIMAL64);
        }

        Matcher mNum = PATTERN_TRAILING_NUM.matcher(s);
        if (mNum.find()) {
            BigDecimal val = new BigDecimal(mNum.group(1));
            if (val.compareTo(BigDecimal.ZERO) > 0) {
                return val;
            }
        }

        return BigDecimal.ONE;
    }

    private BigDecimal nz(BigDecimal val, BigDecimal fallback) {
        return val != null ? val : fallback;
    }

    private String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }
}