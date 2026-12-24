package com.stapimex.baobi.view;

import com.stapimex.baobi.model.NguoiDung;
import com.stapimex.baobi.model.VaiTro;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

public class NguoiDungView extends BorderPane {

    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    public static final String FILTER_ALL_STATUS = "Tất cả trạng thái";
    public static final String FILTER_ACTIVE = "Cho phép đăng nhập";
    public static final String FILTER_LOCKED = "Tắt đăng nhập";
    public static final String FILTER_DELETED = "Đã xóa mềm";

    private final ObservableList<NguoiDung> tableItems = FXCollections.observableArrayList();

    // --- KPI Labels ---
    private final Label lblTongNguoiDung = new Label("0");
    private final Label lblDangHoatDong = new Label("0");
    private final Label lblTatDangNhap = new Label("0");
    private final Label lblDaXoaMem = new Label("0");

    // --- Header buttons ---
    private final Button btnLamMoi = new Button("Làm mới");
    private final Button btnThemHeader = new Button("+ Thêm người dùng");

    // --- Table toolbar ---
    private final TextField txtTimKiem = new TextField();
    private final ComboBox<VaiTro> cboFilterVaiTro = new ComboBox<>();
    private final ComboBox<String> cboFilterTrangThai = new ComboBox<>();
    private final CheckBox chkHienThiDaXoa = new CheckBox("Hiện đã xóa mềm");
    private final Button btnXoaLoc = new Button("Xóa lọc");
    private final Label lblDemDong = new Label("Hiển thị 0 người dùng");

    // --- Table ---
    private final TableView<NguoiDung> table = new TableView<>();

    // --- Right Form ---
    private final Label lblFormMode = new Label("Đang thêm người dùng mới");
    private final TextField txtMaNhanVien = new TextField();
    private final TextField txtHoTen = new TextField();
    private final TextField txtTenDangNhap = new TextField();
    private final PasswordField pfMatKhau = new PasswordField();
    private final TextField txtMatKhauVisible = new TextField();
    private final PasswordField pfXacNhanMatKhau = new PasswordField();
    private final TextField txtXacNhanVisible = new TextField();
    private final CheckBox chkHienMatKhau = new CheckBox("Hiện mật khẩu");
    private final Label lblMatKhauHint = new Label("Bắt buộc (tối thiểu 4 ký tự)");
    private final TextField txtBoPhan = new TextField();
    private final ComboBox<VaiTro> cboVaiTro = new ComboBox<>();
    private final CheckBox chkChoPhepDangNhap = new CheckBox("Cho phép đăng nhập hệ thống");

    private final Button btnLuu = new Button("Thêm người dùng");
    private final Button btnLamTrong = new Button("Làm trống");
    private final Button btnToggleDangNhap = new Button("Tắt đăng nhập");
    private final Button btnXoaMem = new Button("Xóa mềm người dùng");

    private final Label lblStatus = new Label("Sẵn sàng");

    public NguoiDungView() {
        setStyle("-fx-background-color: #f6f8fa;");
        setPadding(new Insets(16));

        setTop(buildTopSection());
        setCenter(buildMainSplit());
        setBottom(buildStatusBar());

        table.setItems(tableItems);
        bindPasswordVisibility();
        setFormCreateMode();
    }

    // ==================== 1. HEADER & KPI CARDS ====================

    private VBox buildTopSection() {
        Label title = new Label("Quản lý Người dùng");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1f2328;");

        Label subtitle = new Label("Thêm tài khoản mới, phân quyền vai trò, tắt/bật khả năng đăng nhập và xóa mềm tài khoản (Chỉ Admin)");
        subtitle.getStyleClass().add("text-muted");

        VBox titleBox = new VBox(2, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        btnLamMoi.getStyleClass().add("button-outlined");
        btnThemHeader.getStyleClass().add("accent");

        HBox headerBar = new HBox(10, titleBox, spacer, btnLamMoi, btnThemHeader);
        headerBar.setAlignment(Pos.CENTER_LEFT);

        HBox kpiRow = new HBox(12,
                createKpiCard("Tổng người dùng", lblTongNguoiDung, "#1f2328", "#e5e7eb"),
                createKpiCard("Cho phép đăng nhập", lblDangHoatDong, "#15803d", "#bbf7d0"),
                createKpiCard("Đang tắt đăng nhập", lblTatDangNhap, "#b45309", "#fde68a"),
                createKpiCard("Đã xóa mềm", lblDaXoaMem, "#b91c1c", "#fecaca")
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

    // ==================== 2. MAIN SPLIT ====================

    private HBox buildMainSplit() {
        VBox tableCard = buildTableCard();
        HBox.setHgrow(tableCard, Priority.ALWAYS);

        VBox formCard = buildFormCard();
        formCard.setPrefWidth(390);
        formCard.setMinWidth(355);

        return new HBox(12, tableCard, formCard);
    }

    private VBox buildTableCard() {
        txtTimKiem.setPromptText("Tìm mã NV, họ tên, tên đăng nhập, bộ phận...");
        HBox.setHgrow(txtTimKiem, Priority.ALWAYS);

        cboFilterVaiTro.setPrefWidth(165);
        cboFilterVaiTro.setCellFactory(lv -> createVaiTroFilterCell());
        cboFilterVaiTro.setButtonCell(createVaiTroFilterCell());

        cboFilterTrangThai.setItems(FXCollections.observableArrayList(
                FILTER_ALL_STATUS, FILTER_ACTIVE, FILTER_LOCKED, FILTER_DELETED
        ));
        cboFilterTrangThai.setValue(FILTER_ALL_STATUS);
        cboFilterTrangThai.setPrefWidth(165);

        chkHienThiDaXoa.setStyle("-fx-font-size: 12px;");
        btnXoaLoc.getStyleClass().add("button-outlined");

        lblDemDong.getStyleClass().add("text-muted");
        lblDemDong.setStyle("-fx-font-size: 12px;");

        HBox row1 = new HBox(8, txtTimKiem, cboFilterVaiTro, cboFilterTrangThai);
        row1.setAlignment(Pos.CENTER_LEFT);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row2 = new HBox(10, chkHienThiDaXoa, btnXoaLoc, sp, lblDemDong);
        row2.setAlignment(Pos.CENTER_LEFT);

        buildTableColumns();
        table.getStyleClass().addAll("bordered", "striped");
        table.setPlaceholder(new Label("Không có người dùng nào khớp điều kiện."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox card = new VBox(10, row1, row2, table);
        card.setPadding(new Insets(12));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #d0d7de; -fx-border-radius: 8;");
        return card;
    }

    private ListCell<VaiTro> createVaiTroFilterCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(VaiTro item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item == null ? "Tất cả vai trò" : item.getTenVaiTro());
                }
            }
        };
    }

    private void buildTableColumns() {
        table.getColumns().add(createCol("Mã NV", 95, u -> safe(u.getMaNhanVien()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Họ và tên", 175, u -> safe(u.getHoTen()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Tên đăng nhập", 130, u -> safe(u.getTenDangNhap()), "CENTER-LEFT"));
        table.getColumns().add(createCol("Bộ phận", 135, u -> safe(u.getBoPhan()), "CENTER-LEFT"));

        TableColumn<NguoiDung, String> colVaiTro = new TableColumn<>("Vai trò");
        colVaiTro.setPrefWidth(145);
        colVaiTro.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getTenVaiTro())));
        colVaiTro.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String roleName, boolean empty) {
                super.updateItem(roleName, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                NguoiDung u = getTableRow().getItem();
                badge.setText(roleName == null || roleName.isBlank() ? safe(u.getMaVaiTro()) : roleName);
                badge.setStyle(buildRoleBadgeStyle(u.getMaVaiTro()));
                setText(null);
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });
        table.getColumns().add(colVaiTro);

        TableColumn<NguoiDung, String> colTrangThai = new TableColumn<>("Quyền đăng nhập");
        colTrangThai.setPrefWidth(155);
        colTrangThai.setCellValueFactory(c -> {
            NguoiDung u = c.getValue();
            if (u.isDaXoa()) return new SimpleStringProperty("DA_XOA");
            return new SimpleStringProperty(u.isHoatDong() ? "HOAT_DONG" : "TAM_KHOA");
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
                switch (code) {
                    case "DA_XOA" -> {
                        badge.setText("Đã xóa mềm");
                        badge.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #991b1b; "
                                + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 9; -fx-background-radius: 12;");
                    }
                    case "TAM_KHOA" -> {
                        badge.setText("Tắt đăng nhập");
                        badge.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #92400e; "
                                + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 9; -fx-background-radius: 12;");
                    }
                    default -> {
                        badge.setText("Cho phép đăng nhập");
                        badge.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #166534; "
                                + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 9; -fx-background-radius: 12;");
                    }
                }
                setText(null);
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });
        table.getColumns().add(colTrangThai);

        table.getColumns().add(createCol("Đăng nhập cuối", 130,
                u -> u.getLanDangNhapCuoi() == null ? "Chưa đăng nhập" : u.getLanDangNhapCuoi().format(DATE_TIME_FMT),
                "CENTER"));
    }

    private TableColumn<NguoiDung, String> createCol(
            String title, double width, Function<NguoiDung, String> extractor, String alignment
    ) {
        TableColumn<NguoiDung, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setStyle("-fx-alignment: " + alignment + ";");
        col.setCellValueFactory(c -> new SimpleStringProperty(extractor.apply(c.getValue())));
        return col;
    }

    private String buildRoleBadgeStyle(String maVaiTro) {
        if ("ADMIN".equalsIgnoreCase(maVaiTro)) {
            return "-fx-background-color: #ede9fe; -fx-text-fill: #5b21b6; "
                    + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 9; -fx-background-radius: 12;";
        }
        if ("BAO_BI".equalsIgnoreCase(maVaiTro)) {
            return "-fx-background-color: #dbeafe; -fx-text-fill: #1e40af; "
                    + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 9; -fx-background-radius: 12;";
        }
        if ("THU_KHO".equalsIgnoreCase(maVaiTro)) {
            return "-fx-background-color: #e0f2fe; -fx-text-fill: #075985; "
                    + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 9; -fx-background-radius: 12;";
        }
        return "-fx-background-color: #f1f5f9; -fx-text-fill: #334155; "
                + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 9; -fx-background-radius: 12;";
    }

    // ==================== 3. RIGHT FORM CARD ====================

    private VBox buildFormCard() {
        lblFormMode.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        txtMaNhanVien.setPromptText("VD: NV004");
        txtHoTen.setPromptText("VD: Nguyễn Văn A");
        txtTenDangNhap.setPromptText("VD: nguyenvana");
        txtBoPhan.setPromptText("VD: Tổ Bao bì");

        pfMatKhau.setPromptText("Nhập mật khẩu...");
        txtMatKhauVisible.setPromptText("Nhập mật khẩu...");
        txtMatKhauVisible.setVisible(false);
        txtMatKhauVisible.setManaged(false);

        pfXacNhanMatKhau.setPromptText("Nhập lại mật khẩu...");
        txtXacNhanVisible.setPromptText("Nhập lại mật khẩu...");
        txtXacNhanVisible.setVisible(false);
        txtXacNhanVisible.setManaged(false);

        lblMatKhauHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        chkHienMatKhau.setStyle("-fx-font-size: 12px;");

        cboVaiTro.setMaxWidth(Double.MAX_VALUE);
        chkChoPhepDangNhap.setSelected(true);
        chkChoPhepDangNhap.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints(115);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);

        int r = 0;
        grid.add(fieldLabel("Mã nhân viên *"), 0, r);
        grid.add(txtMaNhanVien, 1, r++);

        grid.add(fieldLabel("Họ và tên *"), 0, r);
        grid.add(txtHoTen, 1, r++);

        grid.add(fieldLabel("Tên đăng nhập *"), 0, r);
        grid.add(txtTenDangNhap, 1, r++);

        grid.add(fieldLabel("Bộ phận"), 0, r);
        grid.add(txtBoPhan, 1, r++);

        grid.add(fieldLabel("Vai trò *"), 0, r);
        grid.add(cboVaiTro, 1, r++);

        grid.add(fieldLabel("Mật khẩu"), 0, r);
        grid.add(new StackPane(pfMatKhau, txtMatKhauVisible), 1, r++);

        grid.add(fieldLabel("Xác nhận MK"), 0, r);
        grid.add(new StackPane(pfXacNhanMatKhau, txtXacNhanVisible), 1, r++);

        HBox pwdMeta = new HBox(8, chkHienMatKhau);
        grid.add(new Label(""), 0, r);
        grid.add(new VBox(4, lblMatKhauHint, pwdMeta), 1, r++);

        grid.add(new Label(""), 0, r);
        grid.add(chkChoPhepDangNhap, 1, r++);

        btnLuu.getStyleClass().add("accent");
        btnLuu.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnLuu, Priority.ALWAYS);

        btnLamTrong.getStyleClass().add("button-outlined");
        HBox primaryActions = new HBox(8, btnLuu, btnLamTrong);

        Separator sep = new Separator();
        Label lblQuickTitle = new Label("THAO TÁC NHANH TRÊN TÀI KHOẢN ĐANG CHỌN");
        lblQuickTitle.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #64748b;");

        btnToggleDangNhap.setMaxWidth(Double.MAX_VALUE);
        btnXoaMem.setMaxWidth(Double.MAX_VALUE);

        VBox formBody = new VBox(12,
                lblFormMode,
                new Separator(),
                grid,
                primaryActions,
                sep,
                lblQuickTitle,
                btnToggleDangNhap,
                btnXoaMem
        );
        formBody.setPadding(new Insets(14));

        ScrollPane scroll = new ScrollPane(formBody);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: #ffffff;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox card = new VBox(scroll);
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #d0d7de; -fx-border-radius: 8;");
        return card;
    }

    private Label fieldLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        return lbl;
    }

    private void bindPasswordVisibility() {
        txtMatKhauVisible.textProperty().bindBidirectional(pfMatKhau.textProperty());
        txtXacNhanVisible.textProperty().bindBidirectional(pfXacNhanMatKhau.textProperty());

        chkHienMatKhau.selectedProperty().addListener((obs, oldV, show) -> {
            txtMatKhauVisible.setVisible(show);
            txtMatKhauVisible.setManaged(show);
            pfMatKhau.setVisible(!show);
            pfMatKhau.setManaged(!show);

            txtXacNhanVisible.setVisible(show);
            txtXacNhanVisible.setManaged(show);
            pfXacNhanMatKhau.setVisible(!show);
            pfXacNhanMatKhau.setManaged(!show);
        });
    }

    // ==================== 4. STATUS BAR ====================

    private HBox buildStatusBar() {
        lblStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        HBox bar = new HBox(lblStatus);
        bar.setPadding(new Insets(8, 4, 0, 4));
        return bar;
    }

    // ==================== 5. MODE & DATA HELPERS ====================

    public void setRoles(List<VaiTro> roles) {
        ObservableList<VaiTro> filterList = FXCollections.observableArrayList();
        filterList.add(null);
        filterList.addAll(roles);
        cboFilterVaiTro.setItems(filterList);
        cboFilterVaiTro.setValue(null);

        cboVaiTro.setItems(FXCollections.observableArrayList(roles));
        if (!roles.isEmpty() && cboVaiTro.getValue() == null) {
            roles.stream()
                    .filter(v -> "BAO_BI".equalsIgnoreCase(v.getMaVaiTro()))
                    .findFirst()
                    .ifPresentOrElse(cboVaiTro::setValue, () -> cboVaiTro.setValue(roles.get(0)));
        }
    }

    public void setFormCreateMode() {
        lblFormMode.setText("Đang thêm người dùng mới");
        lblFormMode.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0284c7;");

        txtMaNhanVien.clear();
        txtHoTen.clear();
        txtTenDangNhap.clear();
        txtTenDangNhap.setEditable(true);
        txtTenDangNhap.setStyle("");
        txtBoPhan.setText("Bao bì Tân Long");
        pfMatKhau.clear();
        pfXacNhanMatKhau.clear();
        lblMatKhauHint.setText("Bắt buộc khi tạo mới (tối thiểu 4 ký tự)");
        chkChoPhepDangNhap.setSelected(true);
        chkChoPhepDangNhap.setDisable(false);

        if (!cboVaiTro.getItems().isEmpty()) {
            cboVaiTro.getItems().stream()
                    .filter(v -> "BAO_BI".equalsIgnoreCase(v.getMaVaiTro()))
                    .findFirst()
                    .ifPresentOrElse(cboVaiTro::setValue, () -> cboVaiTro.setValue(cboVaiTro.getItems().get(0)));
        }

        btnLuu.setText("Thêm người dùng");
        btnLuu.setDisable(false);

        btnToggleDangNhap.setText("Tắt đăng nhập");
        btnToggleDangNhap.setDisable(true);
        btnToggleDangNhap.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b;");

        btnXoaMem.setText("Xóa mềm người dùng");
        btnXoaMem.setDisable(true);
        btnXoaMem.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b;");
    }

    public void setFormEditMode(NguoiDung user) {
        if (user == null) {
            setFormCreateMode();
            return;
        }

        boolean deleted = user.isDaXoa();
        lblFormMode.setText(deleted
                ? "Tài khoản đã xóa mềm: " + safe(user.getTenDangNhap())
                : "Đang chỉnh sửa: " + safe(user.getTenDangNhap()));
        lblFormMode.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: "
                + (deleted ? "#b91c1c;" : "#0f172a;"));

        txtMaNhanVien.setText(safe(user.getMaNhanVien()));
        txtHoTen.setText(safe(user.getHoTen()));
        txtTenDangNhap.setText(safe(user.getTenDangNhap()));
        txtTenDangNhap.setEditable(false);
        txtTenDangNhap.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #475569;");
        txtBoPhan.setText(safe(user.getBoPhan()));
        pfMatKhau.clear();
        pfXacNhanMatKhau.clear();
        lblMatKhauHint.setText("Để trống nếu giữ nguyên mật khẩu hiện tại");

        cboVaiTro.getItems().stream()
                .filter(v -> v.getIdVaiTro() != null && v.getIdVaiTro().equals(user.getIdVaiTro()))
                .findFirst()
                .ifPresent(cboVaiTro::setValue);

        chkChoPhepDangNhap.setSelected(user.isHoatDong());
        chkChoPhepDangNhap.setDisable(deleted);

        btnLuu.setText("Lưu thay đổi");
        btnLuu.setDisable(deleted);

        if (deleted) {
            btnToggleDangNhap.setText("Tài khoản đã xóa mềm");
            btnToggleDangNhap.setDisable(true);
            btnToggleDangNhap.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b;");

            btnXoaMem.setText("Khôi phục tài khoản");
            btnXoaMem.setDisable(false);
            btnXoaMem.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; "
                    + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 8 12;");
        } else {
            btnToggleDangNhap.setDisable(false);
            if (user.isHoatDong()) {
                btnToggleDangNhap.setText("Tắt khả năng đăng nhập");
                btnToggleDangNhap.setStyle("-fx-background-color: #d97706; -fx-text-fill: #ffffff; "
                        + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 8 12;");
            } else {
                btnToggleDangNhap.setText("Bật lại khả năng đăng nhập");
                btnToggleDangNhap.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; "
                        + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 8 12;");
            }

            btnXoaMem.setText("Xóa người dùng (Xóa mềm)");
            btnXoaMem.setDisable(false);
            btnXoaMem.setStyle("-fx-background-color: #dc2626; -fx-text-fill: #ffffff; "
                    + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 8 12;");
        }
    }

    public void updateKpi(long tong, long hoatDong, long tamKhoa, long daXoa) {
        lblTongNguoiDung.setText(String.valueOf(tong));
        lblDangHoatDong.setText(String.valueOf(hoatDong));
        lblTatDangNhap.setText(String.valueOf(tamKhoa));
        lblDaXoaMem.setText(String.valueOf(daXoa));
    }

    public void setTableData(List<NguoiDung> rows) {
        tableItems.setAll(rows);
        lblDemDong.setText("Hiển thị " + rows.size() + " người dùng");
    }

    public void setStatus(String text) {
        lblStatus.setText(text == null ? "" : text);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    // ==================== GETTERS ====================

    public TableView<NguoiDung> getTable() { return table; }
    public Button getBtnLamMoi() { return btnLamMoi; }
    public Button getBtnThemHeader() { return btnThemHeader; }
    public TextField getTxtTimKiem() { return txtTimKiem; }
    public ComboBox<VaiTro> getCboFilterVaiTro() { return cboFilterVaiTro; }
    public ComboBox<String> getCboFilterTrangThai() { return cboFilterTrangThai; }
    public CheckBox getChkHienThiDaXoa() { return chkHienThiDaXoa; }
    public Button getBtnXoaLoc() { return btnXoaLoc; }

    public TextField getTxtMaNhanVien() { return txtMaNhanVien; }
    public TextField getTxtHoTen() { return txtHoTen; }
    public TextField getTxtTenDangNhap() { return txtTenDangNhap; }
    public PasswordField getPfMatKhau() { return pfMatKhau; }
    public PasswordField getPfXacNhanMatKhau() { return pfXacNhanMatKhau; }
    public TextField getTxtBoPhan() { return txtBoPhan; }
    public ComboBox<VaiTro> getCboVaiTro() { return cboVaiTro; }
    public CheckBox getChkChoPhepDangNhap() { return chkChoPhepDangNhap; }

    public Button getBtnLuu() { return btnLuu; }
    public Button getBtnLamTrong() { return btnLamTrong; }
    public Button getBtnToggleDangNhap() { return btnToggleDangNhap; }
    public Button getBtnXoaMem() { return btnXoaMem; }
}
