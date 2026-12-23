package com.stapimex.baobi.view;

import com.stapimex.baobi.model.DonHang;
import com.stapimex.baobi.model.TrangThaiDonHang;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.Function;

public class DonHangView extends BorderPane {

    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final String ALL_CUSTOMERS = "Tất cả khách hàng";
    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0");

    private final ObservableList<DonHang> masterData = FXCollections.observableArrayList();

    // --- KPI Labels ---
    private final Label lblTongDon = new Label("0");
    private final Label lblDangXuLy = new Label("0");
    private final Label lblTamNgung = new Label("0");
    private final Label lblHoanThanh = new Label("0");

    // --- Thanh công cụ & lọc ---
    private final TextField txtTimKiem = new TextField();
    private final ComboBox<TrangThaiDonHang> cboFilterTrangThai = new ComboBox<>();
    private final ComboBox<String> cboFilterKhachHang = new ComboBox<>();
    private final Button btnXoaLoc = new Button("Xóa lọc");
    private final Label lblDemDong = new Label("Hiển thị 0 dòng");

    private final Button btnLamMoi = new Button("Làm mới");
    private final Button btnXuatExcel = new Button("Xuất Excel");
    private final Button btnNhapVatTu = new Button("📦 Nhập vật tư");
    private final Button btnDoiMaVatTu = new Button("🔄 Đổi mã VT");
    private final Button btnChuyenHd = new Button("🔀 Chuyển HĐ");
    private final Button btnThemHeader = new Button("+ Thêm hợp đồng");

    // --- Bảng dữ liệu ---
    private final TableView<DonHang> table = new TableView<>();

    // --- Form bên phải ---
    private final Label lblFormMode = new Label("Đang thêm mới");
    private final TextField txtHopDong = new TextField();
    private final TextField txtTenHang = new TextField();
    private final TextField txtSize = new TextField();
    private final TextField txtHieuBaoBi = new TextField();
    private final TextField txtKhachHang = new TextField();
    private final TextField txtQuiTrinh = new TextField();
    private final TextField txtQuiCach = new TextField();
    private final TextField txtNgayHaccp = new TextField();
    private final TextField txtTruyXuat = new TextField();
    private final TextField txtApsx = new TextField();
    private final TextField txtTlsx = new TextField();
    private final TextField txtChungNhan = new TextField();
    private final DatePicker dpHanHoanThanh = new DatePicker();
    private final ComboBox<TrangThaiDonHang> cboTrangThai = new ComboBox<>();
    private final TextArea txtGhiChu = new TextArea();

    private final Button btnLuu = new Button("Thêm hợp đồng");
    private final Button btnTaoMoi = new Button("Làm trống");
    private final Button btnTamNgung = new Button("Tạm ngưng");
    private final Button btnHoanThanh = new Button("Hoàn thành");
    private final Button btnXoa = new Button("Xóa đơn hàng");

    private final Label lblStatus = new Label("Sẵn sàng");

    public DonHangView() {
        setStyle("-fx-background-color: #f6f8fa;");
        setPadding(new Insets(16));

        setTop(buildTopSection());
        setCenter(buildMainSplit());
        setBottom(buildStatusBar());

        table.setItems(masterData);
        setFormEditMode(null, null);
    }

    // ==================== 1. HEADER & KPI CARDS ====================
    private VBox buildTopSection() {
        Label title = new Label("Quản lý Hợp đồng / Đơn hàng");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1f2328;");

        Label subtitle = new Label("Quản lý các hơp đồng có trong hệ thống");
        subtitle.getStyleClass().add("text-muted");

        VBox titleBox = new VBox(2, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        btnLamMoi.getStyleClass().add("button-outlined");
        btnXuatExcel.getStyleClass().add("button-outlined");
        btnNhapVatTu.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-cursor: hand;");
        btnDoiMaVatTu.setStyle("-fx-background-color: #ea580c; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-cursor: hand;");
        btnChuyenHd.setStyle("-fx-background-color: #7c3aed; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-cursor: hand;");
        btnThemHeader.getStyleClass().add("accent");

        HBox headerBar = new HBox(10, titleBox, spacer, btnLamMoi, btnXuatExcel, btnNhapVatTu, btnDoiMaVatTu, btnChuyenHd, btnThemHeader);
        headerBar.setAlignment(Pos.CENTER_LEFT);

        HBox kpiRow = new HBox(12,
                createKpiCard("Tổng hợp đồng", lblTongDon, "#1f2328", "#e5e7eb"),
                createKpiCard("Đang xử lý", lblDangXuLy, "#1d4ed8", "#bfdbfe"),
                createKpiCard("Tạm ngưng", lblTamNgung, "#b45309", "#fde68a"),
                createKpiCard("Đã hoàn thành", lblHoanThanh, "#15803d", "#bbf7d0")
        );

        VBox top = new VBox(12, headerBar, kpiRow);
        BorderPane.setMargin(top, new Insets(0, 0, 12, 0));
        return top;
    }

    private VBox createKpiCard(String caption, Label valueLabel, String valueColor, String borderColor) {
        Label cap = new Label(caption);
        cap.setStyle("-fx-font-size: 12px; -fx-text-fill: #57606a;");
        valueLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + valueColor + ";");

        VBox card = new VBox(4, cap, valueLabel);
        card.setPadding(new Insets(10, 16, 10, 16));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: " + borderColor + "; -fx-border-radius: 8; -fx-border-width: 1;");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    // ==================== 2. MAIN AREA: TABLE + FORM ====================
    private HBox buildMainSplit() {
        VBox tableCard = buildTableCard();
        HBox.setHgrow(tableCard, Priority.ALWAYS);

        VBox formCard = buildFormCard();
        formCard.setPrefWidth(365);
        formCard.setMinWidth(340);

        return new HBox(12, tableCard, formCard);
    }

    private VBox buildTableCard() {
        txtTimKiem.setPromptText("Tìm số HĐ, khách hàng, tên hàng, hiệu BB, size, HACCP, truy xuất...");
        HBox.setHgrow(txtTimKiem, Priority.ALWAYS);

        cboFilterTrangThai.setItems(FXCollections.observableArrayList(
                null,
                TrangThaiDonHang.DANG_XU_LY,
                TrangThaiDonHang.TAM_NGUNG,
                TrangThaiDonHang.DA_HOAN_THANH
        ));
        cboFilterTrangThai.setPrefWidth(160);
        cboFilterTrangThai.setCellFactory(listView -> createTrangThaiFilterCell());
        cboFilterTrangThai.setButtonCell(createTrangThaiFilterCell());
        cboFilterTrangThai.setValue(null);

        cboFilterKhachHang.setItems(FXCollections.observableArrayList(ALL_CUSTOMERS));
        cboFilterKhachHang.setValue(ALL_CUSTOMERS);
        cboFilterKhachHang.setPrefWidth(175);

        btnXoaLoc.getStyleClass().add("button-outlined");

        lblDemDong.getStyleClass().add("text-muted");
        lblDemDong.setStyle("-fx-font-size: 12px;");

        HBox toolbar = new HBox(8, txtTimKiem, cboFilterTrangThai, cboFilterKhachHang, btnXoaLoc, lblDemDong);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        buildTableColumns();
        table.getStyleClass().addAll("bordered", "striped");
        table.setPlaceholder(new Label("Không có hợp đồng nào khớp điều kiện."));
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox card = new VBox(10, toolbar, table);
        card.setPadding(new Insets(12));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #d0d7de; -fx-border-radius: 8;");
        return card;
    }

    private ListCell<TrangThaiDonHang> createTrangThaiFilterCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(TrangThaiDonHang item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item == null ? "Tất cả trạng thái" : item.getLabel());
                }
            }
        };
    }

    private void buildTableColumns() {
        table.getColumns().add(createCol("ID", 65, r -> r.getIdDonHang() == null ? "" : String.valueOf(r.getIdDonHang()), "CENTER-RIGHT"));
        table.getColumns().add(createCol("Số hợp đồng", 155, r -> safe(r.getHopDong()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Tên hàng", 95, r -> safe(r.getTenHang()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Hiệu bao bì", 130, r -> safe(r.getHieuBB()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Khách hàng", 135, r -> safe(r.getKhachHang()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Qui trình", 95, r -> safe(r.getQuiTrinh()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Qui cách", 110, r -> safe(r.getQuiCach()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Size", 75, r -> safe(r.getSize()), "CENTER"));
        table.getColumns().add(createCol("Ngày HACCP", 110, r -> safe(r.getNgayHACCP()), "CENTER"));
        table.getColumns().add(createCol("Truy xuất", 120, r -> safe(r.getTruyXuat()), "CENTER-LEFT"));
        table.getColumns().add(createCol("APSX", 75, r -> safe(r.getApsx()), "CENTER-RIGHT"));
        table.getColumns().add(createCol("TLSX", 85, r -> r.getTlsx() == null ? "0" : NUM_FMT.format(r.getTlsx()), "CENTER-RIGHT"));
        table.getColumns().add(createCol("Chứng nhận", 95, r -> safe(r.getChungNhan()), "CENTER"));
        table.getColumns().add(createCol("Hạn HT", 95,
                r -> r.getThoiGianHoanThanh() == null ? "" : r.getThoiGianHoanThanh().format(DATE_FMT), "CENTER"));

        TableColumn<DonHang, String> colTrangThai = new TableColumn<>("Trạng thái");
        colTrangThai.setPrefWidth(130);
        colTrangThai.setStyle("-fx-alignment: CENTER;");
        colTrangThai.setCellValueFactory(c -> {
            TrangThaiDonHang tt = c.getValue().getTrangThai();
            return new SimpleStringProperty(tt == null ? TrangThaiDonHang.DANG_XU_LY.getValue() : tt.getValue());
        });
        colTrangThai.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String code, boolean empty) {
                super.updateItem(code, empty);
                if (empty || code == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                TrangThaiDonHang tt = TrangThaiDonHang.fromValue(code);
                badge.setText(tt.getLabel());
                badge.setStyle(buildBadgeStyle(tt));
                setText(null);
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });
        table.getColumns().add(colTrangThai);

        table.getColumns().add(createCol("Ghi chú", 170, r -> safe(r.getGhiChu()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Người cập nhật", 160, r -> safe(r.getNguoiCapNhat()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Ngày cập nhật", 100,
                r -> r.getThoiGianCapNhat() == null ? "" : r.getThoiGianCapNhat().format(DATE_FMT), "CENTER"));
    }

    private TableColumn<DonHang, String> createCol(
            String title, double width, Function<DonHang, String> getter, String alignment) {
        TableColumn<DonHang, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setStyle("-fx-alignment: " + alignment + ";");
        col.setCellValueFactory(c -> new SimpleStringProperty(getter.apply(c.getValue())));
        return col;
    }

    private VBox buildFormCard() {
        Label formTitle = new Label("Chi tiết hợp đồng");
        formTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1f2328;");
        lblFormMode.setStyle("-fx-font-size: 12px; -fx-text-fill: #0969da;");

        dpHanHoanThanh.setPromptText("dd/MM/yyyy");
        dpHanHoanThanh.setMaxWidth(Double.MAX_VALUE);
        dpHanHoanThanh.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_FMT.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DATE_FMT);
                } catch (DateTimeParseException ignored) {
                    return dpHanHoanThanh.getValue();
                }
            }
        });

        cboTrangThai.getItems().setAll(TrangThaiDonHang.values());
        cboTrangThai.setValue(TrangThaiDonHang.DANG_XU_LY);
        cboTrangThai.setMaxWidth(Double.MAX_VALUE);

        txtHopDong.setPromptText("VD: 26SKF105");
        txtTenHang.setPromptText("VD: RPD");
        txtSize.setPromptText("VD: 31/40");
        txtHieuBaoBi.setPromptText("VD: KIRKLAND");
        txtKhachHang.setPromptText("VD: SK FOOD");
        txtQuiTrinh.setPromptText("VD: IQF");
        txtQuiCach.setPromptText("VD: 2LBSX16");
        txtNgayHaccp.setPromptText("VD: 05/12/2026");
        txtTruyXuat.setPromptText("Mã truy xuất...");
        txtApsx.setPromptText("VD: 545");
        txtTlsx.setPromptText("VD: 505");
        txtTlsx.setText("0");
        txtChungNhan.setPromptText("VD: ASC / BAP");
        txtGhiChu.setPromptText("Ghi chú đơn hàng...");
        txtGhiChu.setPrefRowCount(3);
        txtGhiChu.setWrapText(true);

        VBox fields = new VBox(8,
                fieldBox("Số hợp đồng *", txtHopDong),
                twoCol(fieldBox("Tên hàng *", txtTenHang), fieldBox("Size *", txtSize)),
                fieldBox("Hiệu bao bì", txtHieuBaoBi),
                fieldBox("Khách hàng", txtKhachHang),
                twoCol(fieldBox("Qui trình", txtQuiTrinh), fieldBox("Qui cách", txtQuiCach)),
                twoCol(fieldBox("Ngày HACCP", txtNgayHaccp), fieldBox("Truy xuất", txtTruyXuat)),
                twoCol(fieldBox("APSX", txtApsx), fieldBox("TLSX (thùng)", txtTlsx)),
                twoCol(fieldBox("Chứng nhận", txtChungNhan), fieldBox("Hạn hoàn thành", dpHanHoanThanh)),
                fieldBox("Trạng thái", cboTrangThai),
                fieldBox("Ghi chú", txtGhiChu)
        );

        ScrollPane scroll = new ScrollPane(fields);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: #ffffff;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        btnLuu.getStyleClass().add("accent");
        btnLuu.setMaxWidth(Double.MAX_VALUE);

        btnTamNgung.getStyleClass().add("button-outlined");
        btnTamNgung.setMaxWidth(Double.MAX_VALUE);
        btnHoanThanh.getStyleClass().addAll("button-outlined", "success");
        btnHoanThanh.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnTamNgung, Priority.ALWAYS);
        HBox.setHgrow(btnHoanThanh, Priority.ALWAYS);

        btnTaoMoi.getStyleClass().add("button-outlined");
        btnTaoMoi.setMaxWidth(Double.MAX_VALUE);
        btnXoa.getStyleClass().addAll("button-outlined", "danger");
        btnXoa.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnTaoMoi, Priority.ALWAYS);
        HBox.setHgrow(btnXoa, Priority.ALWAYS);

        VBox actionBox = new VBox(8,
                btnLuu,
                new HBox(8, btnTamNgung, btnHoanThanh),
                new HBox(8, btnTaoMoi, btnXoa)
        );

        VBox card = new VBox(10, new VBox(2, formTitle, lblFormMode), new Separator(), scroll, new Separator(), actionBox);
        card.setPadding(new Insets(12));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #d0d7de; -fx-border-radius: 8;");
        return card;
    }

    private VBox fieldBox(String label, Control control) {
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #424a53;");
        control.setMaxWidth(Double.MAX_VALUE);
        return new VBox(3, lbl, control);
    }

    private HBox twoCol(VBox left, VBox right) {
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        left.setMaxWidth(Double.MAX_VALUE);
        right.setMaxWidth(Double.MAX_VALUE);
        return new HBox(8, left, right);
    }

    // ==================== 3. STATUS BAR ====================
    private HBox buildStatusBar() {
        lblStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #57606a;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblDb = new Label("DB: bao_bi_tan_long");
        lblDb.setStyle("-fx-font-size: 12px; -fx-text-fill: #15803d; -fx-font-weight: bold;");

        HBox bar = new HBox(10, lblStatus, spacer, lblDb);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 2, 0, 2));
        return bar;
    }

    // ==================== 4. HÀM HỖ TRỢ CHO CONTROLLER ====================
    public void setFormEditMode(Long idDonHang, TrangThaiDonHang trangThai) {
        boolean editing = idDonHang != null;
        if (editing) {
            lblFormMode.setText("Đang sửa ID: #" + idDonHang);
            btnLuu.setText("Lưu thay đổi");
            btnTamNgung.setText(trangThai == TrangThaiDonHang.TAM_NGUNG ? "Mở lại đơn" : "Tạm ngưng");
            btnTamNgung.setDisable(false);
            btnHoanThanh.setDisable(trangThai == TrangThaiDonHang.DA_HOAN_THANH);
            btnXoa.setDisable(false);
        } else {
            lblFormMode.setText("Đang thêm mới");
            btnLuu.setText("Thêm hợp đồng");
            btnTamNgung.setText("Tạm ngưng");
            btnTamNgung.setDisable(true);
            btnHoanThanh.setDisable(true);
            btnXoa.setDisable(true);
        }
    }

    public void setStatus(String message, boolean isError) {
        lblStatus.setText(message);
        lblStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (isError ? "#cf222e;" : "#57606a;"));
    }

    public void setBusy(boolean busy) {
        btnLamMoi.setDisable(busy);
        btnLuu.setDisable(busy);
        btnThemHeader.setDisable(busy);
        btnTaoMoi.setDisable(busy);
        if (busy) {
            btnTamNgung.setDisable(true);
            btnHoanThanh.setDisable(true);
            btnXoa.setDisable(true);
        }
    }

    private String buildBadgeStyle(TrangThaiDonHang tt) {
        if (tt == TrangThaiDonHang.DA_HOAN_THANH) {
            return "-fx-background-color: #dcfce7; -fx-text-fill: #15803d; "
                    + "-fx-background-radius: 12; -fx-padding: 2 10 2 10; -fx-font-size: 11px; -fx-font-weight: bold;";
        }
        if (tt == TrangThaiDonHang.TAM_NGUNG) {
            return "-fx-background-color: #fef3c7; -fx-text-fill: #b45309; "
                    + "-fx-background-radius: 12; -fx-padding: 2 10 2 10; -fx-font-size: 11px; -fx-font-weight: bold;";
        }
        return "-fx-background-color: #dbeafe; -fx-text-fill: #1d4ed8; "
                + "-fx-background-radius: 12; -fx-padding: 2 10 2 10; -fx-font-size: 11px; -fx-font-weight: bold;";
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    // ==================== 5. GETTERS ====================
    public ObservableList<DonHang> getMasterData() { return masterData; }
    public TableView<DonHang> getTable() { return table; }

    public Label getLblTongDon() { return lblTongDon; }
    public Label getLblDangXuLy() { return lblDangXuLy; }
    public Label getLblTamNgung() { return lblTamNgung; }
    public Label getLblHoanThanh() { return lblHoanThanh; }
    public Label getLblDemDong() { return lblDemDong; }

    public TextField getTxtTimKiem() { return txtTimKiem; }
    public ComboBox<TrangThaiDonHang> getCboFilterTrangThai() { return cboFilterTrangThai; }
    public ComboBox<String> getCboFilterKhachHang() { return cboFilterKhachHang; }
    public Button getBtnXoaLoc() { return btnXoaLoc; }

    public Button getBtnLamMoi() { return btnLamMoi; }
    public Button getBtnXuatExcel() { return btnXuatExcel; }
    public Button getBtnNhapVatTu() { return btnNhapVatTu; }
    public Button getBtnDoiMaVatTu() { return btnDoiMaVatTu; }
    public Button getBtnChuyenHd() { return btnChuyenHd; }
    public Button getBtnThemHeader() { return btnThemHeader; }

    public TextField getTxtHopDong() { return txtHopDong; }
    public TextField getTxtTenHang() { return txtTenHang; }
    public TextField getTxtSize() { return txtSize; }
    public TextField getTxtHieuBaoBi() { return txtHieuBaoBi; }
    public TextField getTxtKhachHang() { return txtKhachHang; }
    public TextField getTxtQuiTrinh() { return txtQuiTrinh; }
    public TextField getTxtQuiCach() { return txtQuiCach; }
    public TextField getTxtNgayHaccp() { return txtNgayHaccp; }
    public TextField getTxtTruyXuat() { return txtTruyXuat; }
    public TextField getTxtApsx() { return txtApsx; }
    public TextField getTxtTlsx() { return txtTlsx; }
    public TextField getTxtChungNhan() { return txtChungNhan; }
    public DatePicker getDpHanHoanThanh() { return dpHanHoanThanh; }
    public ComboBox<TrangThaiDonHang> getCboTrangThai() { return cboTrangThai; }
    public TextArea getTxtGhiChu() { return txtGhiChu; }

    public Button getBtnLuu() { return btnLuu; }
    public Button getBtnTaoMoi() { return btnTaoMoi; }
    public Button getBtnTamNgung() { return btnTamNgung; }
    public Button getBtnHoanThanh() { return btnHoanThanh; }
    public Button getBtnXoa() { return btnXoa; }
}