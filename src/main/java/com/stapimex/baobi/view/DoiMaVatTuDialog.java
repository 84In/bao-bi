package com.stapimex.baobi.view;

import com.stapimex.baobi.dao.NhapVatTuHopDongDao;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.AllocationLine;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.ContractOption;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.MaterialMetricsSummary;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.SwapResult;
import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import com.stapimex.baobi.model.VatTu;
import com.stapimex.baobi.view.ui.Notification;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hộp thoại "Đổi / Điều chỉnh mã vật tư cho hợp đồng" theo đúng luồng 3 bước:
 * 1. Chọn Hợp đồng (có gợi ý tìm nhanh)
 * 2. Chọn Vật tư hiện có của hợp đồng cần đổi (hiện tóm tắt số liệu Nhập/Xuất/Tiến độ)
 * 3. Chọn / nhập Mã vật tư mới (có gợi ý mã sẵn có, tự tạo mới vào danh mục nếu chưa có)
 *    + tùy chọn chuyển luôn toàn bộ số liệu Nhập / Xuất / Tiến độ sang mã VT mới.
 */
public class DoiMaVatTuDialog extends Dialog<Boolean> {

    private static final DecimalFormat QTY_FMT = new DecimalFormat("#,##0.##");

    private final NhapVatTuHopDongDao dao = new NhapVatTuHopDongDao();
    private final TheoDoiBaoBiFullDao fullDao = new TheoDoiBaoBiFullDao();
    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "baobi-doi-ma-vt-bg");
        t.setDaemon(true);
        return t;
    });

    private final Long initialIdDonHang;
    private final Long initialIdVatTu;
    private final String actor;

    private List<ContractOption> allContracts = List.of();
    private List<VatTu> allVatTu = List.of();
    private final Map<String, VatTu> vatTuByCodeUpper = new HashMap<>();
    private Map<String, BigDecimal> quyDoiPeMap = Map.of();

    private ContractOption selectedContract;
    private boolean swappedAny = false;
    private boolean suppressContractPopup = false;
    private boolean suppressVtPopup = false;

    // Bước 1: Chọn HĐ
    private final TextField txtContract = new TextField();
    private final Button btnClearContract = new Button("✕");
    private final Button btnDropContract = new Button("▾");
    private final Label lblContractInfo = new Label("Chưa chọn hợp đồng.");
    private final Popup contractPopup = new Popup();
    private final ListView<ContractOption> lvContract = new ListView<>();

    // Bước 2: Chọn vật tư hiện tại cần đổi
    private final ComboBox<AllocationLine> cbOldVatTu = new ComboBox<>();
    private final Label lblOldMetrics = new Label("Chọn vật tư trong hợp đồng để xem số liệu Nhập / Xuất / Tiến độ.");

    // Bước 3: Chọn / nhập vật tư mới cần đổi
    private final TextField txtNewMaVt = new TextField();
    private final Button btnDropNewVt = new Button("▾");
    private final TextField txtNewTenVt = new TextField();
    private final ComboBox<String> cbNewDvt = new ComboBox<>();
    private final Label lblNewCodeStatus = new Label("");
    private final Popup newVtPopup = new Popup();
    private final ListView<VatTu> lvNewVt = new ListView<>();
    private TextField newVtAnchor = txtNewMaVt;

    // Tùy chọn chuyển số liệu & nút xác nhận
    private final CheckBox chkTransferAll = new CheckBox(
            "Chuyển luôn toàn bộ số liệu Nhập / Xuất / Tiến độ của dòng này sang mã VT mới"
    );
    private final Label lblStatus = new Label("Đang tải thông tin...");
    private final Button btnConfirm = new Button("✓ Xác nhận đổi");
    private final Button btnCancel = new Button("Hủy");

    public DoiMaVatTuDialog(Long initialIdDonHang, Long initialIdVatTu, String actor) {
        this.initialIdDonHang = initialIdDonHang;
        this.initialIdVatTu = initialIdVatTu;
        this.actor = (actor == null || actor.isBlank()) ? System.getProperty("user.name", "system") : actor;

        setTitle("Đổi / Điều chỉnh mã vật tư cho hợp đồng");
        setResizable(true);

        ButtonType hiddenClose = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().add(hiddenClose);
        Button hiddenBtn = (Button) getDialogPane().lookupButton(hiddenClose);
        if (hiddenBtn != null) {
            hiddenBtn.setVisible(false);
            hiddenBtn.setManaged(false);
            hiddenBtn.setDefaultButton(false);
        }

        VBox root = new VBox(12,
                buildStep1ContractCard(),
                buildStep2OldMaterialCard(),
                buildStep3NewMaterialCard(),
                buildFooter()
        );
        root.setPadding(new Insets(16));
        root.setStyle("-fx-background-color: #f3f5f8; -fx-font-size: 13px;");

        Rectangle2D sb = Screen.getPrimary().getVisualBounds();
        double targetW = Math.min(920, sb.getWidth() * 0.85);
        double targetH = Math.min(680, sb.getHeight() * 0.88);
        root.setPrefSize(targetW, targetH);

        getDialogPane().setContent(root);
        getDialogPane().setPrefSize(targetW, targetH);
        getDialogPane().setPadding(Insets.EMPTY);

        setOnShown(ev -> {
            Window win = getDialogPane().getScene() != null ? getDialogPane().getScene().getWindow() : null;
            if (win instanceof Stage stage) {
                Rectangle2D vb = Screen.getScreensForRectangle(stage.getX(), stage.getY(), 1, 1)
                        .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
                double w = Math.min(940, vb.getWidth() * 0.86);
                double h = Math.min(690, vb.getHeight() * 0.88);
                stage.setMinWidth(760);
                stage.setMinHeight(560);
                stage.setWidth(w);
                stage.setHeight(h);
                stage.setX(vb.getMinX() + (vb.getWidth() - w) / 2.0);
                stage.setY(vb.getMinY() + (vb.getHeight() - h) / 2.0);
            }
        });

        setupPopups();
        bindEvents();

        setResultConverter(bt -> swappedAny);
        setOnHidden(e -> {
            contractPopup.hide();
            newVtPopup.hide();
            executor.shutdownNow();
        });

        loadInitialData();
    }

    // ==================== BƯỚC 1: CHỌN HỢP ĐỒNG ====================

    private VBox buildStep1ContractCard() {
        Label lbl = new Label("BƯỚC 1 — CHỌN HỢP ĐỒNG");
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0284c7;");

        txtContract.setPromptText("Gõ số hợp đồng, nhãn hiệu BB, tên hàng, khách hàng hoặc size để tìm nhanh...");
        txtContract.setStyle("-fx-font-size: 13px; -fx-pref-height: 36;");
        HBox.setHgrow(txtContract, Priority.ALWAYS);

        btnClearContract.setMinWidth(36);
        btnClearContract.setStyle("-fx-font-size: 13px; -fx-pref-height: 36; -fx-text-fill: #64748b; -fx-cursor: hand;");
        btnClearContract.setTooltip(new Tooltip("Xóa để chọn hợp đồng khác"));

        btnDropContract.setMinWidth(38);
        btnDropContract.setStyle("-fx-font-size: 13px; -fx-pref-height: 36; -fx-font-weight: bold; -fx-cursor: hand;");
        btnDropContract.setTooltip(new Tooltip("Mở danh sách hợp đồng"));

        HBox row = new HBox(6, txtContract, btnClearContract, btnDropContract);
        row.setAlignment(Pos.CENTER_LEFT);

        lblContractInfo.setWrapText(true);
        lblContractInfo.setMaxWidth(Double.MAX_VALUE);
        lblContractInfo.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #1e293b; "
                + "-fx-background-color: #f0f9ff; -fx-padding: 7 12; -fx-background-radius: 6; "
                + "-fx-border-color: #bae6fd; -fx-border-radius: 6;");

        VBox card = new VBox(8, lbl, row, lblContractInfo);
        card.setPadding(new Insets(12, 14, 12, 14));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return card;
    }

    // ==================== BƯỚC 2: CHỌN VẬT TƯ HIỆN TẠI CẦN ĐỔI ====================

    private VBox buildStep2OldMaterialCard() {
        Label lbl = new Label("BƯỚC 2 — CHỌN VẬT TƯ HIỆN CÓ TRONG HỢP ĐỒNG CẦN ĐỔI");
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #b45309;");

        cbOldVatTu.setMaxWidth(Double.MAX_VALUE);
        cbOldVatTu.setStyle("-fx-font-size: 13px; -fx-pref-height: 36;");
        cbOldVatTu.setPromptText("Chọn vật tư cần đổi trong hợp đồng...");
        cbOldVatTu.setCellFactory(lv -> createOldVatTuCell());
        cbOldVatTu.setButtonCell(createOldVatTuCell());

        lblOldMetrics.setWrapText(true);
        lblOldMetrics.setMaxWidth(Double.MAX_VALUE);
        lblOldMetrics.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #78350f; "
                + "-fx-background-color: #fffbeb; -fx-padding: 7 12; -fx-background-radius: 6; "
                + "-fx-border-color: #fde68a; -fx-border-radius: 6;");

        VBox card = new VBox(8, lbl, cbOldVatTu, lblOldMetrics);
        card.setPadding(new Insets(12, 14, 12, 14));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #fcd34d; -fx-border-radius: 8;");
        return card;
    }

    private ListCell<AllocationLine> createOldVatTuCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(AllocationLine item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String ma = safe(item.getMaVatTu());
                    String ten = safe(item.getTenVatTu());
                    String dvt = safe(item.getDvt());
                    setText(ma + (dvt.isEmpty() ? "" : " [" + dvt + "]") + " — " + ten);
                }
            }
        };
    }

    // ==================== BƯỚC 3: CHỌN / NHẬP VẬT TƯ MỚI ====================

    private VBox buildStep3NewMaterialCard() {
        Label lbl = new Label("BƯỚC 3 — CHỌN / NHẬP VẬT TƯ MỚI CẦN ĐỔI SANG");
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        lblNewCodeStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        HBox titleRow = new HBox(8, lbl, sp, lblNewCodeStatus);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        String fieldStyle = "-fx-font-size: 13px; -fx-pref-height: 36;";

        txtNewMaVt.setPromptText("Gõ hoặc chọn Mã VT mới (VD: VBBTH...)");
        txtNewMaVt.setStyle(fieldStyle);
        HBox.setHgrow(txtNewMaVt, Priority.ALWAYS);

        btnDropNewVt.setMinWidth(38);
        btnDropNewVt.setStyle("-fx-font-size: 13px; -fx-pref-height: 36; -fx-font-weight: bold; -fx-cursor: hand;");
        btnDropNewVt.setTooltip(new Tooltip("Mở danh sách mã vật tư có sẵn"));

        HBox maBox = new HBox(6, txtNewMaVt, btnDropNewVt);
        maBox.setAlignment(Pos.CENTER_LEFT);

        txtNewTenVt.setPromptText("Tên vật tư mới (tự điền nếu mã có sẵn, hoặc gõ tên để tìm / tạo mới)");
        txtNewTenVt.setStyle(fieldStyle);

        cbNewDvt.setEditable(true);
        cbNewDvt.getItems().addAll("cái", "tờ", "kg", "cuộn", "thùng", "bộ", "túi", "hộp", "tấm");
        cbNewDvt.setValue("cái");
        cbNewDvt.setPrefWidth(180);
        cbNewDvt.setStyle("-fx-font-size: 13px; -fx-pref-height: 36;");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(175);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);

        grid.add(formLabel("Chọn / nhập Mã VT mới:"), 0, 0);
        grid.add(maBox, 1, 0);
        grid.add(formLabel("Tên vật tư mới:"), 0, 1);
        grid.add(txtNewTenVt, 1, 1);
        grid.add(formLabel("Đơn vị tính (ĐVT):"), 0, 2);
        grid.add(cbNewDvt, 1, 2);

        chkTransferAll.setSelected(true);
        chkTransferAll.setWrapText(true);
        chkTransferAll.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0f172a; -fx-padding: 6 0 0 0;");

        Label lblNote = new Label("* Nếu gõ mã vật tư chưa có trong danh mục, hệ thống sẽ tự thêm mới vào danh mục.");
        lblNote.setWrapText(true);
        lblNote.setStyle("-fx-font-size: 12px; -fx-text-fill: #1d4ed8; -fx-font-style: italic;");

        VBox card = new VBox(10, titleRow, grid, chkTransferAll, lblNote);
        card.setPadding(new Insets(12, 14, 14, 14));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #99f6e4; -fx-border-radius: 8;");
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    private Label formLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        return l;
    }

    private HBox buildFooter() {
        lblStatus.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #475569;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        btnConfirm.setMinWidth(Region.USE_PREF_SIZE);
        btnConfirm.setStyle("-fx-background-color: #0284c7; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-padding: 8 22; -fx-cursor: hand;");

        btnCancel.setMinWidth(Region.USE_PREF_SIZE);
        btnCancel.setStyle("-fx-font-size: 13.5px; -fx-padding: 8 18; -fx-cursor: hand;");

        HBox bar = new HBox(10, lblStatus, sp, btnConfirm, btnCancel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 12, 8, 12));
        bar.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return bar;
    }

    // ==================== POPUP GỢI Ý ====================

    private void setupPopups() {
        lvContract.setPrefWidth(760);
        lvContract.setPrefHeight(270);
        lvContract.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ContractOption item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label lblHd = new Label(safe(item.hopDong()));
                    lblHd.setMinWidth(115);
                    lblHd.setStyle("-fx-font-weight: bold; -fx-text-fill: #0369a1; -fx-font-size: 13px;");

                    StringBuilder d = new StringBuilder();
                    if (!safe(item.tenHang()).isEmpty()) d.append(safe(item.tenHang()));
                    if (!safe(item.size()).isEmpty()) d.append(" • ").append(safe(item.size()));
                    if (!safe(item.quiCach()).isEmpty()) d.append(" • ").append(safe(item.quiCach()));
                    if (!safe(item.khachHang()).isEmpty()) d.append(" — ").append(safe(item.khachHang()));

                    Label lblD = new Label(d.toString());
                    lblD.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12.5px;");
                    HBox.setHgrow(lblD, Priority.ALWAYS);

                    Label lblTlsx = new Label("TLSX: " + QTY_FMT.format(item.tlsx()));
                    lblTlsx.setMinWidth(Region.USE_PREF_SIZE);
                    lblTlsx.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; "
                            + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");

                    HBox box = new HBox(8, lblHd);
                    if (!safe(item.hieuBaoBi()).isEmpty()) {
                        Label lblBrand = new Label("Nhãn: " + safe(item.hieuBaoBi()));
                        lblBrand.setMinWidth(Region.USE_PREF_SIZE);
                        lblBrand.setStyle("-fx-background-color: #f3e8ff; -fx-text-fill: #6b21a8; "
                                + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");
                        box.getChildren().add(lblBrand);
                    }
                    box.getChildren().addAll(lblD, lblTlsx);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setText(null);
                    setGraphic(box);
                    setStyle("-fx-padding: 5 10;");
                }
            }
        });
        contractPopup.setAutoHide(true);
        contractPopup.getContent().add(wrapPopup(lvContract));

        lvNewVt.setPrefWidth(720);
        lvNewVt.setPrefHeight(280);
        lvNewVt.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(VatTu item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    String ma = safe(item.getMaVT());
                    String ten = safe(item.getTenVT());
                    String dvt = safe(item.getDvt());
                    boolean thung = isThungMaterial(ma, ten);

                    Label lblMa = new Label(ma);
                    lblMa.setMinWidth(145);
                    lblMa.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-text-fill: "
                            + (thung ? "#c2410c;" : "#0369a1;"));

                    Label lblDvt = new Label("[" + (dvt.isEmpty() ? "-" : dvt) + "]");
                    lblDvt.setMinWidth(50);
                    lblDvt.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11.5px;");

                    Label lblTen = new Label(ten);
                    lblTen.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12.5px;");
                    HBox.setHgrow(lblTen, Priority.ALWAYS);

                    HBox box = new HBox(8, lblMa, lblDvt, lblTen);
                    box.setAlignment(Pos.CENTER_LEFT);
                    if (thung) {
                        Label tag = new Label("THÙNG");
                        tag.setStyle("-fx-background-color: #fdba74; -fx-text-fill: #7c2d12; "
                                + "-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-padding: 1 5; -fx-background-radius: 4;");
                        box.getChildren().add(tag);
                    }
                    setText(null);
                    setGraphic(box);
                    setStyle("-fx-padding: 5 8;");
                }
            }
        });
        newVtPopup.setAutoHide(true);
        newVtPopup.getContent().add(wrapPopup(lvNewVt));
    }

    private VBox wrapPopup(ListView<?> lv) {
        VBox box = new VBox(lv);
        box.setStyle("-fx-background-color: #ffffff; -fx-border-color: #0284c7; -fx-border-width: 1; "
                + "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.18), 10, 0, 0, 3);");
        return box;
    }

    // ==================== SỰ KIỆN ====================

    private void bindEvents() {
        // Bước 1: Hợp đồng
        txtContract.textProperty().addListener((obs, oldV, newV) -> {
            if (!suppressContractPopup && txtContract.isFocused()) {
                showContractSuggestions(newV);
            }
        });
        txtContract.setOnMouseClicked(e -> {
            if (!allContracts.isEmpty()) {
                boolean showingSelected = selectedContract != null
                        && txtContract.getText().equals(selectedContract.displayLabel());
                if (showingSelected) txtContract.selectAll();
                showContractSuggestions(showingSelected ? "" : txtContract.getText());
            }
        });
        btnClearContract.setOnAction(e -> {
            suppressContractPopup = true;
            try { txtContract.clear(); } finally { suppressContractPopup = false; }
            txtContract.requestFocus();
            showContractSuggestions("");
        });
        btnDropContract.setOnAction(e -> {
            if (contractPopup.isShowing()) {
                contractPopup.hide();
            } else {
                txtContract.requestFocus();
                showContractSuggestions("");
            }
        });
        txtContract.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode() == KeyCode.DOWN) {
                if (!contractPopup.isShowing()) showContractSuggestions(txtContract.getText());
                moveSelection(lvContract, 1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.UP && contractPopup.isShowing()) {
                moveSelection(lvContract, -1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.ENTER && contractPopup.isShowing()) {
                ContractOption sel = lvContract.getSelectionModel().getSelectedItem();
                if (sel == null && !lvContract.getItems().isEmpty()) sel = lvContract.getItems().get(0);
                if (sel != null) {
                    selectContract(sel, null);
                    contractPopup.hide();
                    ev.consume();
                }
            } else if (ev.getCode() == KeyCode.ESCAPE && contractPopup.isShowing()) {
                contractPopup.hide();
                ev.consume();
            }
        });
        lvContract.setOnMouseClicked(e -> {
            ContractOption sel = lvContract.getSelectionModel().getSelectedItem();
            if (sel != null) {
                selectContract(sel, null);
                contractPopup.hide();
            }
        });

        // Bước 2: Vật tư cũ
        cbOldVatTu.valueProperty().addListener((obs, oldV, newV) -> {
            if (newV != null && selectedContract != null) {
                loadOldMetricsAsync(selectedContract.idDonHang(), newV);
            } else {
                lblOldMetrics.setText("Chọn vật tư trong hợp đồng để xem số liệu Nhập / Xuất / Tiến độ.");
            }
        });

        // Bước 3: Vật tư mới
        txtNewMaVt.textProperty().addListener((obs, oldV, newV) -> {
            updateNewCodeBadge(newV);
            if (!suppressVtPopup && txtNewMaVt.isFocused()) {
                newVtAnchor = txtNewMaVt;
                showNewVtSuggestions(newV);
            }
        });
        txtNewTenVt.textProperty().addListener((obs, oldV, newV) -> {
            if (!suppressVtPopup && txtNewTenVt.isFocused() && safe(txtNewMaVt.getText()).isEmpty()) {
                newVtAnchor = txtNewTenVt;
                showNewVtSuggestions(newV);
            }
        });
        btnDropNewVt.setOnAction(e -> {
            if (newVtPopup.isShowing()) {
                newVtPopup.hide();
            } else {
                newVtAnchor = txtNewMaVt;
                txtNewMaVt.requestFocus();
                showNewVtSuggestions(txtNewMaVt.getText());
            }
        });
        txtNewMaVt.focusedProperty().addListener((obs, wasF, isF) -> {
            if (wasF && !isF) autoFillExactNewCode(txtNewMaVt.getText());
        });

        bindNewVtKeyNav(txtNewMaVt, true);
        bindNewVtKeyNav(txtNewTenVt, false);

        lvNewVt.setOnMouseClicked(e -> {
            VatTu sel = lvNewVt.getSelectionModel().getSelectedItem();
            if (sel != null) applyNewVtSuggestion(sel);
        });

        btnConfirm.setOnAction(e -> submitSwap());
        btnCancel.setOnAction(e -> {
            setResult(swappedAny);
            close();
        });
    }

    private void bindNewVtKeyNav(TextField field, boolean isCodeField) {
        field.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode() == KeyCode.DOWN) {
                if (!newVtPopup.isShowing()) {
                    newVtAnchor = field;
                    showNewVtSuggestions(field.getText());
                }
                moveSelection(lvNewVt, 1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.UP && newVtPopup.isShowing()) {
                moveSelection(lvNewVt, -1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.ESCAPE && newVtPopup.isShowing()) {
                newVtPopup.hide();
                ev.consume();
            } else if (ev.getCode() == KeyCode.ENTER) {
                if (newVtPopup.isShowing()) {
                    VatTu sel = lvNewVt.getSelectionModel().getSelectedItem();
                    if (sel != null) {
                        applyNewVtSuggestion(sel);
                        ev.consume();
                        return;
                    }
                }
                if (isCodeField) {
                    autoFillExactNewCode(txtNewMaVt.getText());
                    txtNewTenVt.requestFocus();
                    ev.consume();
                }
            }
        });
    }

    private void moveSelection(ListView<?> lv, int delta) {
        int size = lv.getItems().size();
        if (size == 0) return;
        int cur = lv.getSelectionModel().getSelectedIndex();
        int next = (cur < 0) ? 0 : Math.max(0, Math.min(size - 1, cur + delta));
        lv.getSelectionModel().select(next);
        lv.scrollTo(next);
    }

    // ==================== NẠP DỮ LIỆU & GỢI Ý ====================

    private void loadInitialData() {
        setBusy(true, "Đang tải danh sách hợp đồng & danh mục vật tư...");
        Task<InitData> task = new Task<>() {
            @Override
            protected InitData call() {
                return new InitData(dao.findAllContracts(), dao.findAllVatTu(), fullDao.findQuyDoiBocPeMap());
            }
        };
        task.setOnSucceeded(e -> {
            InitData d = task.getValue();
            this.allContracts = d.contracts();
            this.allVatTu = d.vatTus();
            this.quyDoiPeMap = d.peMap();

            vatTuByCodeUpper.clear();
            for (VatTu v : allVatTu) {
                String code = safe(v.getMaVT());
                if (!code.isEmpty()) {
                    vatTuByCodeUpper.putIfAbsent(code.toUpperCase(Locale.ROOT), v);
                }
            }
            setBusy(false, "Sẵn sàng. Chọn hợp đồng -> chọn vật tư cũ -> chọn/nhập mã vật tư mới.");

            if (initialIdDonHang != null && initialIdDonHang > 0) {
                allContracts.stream()
                        .filter(c -> c.idDonHang() == initialIdDonHang)
                        .findFirst()
                        .ifPresent(c -> selectContract(c, initialIdVatTu));
            } else {
                Platform.runLater(() -> {
                    txtContract.requestFocus();
                    showContractSuggestions("");
                });
            }
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            setBusy(false, "Lỗi tải dữ liệu: " + (ex != null ? ex.getMessage() : "Không xác định"));
        });
        executor.submit(task);
    }

    private void selectContract(ContractOption contract, Long preselectIdVatTu) {
        this.selectedContract = contract;
        suppressContractPopup = true;
        try {
            txtContract.setText(contract.displayLabel());
        } finally {
            suppressContractPopup = false;
        }
        lblContractInfo.setText(
                "HĐ: " + safe(contract.hopDong())
                        + (safe(contract.hieuBaoBi()).isEmpty() ? "" : "  |  Nhãn BB: " + safe(contract.hieuBaoBi()))
                        + "  |  Tên hàng: " + safe(contract.tenHang())
                        + "  |  Size: " + safe(contract.size())
                        + "  |  Qui cách: " + safe(contract.quiCach())
                        + "  |  TLSX: " + QTY_FMT.format(contract.tlsx()) + " thùng"
        );

        setBusy(true, "Đang tải vật tư của hợp đồng " + safe(contract.hopDong()) + "...");
        Task<List<AllocationLine>> task = new Task<>() {
            @Override
            protected List<AllocationLine> call() {
                return dao.findAllMaterialsInContract(contract.idDonHang());
            }
        };
        task.setOnSucceeded(e -> {
            List<AllocationLine> list = task.getValue();
            cbOldVatTu.getItems().setAll(list);
            setBusy(false, list.isEmpty()
                    ? "Hợp đồng này chưa có vật tư nào để đổi."
                    : "Đã tải " + list.size() + " vật tư của HĐ " + safe(contract.hopDong()) + ".");

            AllocationLine toSelect = null;
            if (preselectIdVatTu != null && preselectIdVatTu > 0) {
                for (AllocationLine a : list) {
                    if (a.getIdVatTu() != null && a.getIdVatTu().equals(preselectIdVatTu)) {
                        toSelect = a;
                        break;
                    }
                }
            }
            if (toSelect == null && !list.isEmpty()) {
                toSelect = list.get(0);
            }
            cbOldVatTu.setValue(toSelect);
            if (toSelect != null) {
                Platform.runLater(txtNewMaVt::requestFocus);
            }
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            setBusy(false, "Lỗi tải vật tư HĐ: " + (ex != null ? ex.getMessage() : "Không xác định"));
        });
        executor.submit(task);
    }

    private void loadOldMetricsAsync(long idDonHang, AllocationLine oldVt) {
        if (oldVt.getIdVatTu() == null) return;
        lblOldMetrics.setText("Đang kiểm tra số liệu Nhập / Xuất / Tiến độ của " + safe(oldVt.getMaVatTu()) + "...");
        Task<MaterialMetricsSummary> task = new Task<>() {
            @Override
            protected MaterialMetricsSummary call() {
                return dao.findMetricsSummary(idDonHang, oldVt.getIdVatTu(), oldVt.getMaVatTu());
            }
        };
        task.setOnSucceeded(e -> {
            MaterialMetricsSummary m = task.getValue();
            lblOldMetrics.setText(
                    "Số liệu hiện tại của [" + safe(oldVt.getMaVatTu()) + "]:   "
                            + "Định mức: " + QTY_FMT.format(oldVt.getDinhMuc() != null ? oldVt.getDinhMuc() : BigDecimal.ONE)
                            + "  |  Nhập: " + QTY_FMT.format(m.nhap())
                            + "  |  Xuất: " + QTY_FMT.format(m.xuat())
                            + "  |  Tiến độ đợt: " + m.soDotGiao() + " đợt"
                            + "  |  Chuyển An Phú: " + QTY_FMT.format(m.slChuyenAnPhu())
                            + "  |  SL cần lấy: " + QTY_FMT.format(m.slCanLay())
            );
        });
        executor.submit(task);
    }

    private void showContractSuggestions(String query) {
        if (allContracts.isEmpty()) {
            contractPopup.hide();
            return;
        }
        String q = safe(query).toLowerCase(Locale.ROOT);
        List<ContractOption> matches = new ArrayList<>();
        if (q.isEmpty()) {
            int limit = Math.min(30, allContracts.size());
            for (int i = 0; i < limit; i++) matches.add(allContracts.get(i));
        } else {
            String[] tokens = q.split("\\s+");
            record Sc(ContractOption c, int score) {}
            List<Sc> scored = new ArrayList<>();
            for (ContractOption c : allContracts) {
                String blob = (c.displayLabel() + " " + safe(c.hieuBaoBi())).toLowerCase(Locale.ROOT);
                boolean ok = true;
                for (String tk : tokens) {
                    if (!blob.contains(tk)) { ok = false; break; }
                }
                if (!ok) continue;
                String hd = safe(c.hopDong()).toLowerCase(Locale.ROOT);
                int score = hd.equals(q) ? 0 : hd.startsWith(q) ? 1 : hd.contains(q) ? 2 : 3;
                scored.add(new Sc(c, score));
            }
            scored.sort(Comparator.comparingInt(Sc::score));
            int limit = Math.min(30, scored.size());
            for (int i = 0; i < limit; i++) matches.add(scored.get(i).c());
        }
        if (matches.isEmpty()) {
            contractPopup.hide();
            return;
        }
        lvContract.getItems().setAll(matches);
        lvContract.getSelectionModel().selectFirst();
        lvContract.setPrefWidth(Math.max(700, txtContract.getWidth()));
        showPopupBelow(contractPopup, txtContract);
    }

    private void showNewVtSuggestions(String rawQuery) {
        if (allVatTu.isEmpty()) {
            newVtPopup.hide();
            return;
        }
        String q = safe(rawQuery).toLowerCase(Locale.ROOT);
        List<VatTu> top = new ArrayList<>();
        if (q.isEmpty()) {
            for (VatTu v : allVatTu) {
                if (!NhapVatTuHopDongDao.isTempCode(v.getMaVT())) {
                    top.add(v);
                    if (top.size() >= 25) break;
                }
            }
        } else {
            String qUpper = q.toUpperCase(Locale.ROOT);
            record Sv(VatTu vt, int score) {}
            List<Sv> scored = new ArrayList<>();
            for (VatTu v : allVatTu) {
                String ma = safe(v.getMaVT());
                String maU = ma.toUpperCase(Locale.ROOT);
                String tenL = safe(v.getTenVT()).toLowerCase(Locale.ROOT);
                int score = maU.equals(qUpper) ? 0
                        : maU.startsWith(qUpper) ? 1
                        : maU.contains(qUpper) ? 2
                        : tenL.startsWith(q) ? 3
                        : tenL.contains(q) ? 4 : -1;
                if (score >= 0) {
                    if (NhapVatTuHopDongDao.isTempCode(ma)) score += 10;
                    scored.add(new Sv(v, score));
                }
            }
            scored.sort(Comparator.comparingInt(Sv::score).thenComparing(s -> safe(s.vt().getMaVT())));
            int limit = Math.min(20, scored.size());
            for (int i = 0; i < limit; i++) top.add(scored.get(i).vt());
        }
        if (top.isEmpty()) {
            newVtPopup.hide();
            return;
        }
        lvNewVt.getItems().setAll(top);
        lvNewVt.getSelectionModel().selectFirst();
        lvNewVt.setPrefWidth(Math.max(660, txtNewMaVt.getWidth() + 44));
        showPopupBelow(newVtPopup, newVtAnchor != null ? newVtAnchor : txtNewMaVt);
    }

    private void applyNewVtSuggestion(VatTu vt) {
        newVtPopup.hide();
        suppressVtPopup = true;
        try {
            txtNewMaVt.setText(safe(vt.getMaVT()));
            txtNewTenVt.setText(safe(vt.getTenVT()));
            String dvt = safe(vt.getDvt());
            cbNewDvt.setValue(dvt.isEmpty() ? "cái" : dvt);
        } finally {
            suppressVtPopup = false;
        }
        updateNewCodeBadge(txtNewMaVt.getText());
    }

    private void autoFillExactNewCode(String rawCode) {
        String code = safe(rawCode);
        if (code.isEmpty()) return;
        VatTu matched = vatTuByCodeUpper.get(code.toUpperCase(Locale.ROOT));
        if (matched == null) return;
        suppressVtPopup = true;
        try {
            txtNewMaVt.setText(safe(matched.getMaVT()));
            if (safe(txtNewTenVt.getText()).isEmpty()) {
                txtNewTenVt.setText(safe(matched.getTenVT()));
            }
            if (!safe(matched.getDvt()).isEmpty()) {
                cbNewDvt.setValue(safe(matched.getDvt()));
            }
        } finally {
            suppressVtPopup = false;
        }
        updateNewCodeBadge(txtNewMaVt.getText());
    }

    private void updateNewCodeBadge(String rawCode) {
        String code = safe(rawCode);
        if (code.isEmpty()) {
            lblNewCodeStatus.setText("");
            return;
        }
        VatTu matched = vatTuByCodeUpper.get(code.toUpperCase(Locale.ROOT));
        if (matched != null) {
            lblNewCodeStatus.setText("✓ Mã có sẵn trong danh mục [" + safe(matched.getDvt()) + "]");
            lblNewCodeStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #059669;");
        } else {
            lblNewCodeStatus.setText("✦ Mã mới — sẽ tự thêm vào danh mục");
            lblNewCodeStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #ea580c;");
        }
    }

    private void showPopupBelow(Popup popup, TextField anchor) {
        Window owner = anchor.getScene() != null ? anchor.getScene().getWindow() : null;
        if (owner == null) return;
        Bounds b = anchor.localToScreen(anchor.getBoundsInLocal());
        if (b == null) return;
        if (!popup.isShowing()) {
            popup.show(owner, b.getMinX(), b.getMaxY() + 2);
        } else {
            popup.setX(b.getMinX());
            popup.setY(b.getMaxY() + 2);
        }
    }

    // ==================== XÁC NHẬN ĐỔI MÃ ====================

    private void submitSwap() {
        if (selectedContract == null) {
            lblStatus.setText("⚠ Vui lòng chọn Hợp đồng ở Bước 1.");
            txtContract.requestFocus();
            return;
        }
        AllocationLine oldVt = cbOldVatTu.getValue();
        if (oldVt == null || oldVt.getIdVatTu() == null) {
            lblStatus.setText("⚠ Vui lòng chọn Vật tư hiện tại cần đổi ở Bước 2.");
            cbOldVatTu.requestFocus();
            return;
        }

        autoFillExactNewCode(txtNewMaVt.getText());
        String newMa = safe(txtNewMaVt.getText());
        String newTen = safe(txtNewTenVt.getText());
        String newDvt = safe(cbNewDvt.getEditor().getText());
        if (newMa.isEmpty() && newTen.isEmpty()) {
            lblStatus.setText("⚠ Vui lòng chọn hoặc nhập Mã VT mới (hoặc Tên VT mới) ở Bước 3.");
            txtNewMaVt.requestFocus();
            return;
        }

        ContractOption contract = selectedContract;
        boolean transferAll = chkTransferAll.isSelected();
        setBusy(true, "Đang thực hiện đổi mã vật tư " + safe(oldVt.getMaVatTu()) + " -> " + (newMa.isEmpty() ? "TMP_..." : newMa) + "...");

        Task<SwapResult> task = new Task<>() {
            @Override
            protected SwapResult call() {
                return dao.swapMaterialForContract(
                        contract,
                        oldVt.getIdVatTu(),
                        oldVt.getMaVatTu(),
                        newMa,
                        newTen,
                        newDvt,
                        transferAll,
                        quyDoiPeMap,
                        actor
                );
            }
        };
        task.setOnSucceeded(e -> {
            SwapResult res = task.getValue();
            swappedAny = true;

            StringBuilder msg = new StringBuilder();
            msg.append("Đã đổi mã vật tư trên HĐ ").append(safe(contract.hopDong()))
                    .append(": ").append(res.oldMaVatTu()).append(" → ").append(res.newMaVatTu());
            if (res.createdCatalog()) {
                msg.append("\n• Đã tự thêm mới mã vào Danh mục Vật tư.");
            }
            if (transferAll) {
                msg.append("\n• Đã chuyển số liệu: Nhập (").append(res.movedNhapRows())
                        .append(" phiếu), Xuất (").append(res.movedXuatRows())
                        .append(" dòng), Tiến độ (").append(res.movedDotRows())
                        .append(" đợt), Chuyển An Phú (").append(res.movedAnPhuRows())
                        .append("), SL cần lấy (").append(res.movedCanLayRows()).append(").");
            }

            if (getDialogPane().getScene() != null) {
                Notification.showInfo(getDialogPane().getScene().getWindow(), "Đổi mã vật tư thành công", msg.toString(), null);
            }
            setResult(true);
            close();
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            if (ex != null) ex.printStackTrace();
            String msg = ex != null ? ex.getMessage() : "Lỗi không xác định";
            setBusy(false, "Lỗi đổi mã vật tư: " + msg);
            if (getDialogPane().getScene() != null) {
                Notification.showError(getDialogPane().getScene().getWindow(), "Không thể đổi mã vật tư", msg, null);
            }
        });
        executor.submit(task);
    }

    private void setBusy(boolean busy, String status) {
        btnConfirm.setDisable(busy);
        cbOldVatTu.setDisable(busy);
        if (status != null) lblStatus.setText(status);
    }

    private static boolean isThungMaterial(String ma, String ten) {
        TheoDoiBaoBiFull probe = new TheoDoiBaoBiFull();
        probe.setMaVatTu(ma);
        probe.setTenVatTu(ten);
        return TheoDoiBaoBiFullView.isVatTuThung(probe);
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private record InitData(List<ContractOption> contracts, List<VatTu> vatTus, Map<String, BigDecimal> peMap) {}
}
