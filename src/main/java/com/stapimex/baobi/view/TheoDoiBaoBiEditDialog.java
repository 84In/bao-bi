package com.stapimex.baobi.view;

import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.DecimalFormat;

public class TheoDoiBaoBiEditDialog extends Dialog<TheoDoiBaoBiFull> {

    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.####");
    private static final String LOCKED_STYLE =
            "-fx-background-color: #f1f5f9; -fx-text-fill: #475569; -fx-border-color: #cbd5e1; -fx-opacity: 1;";
    private static final String EDIT_STYLE =
            "-fx-background-color: #ffffff; -fx-border-color: #94a3b8;";

    public TheoDoiBaoBiEditDialog(TheoDoiBaoBiFull row) {
        setTitle("Chỉnh sửa dòng theo dõi bao bì");
        setHeaderText("Hợp đồng: " + safe(row.getHopDong()) + "  |  Mã VT: " + safe(row.getMaVatTu()));

        ButtonType btnSave = new ButtonType("Lưu thay đổi", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancel = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(btnSave, btnCancel);

        // ===== CÁC Ô CHO PHÉP CHỈNH SỬA (gồm SL định mức & SL cần lấy để xuất phiếu) =====
        TextField tfTenHang = editField(row.getTenHang());
        TextField tfHieuBaoBi = editField(row.getHieuBaoBi());
        TextField tfMaVatTu = editField(row.getMaVatTu());
        TextField tfTenVatTu = editField(row.getTenVatTu());
        TextField tfDvt = editField(row.getDvt());
        TextField tfDinhMuc = editField(fmtNum(row.getSoLuongTheoDinhMuc()));
        TextField tfKhachHang = editField(row.getKhachHang());
        TextField tfHopDong = editField(row.getHopDong());
        TextField tfQuiCach = editField(row.getQuiCach());
        TextField tfSize = editField(row.getSize());
        TextField tfApsx = editField(fmtNum(row.getApsx()));
        TextField tfTlsx = editField(fmtNum(row.getTlsx()));

        TextField tfDot1Ngay = editField(row.getDot1Ngay());
        TextField tfDot1Sl = editField(fmtNum(row.getDot1SoLuong()));
        TextField tfDot2Ngay = editField(row.getDot2Ngay());
        TextField tfDot2Sl = editField(fmtNum(row.getDot2SoLuong()));
        TextField tfDot3Ngay = editField(row.getDot3Ngay());
        TextField tfDot3Sl = editField(fmtNum(row.getDot3SoLuong()));

        TextField tfTonRaKiem = editField(fmtNum(row.getTonRaKiem()));
        TextField tfNhap = editField(fmtNum(row.getNhap()));
        TextField tfXuat = editField(fmtNum(row.getXuat()));
        TextField tfSlChuyenAnPhu = editField(fmtNum(row.getSlChuyenAnPhu()));
        TextField tfChungNhan = editField(row.getChungNhan());
        TextField tfThoiGianHt = editField(row.getThoiGianHoanThanh());
        TextField tfChuaThayBb = editField(row.getChuaThayBaoBi());
        TextField tfCanLay = editField(fmtNum(row.getSoLuongCanLay()));
        TextField tfLoaiPhieu = editField(row.getLoaiPhieu());

        TextArea taGhiChu = new TextArea(safe(row.getGhiChu()));
        taGhiChu.setPrefRowCount(2);
        taGhiChu.setWrapText(true);

        // ===== CÁC Ô CÔNG THỨC — KHÓA CHẶT =====
        TextField lockLanhTheoHd = lockedField(fmtNum(row.getSoLuongLanhTheoHd()));
        TextField lockBaoGoiThem = lockedField(fmtNum(row.getSlThungCanBaoGoiThem()));
        TextField lockNhanThem = lockedField(fmtNum(row.getSlThungCanNhanThem()));
        TextField lockTonKhoXntl = lockedField(fmtNum(row.getTonKhoVatTu()));
        TextField lockTonNgam = lockedField(fmtNum(row.getTonNgam()));
        TextField lockPhanBoMoi = lockedField(fmtNum(row.getSlPhanBoMoi()));
        TextField lockPhanBo = lockedField(fmtNum(row.getSlPhanBo()));
        TextField lockLxh = lockedField(fmtNum(row.getLxh()));
        TextField lockTbb = lockedField(fmtNum(row.getTbb()));
        TextField lockKhPhanBo = lockedField(fmtNum(row.getKhPhanBo()));
        TextField lockTongGoiY = lockedField(fmtNum(row.getTongSlGoiYLanhBb()));
        TextField lockTonKhoTong = lockedField(fmtNum(row.getTonKhoTong()));

        GridPane editGrid = newGrid();
        int r = 0;
        addPair(editGrid, r++, "Tên hàng (1)", tfTenHang, "N.Hiệu bao bì (2)", tfHieuBaoBi);
        addPair(editGrid, r++, "Mã vật tư (3)", tfMaVatTu, "ĐVT (5)", tfDvt);
        addFull(editGrid, r++, "Tên vật tư (4)", tfTenVatTu);
        addPair(editGrid, r++, "SL định mức (xuất phiếu)", tfDinhMuc, "SL cần lấy (30) (xuất phiếu)", tfCanLay);
        addPair(editGrid, r++, "Khách hàng (6)", tfKhachHang, "Hợp đồng (7)", tfHopDong);
        addPair(editGrid, r++, "Qui cách (8)", tfQuiCach, "Size (9)", tfSize);
        addPair(editGrid, r++, "APSX (10)", tfApsx, "TLSX", tfTlsx);
        addPair(editGrid, r++, "Đợt 1 - Ngày", tfDot1Ngay, "Đợt 1 - SL", tfDot1Sl);
        addPair(editGrid, r++, "Đợt 2 - Ngày", tfDot2Ngay, "Đợt 2 - SL", tfDot2Sl);
        addPair(editGrid, r++, "Đợt 3 - Ngày", tfDot3Ngay, "Đợt 3 - SL", tfDot3Sl);
        addPair(editGrid, r++, "Tồn/Rà kiểm (14)", tfTonRaKiem, "Nhập (15)", tfNhap);
        addPair(editGrid, r++, "Xuất (16)", tfXuat, "SL Chuyển An Phú (17)", tfSlChuyenAnPhu);
        addPair(editGrid, r++, "Chứng nhận (20)", tfChungNhan, "Thời gian HT (21)", tfThoiGianHt);
        addPair(editGrid, r++, "Chưa thay BB (22)", tfChuaThayBb, "Loại phiếu (31)", tfLoaiPhieu);
        addFull(editGrid, r++, "Ghi chú (32)", taGhiChu);

        GridPane lockGrid = newGrid();
        int lr = 0;
        addPair(lockGrid, lr++, "SL lãnh theo HĐ (12)", lockLanhTheoHd, "SL bao gói thêm (18)", lockBaoGoiThem);
        addPair(lockGrid, lr++, "SL cần nhận thêm (19)", lockNhanThem, "SL Tồn kho XNTL", lockTonKhoXntl);
        addPair(lockGrid, lr++, "Tồn ngậm (23)", lockTonNgam, "SL phân bổ mới (24)", lockPhanBoMoi);
        addPair(lockGrid, lr++, "SL phân bổ (25)", lockPhanBo, "LXH (26)", lockLxh);
        addPair(lockGrid, lr++, "TBB (27)", lockTbb, "KH phân bổ (28)", lockKhPhanBo);
        addPair(lockGrid, lr++, "Tổng gợi ý lãnh BB (29)", lockTongGoiY, "SL Tồn kho Tổng", lockTonKhoTong);

        Label lblEditTitle = sectionLabel("Thông tin được phép chỉnh sửa", "#0284c7");
        Label lblLockTitle = sectionLabel("Cột công thức tính toán (khóa chỉ đọc)", "#dc2626");

        VBox content = new VBox(10, lblEditTitle, editGrid, lblLockTitle, lockGrid);
        content.setPadding(new Insets(10));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(780, 560);
        getDialogPane().setContent(scroll);

        setResultConverter(btn -> {
            if (btn != btnSave) {
                return null;
            }
            row.setTenHang(tfTenHang.getText().trim());
            row.setHieuBaoBi(tfHieuBaoBi.getText().trim());
            row.setMaVatTu(tfMaVatTu.getText().trim());
            row.setTenVatTu(tfTenVatTu.getText().trim());
            row.setDvt(tfDvt.getText().trim());
            row.setSoLuongTheoDinhMuc(parseDecimal(tfDinhMuc.getText()));
            row.setKhachHang(tfKhachHang.getText().trim());
            row.setHopDong(tfHopDong.getText().trim());
            row.setQuiCach(tfQuiCach.getText().trim());
            row.setSize(tfSize.getText().trim());
            row.setApsx(parseDecimal(tfApsx.getText()));
            row.setTlsx(parseDecimal(tfTlsx.getText()));

            row.setDot1Ngay(tfDot1Ngay.getText().trim());
            row.setDot1SoLuong(parseDecimal(tfDot1Sl.getText()));
            row.setDot2Ngay(tfDot2Ngay.getText().trim());
            row.setDot2SoLuong(parseDecimal(tfDot2Sl.getText()));
            row.setDot3Ngay(tfDot3Ngay.getText().trim());
            row.setDot3SoLuong(parseDecimal(tfDot3Sl.getText()));

            row.setTonRaKiem(parseDecimal(tfTonRaKiem.getText()));
            row.setNhap(parseDecimal(tfNhap.getText()));
            row.setXuat(parseDecimal(tfXuat.getText()));
            row.setSlChuyenAnPhu(parseDecimal(tfSlChuyenAnPhu.getText()));
            row.setChungNhan(tfChungNhan.getText().trim());
            row.setThoiGianHoanThanh(tfThoiGianHt.getText().trim());
            row.setChuaThayBaoBi(tfChuaThayBb.getText().trim());
            row.setSoLuongCanLay(parseDecimal(tfCanLay.getText()));
            row.setLoaiPhieu(tfLoaiPhieu.getText().trim());
            row.setGhiChu(taGhiChu.getText().trim());
            return row;
        });
    }

    private TextField editField(String value) {
        TextField tf = new TextField(safe(value));
        tf.setStyle(EDIT_STYLE);
        return tf;
    }

    private TextField lockedField(String value) {
        TextField tf = new TextField(safe(value));
        tf.setEditable(false);
        tf.setFocusTraversable(false);
        tf.setStyle(LOCKED_STYLE);
        return tf;
    }

    private GridPane newGrid() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        return g;
    }

    private void addPair(GridPane g, int row, String l1, Node n1, String l2, Node n2) {
        g.add(new Label(l1), 0, row);
        g.add(n1, 1, row);
        if (!l2.isEmpty()) {
            g.add(new Label(l2), 2, row);
            g.add(n2, 3, row);
        }
    }

    private void addFull(GridPane g, int row, String label, Node node) {
        g.add(new Label(label), 0, row);
        g.add(node, 1, row, 3, 1);
    }

    private Label sectionLabel(String text, String colorHex) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: " + colorHex + ";");
        return lbl;
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private String fmtNum(BigDecimal val) {
        return val == null ? "" : NUM_FMT.format(val);
    }

    private BigDecimal parseDecimal(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.trim().replace(",", "");
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
