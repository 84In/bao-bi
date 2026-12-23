package com.stapimex.baobi.view;

import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import com.stapimex.baobi.service.TheoDoiBaoBiSaveService;
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.text.DecimalFormat;

public class TheoDoiBaoBiEditDialog extends Dialog<TheoDoiBaoBiEditDialog.EditResult> {

    public record EditResult(TheoDoiBaoBiFull baseSnapshot, TheoDoiBaoBiFull editedRow) {}

    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.####");
    private static final String LOCKED_STYLE =
            "-fx-background-color: #f1f5f9; -fx-text-fill: #475569; -fx-border-color: #cbd5e1; -fx-opacity: 1; -fx-font-size: 13px; -fx-pref-height: 32;";
    private static final String EDIT_STYLE =
            "-fx-background-color: #ffffff; -fx-border-color: #94a3b8; -fx-font-size: 13px; -fx-pref-height: 32;";

    private final TheoDoiBaoBiFull baseSnapshot;

    public TheoDoiBaoBiEditDialog(TheoDoiBaoBiFull row) {
        this.baseSnapshot = TheoDoiBaoBiSaveService.copyRow(row);

        setTitle("Chỉnh sửa dòng theo dõi bao bì");
        setResizable(true);
        setHeaderText("Hợp đồng: " + safe(row.getHopDong())
                + "  |  Mã VT: " + safe(row.getMaVatTu())
                + "  |  PB v" + row.getPbVersion()
                + "  |  CL v" + row.getClVersion());

        ButtonType btnSave = new ButtonType("Lưu thay đổi", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancel = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(btnSave, btnCancel);

        // ===== 5 TRƯỜNG LƯU CSDL CÓ KIỂM TRA XUNG ĐỘT =====
        TextField tfDinhMuc = editField(fmtNum(row.getSoLuongTheoDinhMuc()));
        TextField tfTonRaKiem = editField(fmtNum(row.getTonRaKiem()));
        TextField tfCanLay = editField(fmtNum(row.getSoLuongCanLay()));
        TextField tfLoaiPhieu = editField(row.getLoaiPhieu());
        TextArea taGhiChu = new TextArea(safe(row.getGhiChu()));
        taGhiChu.setPrefRowCount(2);
        taGhiChu.setWrapText(true);

        // ===== CÁC Ô THÔNG TIN ĐÃ MỞ KHÓA CHO CHỈNH SỬA =====
        TextField tfTenHang = editField(row.getTenHang());
        TextField tfHieuBaoBi = editField(row.getHieuBaoBi());
        TextField tfMaVatTu = editField(row.getMaVatTu());
        TextField tfTenVatTu = editField(row.getTenVatTu());
        TextField tfDvt = editField(row.getDvt());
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

        TextField tfNhap = editField(fmtNum(row.getNhap()));
        TextField tfXuat = editField(fmtNum(row.getXuat()));
        TextField tfSlChuyenAnPhu = editField(fmtNum(row.getSlChuyenAnPhu()));
        TextField tfChungNhan = editField(row.getChungNhan());
        TextField tfThoiGianHt = editField(row.getThoiGianHoanThanh());
        TextField tfChuaThayBb = editField(row.getChuaThayBaoBi());

        // ===== CÁC Ô CÔNG THỨC — KHÓA CHỈ ĐỌC =====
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

        GridPane coreEditGrid = newGrid();
        int cr = 0;
        addPair(coreEditGrid, cr++, "SL định mức (xuất phiếu)", tfDinhMuc, "Tồn/Rà kiểm (14)", tfTonRaKiem);
        addPair(coreEditGrid, cr++, "SL cần lấy (30) (xuất phiếu)", tfCanLay, "Loại phiếu (31)", tfLoaiPhieu);
        addFull(coreEditGrid, cr++, "Ghi chú (32)", taGhiChu);

        GridPane infoEditGrid = newGrid();
        int ir = 0;
        addPair(infoEditGrid, ir++, "Tên hàng (1)", tfTenHang, "N.Hiệu bao bì (2)", tfHieuBaoBi);
        addPair(infoEditGrid, ir++, "Mã vật tư (3)", tfMaVatTu, "ĐVT (5)", tfDvt);
        addFull(infoEditGrid, ir++, "Tên vật tư (4)", tfTenVatTu);
        addPair(infoEditGrid, ir++, "Khách hàng (6)", tfKhachHang, "Hợp đồng (7)", tfHopDong);
        addPair(infoEditGrid, ir++, "Qui cách (8)", tfQuiCach, "Size (9)", tfSize);
        addPair(infoEditGrid, ir++, "APSX (10)", tfApsx, "TLSX", tfTlsx);
        addPair(infoEditGrid, ir++, "Đợt 1 - Ngày", tfDot1Ngay, "Đợt 1 - SL", tfDot1Sl);
        addPair(infoEditGrid, ir++, "Đợt 2 - Ngày", tfDot2Ngay, "Đợt 2 - SL", tfDot2Sl);
        addPair(infoEditGrid, ir++, "Đợt 3 - Ngày", tfDot3Ngay, "Đợt 3 - SL", tfDot3Sl);
        addPair(infoEditGrid, ir++, "Nhập (15)", tfNhap, "Xuất (16)", tfXuat);
        addPair(infoEditGrid, ir++, "SL Chuyển An Phú (17)", tfSlChuyenAnPhu, "Chưa thay BB (22)", tfChuaThayBb);
        addPair(infoEditGrid, ir++, "Chứng nhận (20)", tfChungNhan, "Thời gian HT (21)", tfThoiGianHt);

        GridPane lockGrid = newGrid();
        int lr = 0;
        addPair(lockGrid, lr++, "SL lãnh theo HĐ (12)", lockLanhTheoHd, "SL bao gói thêm (18)", lockBaoGoiThem);
        addPair(lockGrid, lr++, "SL cần nhận thêm (19)", lockNhanThem, "SL Tồn kho XNTL", lockTonKhoXntl);
        addPair(lockGrid, lr++, "Tồn ngậm (23)", lockTonNgam, "SL phân bổ mới (24)", lockPhanBoMoi);
        addPair(lockGrid, lr++, "SL phân bổ (25)", lockPhanBo, "LXH (26)", lockLxh);
        addPair(lockGrid, lr++, "TBB (27)", lockTbb, "KH phân bổ (28)", lockKhPhanBo);
        addPair(lockGrid, lr++, "Tổng gợi ý lãnh BB (29)", lockTongGoiY, "SL Tồn kho Tổng", lockTonKhoTong);

        Label lblCoreTitle = sectionLabel("5 trường lưu xuống CSDL (có kiểm tra xung đột)", "#0284c7");
        Label lblInfoTitle = sectionLabel("Thông tin đơn hàng, đợt giao & tồn kho (cho phép chỉnh sửa)", "#0f766e");
        Label lblLockTitle = sectionLabel("Cột công thức tính toán (khóa chỉ đọc)", "#dc2626");

        VBox content = new VBox(12, lblCoreTitle, coreEditGrid, lblInfoTitle, infoEditGrid, lblLockTitle, lockGrid);
        content.setPadding(new Insets(14));
        content.setStyle("-fx-font-size: 13px;");

        Rectangle2D sb = Screen.getPrimary().getVisualBounds();
        double prefW = Math.min(1080, sb.getWidth() * 0.88);
        double prefH = Math.min(740, sb.getHeight() * 0.86);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(prefW, prefH);
        getDialogPane().setContent(scroll);
        getDialogPane().setPrefSize(prefW, prefH + 80);

        setOnShown(ev -> {
            Window win = getDialogPane().getScene() != null ? getDialogPane().getScene().getWindow() : null;
            if (win instanceof Stage stage) {
                Rectangle2D vb = Screen.getScreensForRectangle(stage.getX(), stage.getY(), 1, 1)
                        .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
                double w = Math.min(1100, vb.getWidth() * 0.88);
                double h = Math.min(780, vb.getHeight() * 0.88);
                stage.setMinWidth(880);
                stage.setMinHeight(580);
                stage.setWidth(w);
                stage.setHeight(h);
                stage.setX(vb.getMinX() + (vb.getWidth() - w) / 2.0);
                stage.setY(vb.getMinY() + (vb.getHeight() - h) / 2.0);
            }
        });

        setResultConverter(btn -> {
            if (btn != btnSave) {
                return null;
            }
            TheoDoiBaoBiFull edited = TheoDoiBaoBiSaveService.copyRow(this.baseSnapshot);

            edited.setSoLuongTheoDinhMuc(parseDecimal(tfDinhMuc.getText()));
            edited.setTonRaKiem(parseDecimal(tfTonRaKiem.getText()));
            edited.setSoLuongCanLay(parseDecimal(tfCanLay.getText()));
            edited.setLoaiPhieu(tfLoaiPhieu.getText().trim());
            edited.setGhiChu(taGhiChu.getText().trim());

            edited.setTenHang(tfTenHang.getText().trim());
            edited.setHieuBaoBi(tfHieuBaoBi.getText().trim());
            edited.setMaVatTu(tfMaVatTu.getText().trim());
            edited.setTenVatTu(tfTenVatTu.getText().trim());
            edited.setDvt(tfDvt.getText().trim());
            edited.setKhachHang(tfKhachHang.getText().trim());
            edited.setHopDong(tfHopDong.getText().trim());
            edited.setQuiCach(tfQuiCach.getText().trim());
            edited.setSize(tfSize.getText().trim());
            edited.setApsx(parseDecimal(tfApsx.getText()));
            edited.setTlsx(parseDecimal(tfTlsx.getText()));

            edited.setDot1Ngay(tfDot1Ngay.getText().trim());
            edited.setDot1SoLuong(parseDecimal(tfDot1Sl.getText()));
            edited.setDot2Ngay(tfDot2Ngay.getText().trim());
            edited.setDot2SoLuong(parseDecimal(tfDot2Sl.getText()));
            edited.setDot3Ngay(tfDot3Ngay.getText().trim());
            edited.setDot3SoLuong(parseDecimal(tfDot3Sl.getText()));

            edited.setNhap(parseDecimal(tfNhap.getText()));
            edited.setXuat(parseDecimal(tfXuat.getText()));
            edited.setSlChuyenAnPhu(parseDecimal(tfSlChuyenAnPhu.getText()));
            edited.setChungNhan(tfChungNhan.getText().trim());
            edited.setThoiGianHoanThanh(tfThoiGianHt.getText().trim());
            edited.setChuaThayBaoBi(tfChuaThayBb.getText().trim());

            return new EditResult(this.baseSnapshot, edited);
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
        g.setHgap(12);
        g.setVgap(10);
        ColumnConstraints cLabel1 = new ColumnConstraints();
        cLabel1.setMinWidth(175);
        ColumnConstraints cInput1 = new ColumnConstraints();
        cInput1.setHgrow(Priority.ALWAYS);
        ColumnConstraints cLabel2 = new ColumnConstraints();
        cLabel2.setMinWidth(165);
        ColumnConstraints cInput2 = new ColumnConstraints();
        cInput2.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(cLabel1, cInput1, cLabel2, cInput2);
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
