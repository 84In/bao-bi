package com.stapimex.baobi.view;

import com.stapimex.baobi.dao.NhapVatTuHopDongDao;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.AllocationLine;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.ContractOption;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.SaveResult;
import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import com.stapimex.baobi.model.VatTu;
import com.stapimex.baobi.view.ui.Notification;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cửa sổ nhập vật tư nhanh cho Hợp đồng theo phong cách Excel kế hoạch bao bì:
 * - Gợi ý mã/tên vật tư có sẵn tức thì khi gõ (↑/↓/Enter)
 * - Thanh nhập nhanh vòng lặp Enter -> tự thêm dòng & quay về ô Mã vật tư
 * - Sửa trực tiếp trên lưới TableView, tự tính SL Lãnh theo HĐ = TLSX × ĐM (quy đổi PE)
 * - Nạp nhanh từ Định mức chuẩn & dán hàng loạt từ Excel (Ctrl+V)
 */
public class NhapVatTuHopDongDialog extends Dialog<Boolean> {

    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.####");
    private static final DecimalFormat QTY_FMT = new DecimalFormat("#,##0.##");
    private static final PseudoClass THUNG_ROW_PSEUDO_CLASS = PseudoClass.getPseudoClass("thung-row");

    private static final String GRID_CSS = Base64.getEncoder().encodeToString((
            ".table-view .column-header-background {" +
                    "    -fx-background-color: #f1f5f9;" +
                    "}" +
                    ".table-view .column-header {" +
                    "    -fx-background-color: #e2e8f0;" +
                    "    -fx-border-color: #cbd5e1;" +
                    "    -fx-border-width: 0 0.5 1 0;" +
                    "    -fx-size: 36;" +
                    "}" +
                    ".table-view .column-header .label {" +
                    "    -fx-text-fill: #0f172a;" +
                    "    -fx-font-weight: bold;" +
                    "    -fx-font-size: 12px;" +
                    "}" +
                    ".table-view .table-cell {" +
                    "    -fx-background-color: transparent;" +
                    "    -fx-border-color: #e2e8f0;" +
                    "    -fx-border-width: 0 0.5 0.5 0;" +
                    "    -fx-font-size: 13px;" +
                    "}" +
                    ".table-view .table-cell.num-cell {" +
                    "    -fx-alignment: CENTER-RIGHT;" +
                    "}" +
                    ".table-view .table-cell.center-cell {" +
                    "    -fx-alignment: CENTER;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:odd:thung-row {" +
                    "    -color-cell-bg: #fdba74;" +
                    "    -color-cell-bg-odd: #fdba74;" +
                    "    -fx-background-color: -color-cell-border, #fdba74;" +
                    "    -fx-background-insets: 0, 0 0 1 0;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row > .table-cell {" +
                    "    -fx-background-color: transparent;" +
                    "    -fx-text-fill: #0f172a;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row:hover {" +
                    "    -fx-background-color: -color-cell-border, #fb923c;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row:selected," +
                    ".table-view:focused > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row:selected {" +
                    "    -fx-background-color: -color-cell-border, #bae6fd;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row:selected > .table-cell," +
                    ".table-view:focused > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row:selected > .table-cell {" +
                    "    -fx-background-color: transparent;" +
                    "    -fx-text-fill: #0f172a;" +
                    "}"
    ).getBytes(StandardCharsets.UTF_8));

    private final NhapVatTuHopDongDao dao = new NhapVatTuHopDongDao();
    private final TheoDoiBaoBiFullDao fullDao = new TheoDoiBaoBiFullDao();
    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "baobi-nhap-vt-bg");
        t.setDaemon(true);
        return t;
    });

    private final Long initialIdDonHang;
    private final String actor;

    // Dữ liệu nền
    private List<ContractOption> allContracts = List.of();
    private List<VatTu> allVatTu = List.of();
    private final Map<String, VatTu> vatTuByCodeUpper = new HashMap<>();
    private Map<Long, BigDecimal> defaultDinhMucByVt = Map.of();
    private Map<String, BigDecimal> quyDoiPeMap = Map.of();

    private ContractOption activeContract;
    private final ObservableList<RowModel> rows = FXCollections.observableArrayList();
    private final Set<Long> removedVatTuIds = new HashSet<>();
    private RowModel editingRow = null;
    private boolean savedAny = false;
    private boolean suppressContractPopup = false;
    private boolean suppressVtPopup = false;

    // UI — Hợp đồng
    private final TextField txtContractSearch = new TextField();
    private final Button btnClearContract = new Button("✕");
    private final Button btnShowContracts = new Button("▾");
    private final Label lblContractMeta = new Label("Chưa chọn hợp đồng.");
    private final Popup contractPopup = new Popup();
    private final ListView<ContractOption> lvContractSuggest = new ListView<>();

    // UI — Thanh nhập nhanh kiểu Excel
    private VBox quickEntryCard;
    private final Label lblQuickEntryTitle = new Label("2. NHẬP NHANH VẬT TƯ (GÕ MÃ/TÊN ĐỂ GỢI Ý • ĐỂ TRỐNG MÃ = TỰ TẠO MÃ TẠM TMP_...)");
    private final TextField txtMaVt = new TextField();
    private final TextField txtTenVt = new TextField();
    private final ComboBox<String> cbDvt = new ComboBox<>();
    private final TextField txtDinhMuc = new TextField("1");
    private final TextField txtTonRk = new TextField("0");
    private final TextField txtDot1Ngay = new TextField();
    private final TextField txtDot1Sl = new TextField();
    private final TextField txtGhiChu = new TextField();
    private final Button btnQuickAdd = new Button("+ Thêm vào bảng (Enter)");
    private final Button btnCancelEdit = new Button("Hủy sửa");
    private final Label lblMatchBadge = new Label("Gõ mã hoặc tên vật tư để tìm gợi ý có sẵn");

    private final Popup vtPopup = new Popup();
    private final ListView<VatTu> lvVtSuggest = new ListView<>();
    private TextField vtPopupAnchor = txtMaVt;

    // UI — Hành động & Bảng
    private final Button btnSuggestBom = new Button("⚡ Nạp từ Định mức");
    private final Button btnPasteExcel = new Button("📋 Dán từ Excel");
    private final Button btnEditSelected = new Button("✎ Sửa dòng chọn");
    private final Button btnSwapCode = new Button("🔄 Đổi mã VT");
    private final Button btnAddBlank = new Button("+ Dòng trống (F2)");
    private final Button btnDeleteSelected = new Button("✕ Xóa dòng chọn");
    private final TableView<RowModel> table = new TableView<>();

    // UI — Chân trang
    private final Label lblStatus = new Label("Đang tải danh mục hợp đồng & vật tư...");
    private final Label lblRowSummary = new Label("0 vật tư");
    private final Button btnSave = new Button("💾 Lưu vật tư cho HĐ (Ctrl+S)");
    private final Button btnClose = new Button("Đóng");

    public NhapVatTuHopDongDialog(Long initialIdDonHang, String actor) {
        this.initialIdDonHang = initialIdDonHang;
        this.actor = (actor == null || actor.isBlank()) ? System.getProperty("user.name", "system") : actor;

        setTitle("Nhập nhanh Vật tư cho Hợp đồng — Kế hoạch Bao bì");
        setResizable(true);

        // Dùng nút đóng ẩn của DialogPane để tự quản lý footer gọn đẹp, không để Enter tự đóng dialog
        ButtonType hiddenClose = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().add(hiddenClose);
        Button hiddenBtn = (Button) getDialogPane().lookupButton(hiddenClose);
        if (hiddenBtn != null) {
            hiddenBtn.setVisible(false);
            hiddenBtn.setManaged(false);
            hiddenBtn.setDefaultButton(false);
        }

        Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
        double targetW = Math.min(Math.max(1220, screenBounds.getWidth() * 0.94), screenBounds.getWidth() - 24);
        double targetH = Math.min(Math.max(700, screenBounds.getHeight() * 0.90), screenBounds.getHeight() - 24);

        VBox root = new VBox(10,
                buildContractCard(),
                buildQuickEntryCard(),
                buildTableCard(),
                buildFooterBar()
        );
        root.setPadding(new Insets(14));
        root.setPrefSize(targetW, targetH);
        root.setStyle("-fx-background-color: #f3f5f8; -fx-font-size: 13px;");
        VBox.setVgrow(root.getChildren().get(2), Priority.ALWAYS);

        getDialogPane().setContent(root);
        getDialogPane().setPrefSize(targetW, targetH);
        getDialogPane().setPadding(Insets.EMPTY);

        setOnShown(ev -> {
            Window win = getDialogPane().getScene() != null ? getDialogPane().getScene().getWindow() : null;
            if (win instanceof Stage stage) {
                Rectangle2D vb = Screen.getScreensForRectangle(stage.getX(), stage.getY(), 1, 1)
                        .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
                double w = Math.min(Math.max(1220, vb.getWidth() * 0.94), vb.getWidth() - 20);
                double h = Math.min(Math.max(700, vb.getHeight() * 0.90), vb.getHeight() - 20);
                stage.setMinWidth(1020);
                stage.setMinHeight(640);
                stage.setWidth(w);
                stage.setHeight(h);
                stage.setX(vb.getMinX() + (vb.getWidth() - w) / 2.0);
                stage.setY(vb.getMinY() + (vb.getHeight() - h) / 2.0);
            }
        });

        setupPopups();
        bindEvents(root);

        setResultConverter(bt -> savedAny);
        setOnHidden(e -> {
            contractPopup.hide();
            vtPopup.hide();
            executor.shutdownNow();
        });

        loadInitialCatalogs();
    }

    // ==================== 1. KHU VỰC CHỌN HỢP ĐỒNG ====================

    private VBox buildContractCard() {
        Label lblTitle = new Label("1. CHỌN HỢP ĐỒNG CẦN NHẬP VẬT TƯ");
        lblTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0284c7;");

        txtContractSearch.setPromptText("Gõ số hợp đồng, nhãn hiệu BB, tên hàng, khách hàng hoặc size để chọn nhanh...");
        txtContractSearch.setStyle("-fx-font-size: 13px; -fx-pref-height: 34;");
        HBox.setHgrow(txtContractSearch, Priority.ALWAYS);

        btnClearContract.setStyle("-fx-cursor: hand; -fx-text-fill: #64748b; -fx-font-weight: bold; -fx-font-size: 13px; -fx-pref-height: 34;");
        btnClearContract.setMinWidth(36);
        btnClearContract.setTooltip(new Tooltip("Xóa để đổi hợp đồng khác"));

        btnShowContracts.setStyle("-fx-cursor: hand; -fx-font-weight: bold; -fx-font-size: 13px; -fx-pref-height: 34;");
        btnShowContracts.setMinWidth(38);
        btnShowContracts.setTooltip(new Tooltip("Mở danh sách hợp đồng"));

        HBox pickerRow = new HBox(6, txtContractSearch, btnClearContract, btnShowContracts);
        pickerRow.setAlignment(Pos.CENTER_LEFT);

        lblContractMeta.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1e293b; "
                + "-fx-background-color: #f0f9ff; -fx-padding: 8 12; -fx-background-radius: 6; "
                + "-fx-border-color: #bae6fd; -fx-border-radius: 6;");
        lblContractMeta.setWrapText(true);
        lblContractMeta.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(7, lblTitle, pickerRow, lblContractMeta);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return card;
    }

    // ==================== 2. THANH NHẬP NHANH KIỂU EXCEL ====================

    private VBox buildQuickEntryCard() {
        lblQuickEntryTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");

        Region hdrSpacer = new Region();
        HBox.setHgrow(hdrSpacer, Priority.ALWAYS);
        lblMatchBadge.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        HBox titleRow = new HBox(8, lblQuickEntryTitle, hdrSpacer, lblMatchBadge);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        String fieldStyle = "-fx-font-size: 13px; -fx-pref-height: 34;";

        txtMaVt.setPromptText("Mã VT (trống = mã tạm)");
        txtMaVt.setPrefWidth(210);
        txtMaVt.setMinWidth(180);
        txtMaVt.setStyle(fieldStyle);

        txtTenVt.setPromptText("Tên vật tư (bắt buộc nếu tạo mã tạm, hoặc gõ tìm)");
        txtTenVt.setMinWidth(260);
        txtTenVt.setStyle(fieldStyle);
        HBox.setHgrow(txtTenVt, Priority.ALWAYS);

        cbDvt.setEditable(true);
        cbDvt.getItems().addAll("cái", "tờ", "kg", "cuộn", "thùng", "bộ", "túi", "hộp", "tấm");
        cbDvt.setValue("cái");
        cbDvt.setPrefWidth(96);
        cbDvt.setMinWidth(90);
        cbDvt.setStyle("-fx-font-size: 13px; -fx-pref-height: 34;");

        txtDinhMuc.setPromptText("ĐM");
        txtDinhMuc.setPrefWidth(82);
        txtDinhMuc.setMinWidth(74);
        txtDinhMuc.setStyle(fieldStyle);
        txtDinhMuc.setTooltip(new Tooltip("SL theo định mức (mặc định 1)"));

        btnQuickAdd.setText("+ Thêm vào bảng (Enter)");
        btnQuickAdd.setMinWidth(Region.USE_PREF_SIZE);
        btnQuickAdd.setStyle("-fx-background-color: #0284c7; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 7 16; -fx-cursor: hand;");

        btnCancelEdit.setMinWidth(Region.USE_PREF_SIZE);
        btnCancelEdit.setStyle("-fx-font-size: 13px; -fx-padding: 7 12; -fx-cursor: hand;");
        btnCancelEdit.setVisible(false);
        btnCancelEdit.setManaged(false);

        HBox quickButtons = new HBox(6, btnQuickAdd, btnCancelEdit);
        quickButtons.setAlignment(Pos.BOTTOM_CENTER);

        HBox primaryInputRow = new HBox(8,
                labeledMini("Mã vật tư", txtMaVt),
                labeledMiniGrow("Tên vật tư *", txtTenVt),
                labeledMini("ĐVT", cbDvt),
                labeledMini("Định mức", txtDinhMuc),
                quickButtons
        );
        primaryInputRow.setAlignment(Pos.BOTTOM_LEFT);

        txtTonRk.setPromptText("0");
        txtTonRk.setPrefWidth(88);
        txtTonRk.setStyle(fieldStyle);
        txtTonRk.setTooltip(new Tooltip("Tồn / Rà kiểm"));

        txtDot1Ngay.setPromptText("VD: 25/12");
        txtDot1Ngay.setPrefWidth(115);
        txtDot1Ngay.setStyle(fieldStyle);

        txtDot1Sl.setPromptText("SL đợt 1");
        txtDot1Sl.setPrefWidth(95);
        txtDot1Sl.setStyle(fieldStyle);

        txtGhiChu.setPromptText("Ghi chú (tùy chọn)...");
        txtGhiChu.setMinWidth(160);
        txtGhiChu.setStyle(fieldStyle);
        HBox.setHgrow(txtGhiChu, Priority.ALWAYS);

        HBox secondaryInputRow = new HBox(8,
                labeledMini("Tồn/Rà kiểm", txtTonRk),
                labeledMini("Đợt 1 - Ngày", txtDot1Ngay),
                labeledMini("Đợt 1 - SL", txtDot1Sl),
                labeledMiniGrow("Ghi chú", txtGhiChu)
        );
        secondaryInputRow.setAlignment(Pos.BOTTOM_LEFT);

        btnSuggestBom.setMinWidth(Region.USE_PREF_SIZE);
        btnSuggestBom.setStyle("-fx-background-color: #ecfdf5; -fx-text-fill: #047857; "
                + "-fx-border-color: #6ee7b7; -fx-border-radius: 5; -fx-background-radius: 5; "
                + "-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-padding: 6 12; -fx-cursor: hand;");

        btnPasteExcel.setMinWidth(Region.USE_PREF_SIZE);
        btnPasteExcel.setStyle("-fx-background-color: #eff6ff; -fx-text-fill: #1d4ed8; "
                + "-fx-border-color: #93c5fd; -fx-border-radius: 5; -fx-background-radius: 5; "
                + "-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-padding: 6 12; -fx-cursor: hand;");

        btnEditSelected.setMinWidth(Region.USE_PREF_SIZE);
        btnEditSelected.setStyle("-fx-background-color: #fffbeb; -fx-text-fill: #b45309; "
                + "-fx-border-color: #fcd34d; -fx-border-radius: 5; -fx-background-radius: 5; "
                + "-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-padding: 6 12; -fx-cursor: hand;");

        btnSwapCode.setMinWidth(Region.USE_PREF_SIZE);
        btnSwapCode.setStyle("-fx-background-color: #fff7ed; -fx-text-fill: #c2410c; "
                + "-fx-border-color: #fdba74; -fx-border-radius: 5; -fx-background-radius: 5; "
                + "-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-padding: 6 12; -fx-cursor: hand;");

        btnAddBlank.setMinWidth(Region.USE_PREF_SIZE);
        btnAddBlank.setStyle("-fx-font-size: 12.5px; -fx-padding: 6 12; -fx-cursor: hand;");

        btnDeleteSelected.setMinWidth(Region.USE_PREF_SIZE);
        btnDeleteSelected.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12.5px; -fx-padding: 6 12; -fx-cursor: hand;");

        Region actSpacer = new Region();
        HBox.setHgrow(actSpacer, Priority.ALWAYS);
        Label lblShortcut = new Label("Bấm ✎ để sửa dòng • 🔄 Đổi mã VT để chuyển cả Nhập/Xuất • Ctrl+S lưu");
        lblShortcut.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        HBox actionRow = new HBox(8, btnSuggestBom, btnPasteExcel, btnEditSelected, btnSwapCode, btnAddBlank, btnDeleteSelected, actSpacer, lblShortcut);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        quickEntryCard = new VBox(8, titleRow, primaryInputRow, secondaryInputRow, actionRow);
        quickEntryCard.setPadding(new Insets(10, 14, 10, 14));
        quickEntryCard.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #99f6e4; -fx-border-radius: 8;");
        return quickEntryCard;
    }

    private VBox labeledMini(String label, javafx.scene.Node control) {
        Label l = new Label(label);
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #475569;");
        return new VBox(3, l, control);
    }

    private VBox labeledMiniGrow(String label, javafx.scene.Node control) {
        VBox box = labeledMini(label, control);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private VBox alignBottom(Button btn) {
        VBox box = new VBox(btn);
        box.setAlignment(Pos.BOTTOM_CENTER);
        return box;
    }

    // ==================== 3. BẢNG LƯỚI EXCEL CHỈNH SỬA TRỰC TIẾP ====================

    @SuppressWarnings("unchecked")
    private VBox buildTableCard() {
        table.setItems(rows);
        table.setEditable(true);
        table.setFixedCellSize(34);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.setPlaceholder(new Label("Chưa có vật tư nào cho hợp đồng này. Gõ mã vật tư ở trên hoặc bấm '⚡ Nạp từ Định mức'."));
        table.getStylesheets().add("data:text/css;base64," + GRID_CSS);

        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(RowModel item, boolean empty) {
                super.updateItem(item, empty);
                pseudoClassStateChanged(THUNG_ROW_PSEUDO_CLASS, !empty && item != null && item.isThung());
            }
        });

        // 1. STT
        TableColumn<RowModel, Number> colStt = new TableColumn<>("STT");
        colStt.setPrefWidth(42);
        colStt.setSortable(false);
        colStt.setCellValueFactory(c -> new SimpleObjectProperty<>(rows.indexOf(c.getValue()) + 1));
        colStt.setCellFactory(c -> new TableCell<>() {
            { getStyleClass().add("center-cell"); }
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : String.valueOf(getIndex() + 1));
            }
        });

        // 2. Nguồn / Trạng thái
        TableColumn<RowModel, String> colTag = new TableColumn<>("Trạng thái");
        colTag.setPrefWidth(76);
        colTag.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().statusBadge()));
        colTag.setCellFactory(c -> new TableCell<>() {
            private final Label badge = new Label();
            { getStyleClass().add("center-cell"); }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(item);
                badge.setStyle(badgeStyle(item));
                setText(null);
                setGraphic(badge);
            }
        });

        // 3. Mã vật tư (có tự nhận diện danh mục khi sửa xong)
        TableColumn<RowModel, String> colMa = new TableColumn<>("Mã vật tư *");
        colMa.setPrefWidth(175);
        colMa.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().maVatTu));
        colMa.setCellFactory(TextFieldTableCell.forTableColumn());
        colMa.setOnEditCommit(ev -> {
            RowModel r = ev.getRowValue();
            String code = safe(ev.getNewValue());
            if (NhapVatTuHopDongDao.isMissingCode(code)) {
                code = !safe(r.tenVatTu).isEmpty() ? NhapVatTuHopDongDao.generateTempCode(activeContract) : "";
            }
            for (RowModel other : rows) {
                if (other != r && !code.isEmpty() && safe(other.maVatTu).equalsIgnoreCase(code)) {
                    lblStatus.setText("⚠ Mã vật tư [" + code + "] đã tồn tại ở dòng khác trong hợp đồng này.");
                    table.refresh();
                    return;
                }
            }
            r.maVatTu = code;
            r.modified = true;
            VatTu matched = vatTuByCodeUpper.get(code.toUpperCase(Locale.ROOT));
            if (matched != null) {
                r.idVatTu = matched.getIdVatTu();
                r.maVatTu = safe(matched.getMaVT());
                r.tenVatTu = safe(matched.getTenVT());
                r.dvt = safe(matched.getDvt());
                r.existingInCatalog = true;
                if (r.dinhMuc == null || r.dinhMuc.compareTo(BigDecimal.ZERO) <= 0) {
                    r.dinhMuc = defaultDinhMucByVt.getOrDefault(matched.getIdVatTu(), BigDecimal.ONE);
                }
            } else {
                r.idVatTu = null;
                r.existingInCatalog = false;
            }
            table.refresh();
            updateSummary();
        });

        // 4. Tên vật tư (nếu mã trống mà nhập tên -> tự sinh mã tạm)
        TableColumn<RowModel, String> colTen = editableTextCol("Tên vật tư", 320,
                r -> r.tenVatTu, (r, v) -> {
                    r.tenVatTu = v;
                    if (NhapVatTuHopDongDao.isMissingCode(r.maVatTu) && !v.isEmpty()) {
                        r.maVatTu = NhapVatTuHopDongDao.generateTempCode(activeContract);
                        r.idVatTu = null;
                        r.existingInCatalog = false;
                    }
                });

        // 5. ĐVT
        TableColumn<RowModel, String> colDvt = editableTextCol("ĐVT", 58,
                r -> r.dvt, (r, v) -> r.dvt = v);

        // 6. Định mức
        TableColumn<RowModel, String> colDm = editableNumCol("Định mức", 76,
                r -> fmtNum(r.dinhMuc), (r, bd) -> r.dinhMuc = (bd != null && bd.compareTo(BigDecimal.ZERO) > 0) ? bd : BigDecimal.ONE);

        // 7. SL Lãnh HĐ (tự động tính)
        TableColumn<RowModel, String> colLanhHd = new TableColumn<>("SL Lãnh HĐ");
        colLanhHd.setPrefWidth(96);
        colLanhHd.setEditable(false);
        colLanhHd.setCellValueFactory(c -> new SimpleStringProperty(formatLanhHd(c.getValue())));
        colLanhHd.setCellFactory(c -> new TableCell<>() {
            { getStyleClass().add("num-cell"); }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : item);
                setStyle(empty ? "" : "-fx-font-weight: bold; -fx-text-fill: #0369a1;");
            }
        });

        // 8. Tồn / Rà kiểm
        TableColumn<RowModel, String> colTonRk = editableNumCol("Tồn/Rà kiểm", 84,
                r -> fmtNum(r.tonRaKiem), (r, bd) -> r.tonRaKiem = bd != null ? bd : BigDecimal.ZERO);

        // 9-14. Đợt 1, 2, 3
        TableColumn<RowModel, String> colD1N = editableTextCol("Đợt 1 Ngày", 84, r -> r.dot1Ngay, (r, v) -> r.dot1Ngay = v);
        TableColumn<RowModel, String> colD1S = editableNumCol("Đợt 1 SL", 74, r -> fmtNum(r.dot1SoLuong), (r, bd) -> r.dot1SoLuong = bd);
        TableColumn<RowModel, String> colD2N = editableTextCol("Đợt 2 Ngày", 84, r -> r.dot2Ngay, (r, v) -> r.dot2Ngay = v);
        TableColumn<RowModel, String> colD2S = editableNumCol("Đợt 2 SL", 74, r -> fmtNum(r.dot2SoLuong), (r, bd) -> r.dot2SoLuong = bd);
        TableColumn<RowModel, String> colD3N = editableTextCol("Đợt 3 Ngày", 84, r -> r.dot3Ngay, (r, v) -> r.dot3Ngay = v);
        TableColumn<RowModel, String> colD3S = editableNumCol("Đợt 3 SL", 74, r -> fmtNum(r.dot3SoLuong), (r, bd) -> r.dot3SoLuong = bd);

        // 15. Ghi chú
        TableColumn<RowModel, String> colGhiChu = editableTextCol("Ghi chú", 155, r -> r.ghiChu, (r, v) -> r.ghiChu = v);

        // 16. Nút sửa & xóa nhanh từng dòng
        TableColumn<RowModel, Void> colDel = new TableColumn<>("Sửa / Xóa");
        colDel.setPrefWidth(78);
        colDel.setSortable(false);
        colDel.setCellFactory(c -> new TableCell<>() {
            private final Button btnEdit = new Button("✎");
            private final Button btnDel = new Button("✕");
            private final HBox box = new HBox(4, btnEdit, btnDel);
            {
                getStyleClass().add("center-cell");
                box.setAlignment(Pos.CENTER);
                btnEdit.setTooltip(new Tooltip("Sửa / đổi mã vật tư dòng này"));
                btnEdit.setStyle("-fx-background-color: transparent; -fx-text-fill: #0284c7; "
                        + "-fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 1 6;");
                btnEdit.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < rows.size()) {
                        startEditingRow(rows.get(idx));
                    }
                });

                btnDel.setTooltip(new Tooltip("Gỡ dòng vật tư này khỏi hợp đồng"));
                btnDel.setStyle("-fx-background-color: transparent; -fx-text-fill: #dc2626; "
                        + "-fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 1 6;");
                btnDel.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < rows.size()) {
                        removeRowAt(idx);
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().addAll(
                colStt, colTag, colMa, colTen, colDvt, colDm, colLanhHd, colTonRk,
                colD1N, colD1S, colD2N, colD2S, colD3N, colD3S, colGhiChu, colDel
        );

        VBox box = new VBox(table);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.setPadding(new Insets(6));
        box.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return box;
    }

    private TableColumn<RowModel, String> editableTextCol(
            String title, double width,
            java.util.function.Function<RowModel, String> getter,
            java.util.function.BiConsumer<RowModel, String> setter
    ) {
        TableColumn<RowModel, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new SimpleStringProperty(safe(getter.apply(c.getValue()))));
        col.setCellFactory(TextFieldTableCell.forTableColumn());
        col.setOnEditCommit(ev -> {
            setter.accept(ev.getRowValue(), safe(ev.getNewValue()));
            ev.getRowValue().modified = true;
            table.refresh();
            updateSummary();
        });
        return col;
    }

    private TableColumn<RowModel, String> editableNumCol(
            String title, double width,
            java.util.function.Function<RowModel, String> getter,
            java.util.function.BiConsumer<RowModel, BigDecimal> setter
    ) {
        TableColumn<RowModel, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new SimpleStringProperty(safe(getter.apply(c.getValue()))));
        col.setCellFactory(c -> {
            TextFieldTableCell<RowModel, String> cell = new TextFieldTableCell<>(new javafx.util.converter.DefaultStringConverter());
            cell.getStyleClass().add("num-cell");
            return cell;
        });
        col.setOnEditCommit(ev -> {
            setter.accept(ev.getRowValue(), parseDecimal(ev.getNewValue()));
            ev.getRowValue().modified = true;
            table.refresh();
            updateSummary();
        });
        return col;
    }

    // ==================== 4. FOOTER ====================

    private HBox buildFooterBar() {
        lblStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        lblRowSummary.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        btnSave.setMinWidth(Region.USE_PREF_SIZE);
        btnSave.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 8 18; -fx-cursor: hand;");
        btnClose.setMinWidth(Region.USE_PREF_SIZE);
        btnClose.setStyle("-fx-font-size: 13px; -fx-padding: 8 16; -fx-cursor: hand;");

        HBox bar = new HBox(12, lblStatus, spacer, lblRowSummary, btnSave, btnClose);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 12, 8, 12));
        bar.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return bar;
    }

    // ==================== 5. POPUP GỢI Ý HỢP ĐỒNG & VẬT TƯ ====================

    private void setupPopups() {
        // Popup gợi ý Hợp đồng
        lvContractSuggest.setPrefWidth(820);
        lvContractSuggest.setPrefHeight(300);
        lvContractSuggest.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ContractOption item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("");
                } else {
                    Label lblHd = new Label(safe(item.hopDong()));
                    lblHd.setMinWidth(115);
                    lblHd.setStyle("-fx-font-weight: bold; -fx-text-fill: #0369a1; -fx-font-size: 13px;");

                    StringBuilder detail = new StringBuilder();
                    if (!safe(item.tenHang()).isEmpty()) detail.append(safe(item.tenHang()));
                    if (!safe(item.size()).isEmpty()) detail.append(" • ").append(safe(item.size()));
                    if (!safe(item.quiCach()).isEmpty()) detail.append(" • ").append(safe(item.quiCach()));
                    if (!safe(item.khachHang()).isEmpty()) detail.append(" — ").append(safe(item.khachHang()));

                    Label lblDetail = new Label(detail.toString());
                    lblDetail.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12.5px;");
                    HBox.setHgrow(lblDetail, Priority.ALWAYS);

                    Label lblTlsx = new Label("TLSX: " + QTY_FMT.format(item.tlsx()));
                    lblTlsx.setMinWidth(Region.USE_PREF_SIZE);
                    lblTlsx.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; "
                            + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");

                    HBox rowBox = new HBox(8, lblHd);
                    if (!safe(item.hieuBaoBi()).isEmpty()) {
                        Label lblBrand = new Label("Nhãn: " + safe(item.hieuBaoBi()));
                        lblBrand.setMinWidth(Region.USE_PREF_SIZE);
                        lblBrand.setStyle("-fx-background-color: #f3e8ff; -fx-text-fill: #6b21a8; "
                                + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");
                        rowBox.getChildren().add(lblBrand);
                    }
                    rowBox.getChildren().addAll(lblDetail, lblTlsx);
                    rowBox.setAlignment(Pos.CENTER_LEFT);

                    if ("da_hoan_thanh".equals(item.trangThai())) {
                        Label st = new Label("Hoàn thành");
                        st.setMinWidth(Region.USE_PREF_SIZE);
                        st.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #15803d; "
                                + "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 8;");
                        rowBox.getChildren().add(st);
                    } else if ("tam_ngung".equals(item.trangThai())) {
                        Label st = new Label("Tạm ngưng");
                        st.setMinWidth(Region.USE_PREF_SIZE);
                        st.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #b45309; "
                                + "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 8;");
                        rowBox.getChildren().add(st);
                    }

                    setText(null);
                    setGraphic(rowBox);
                    setStyle("-fx-padding: 5 10;");
                }
            }
        });
        contractPopup.setAutoHide(true);
        contractPopup.getContent().add(wrapPopupList(lvContractSuggest));

        // Popup gợi ý Vật tư (có sẵn trong danh_muc_vat_tu)
        lvVtSuggest.setPrefWidth(780);
        lvVtSuggest.setPrefHeight(310);
        lvVtSuggest.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(VatTu item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("");
                } else {
                    String ma = safe(item.getMaVT());
                    String ten = safe(item.getTenVT());
                    String dvt = safe(item.getDvt());
                    boolean thung = isThungMaterial(ma, ten);

                    Label lblMa = new Label(ma);
                    lblMa.setStyle("-fx-font-weight: bold; -fx-text-fill: " + (thung ? "#c2410c;" : "#0369a1;")
                            + " -fx-min-width: 140;");

                    Label lblDvt = new Label("[" + (dvt.isEmpty() ? "-" : dvt) + "]");
                    lblDvt.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-min-width: 48;");

                    Label lblTen = new Label(ten);
                    lblTen.setStyle("-fx-text-fill: #0f172a;");
                    HBox.setHgrow(lblTen, Priority.ALWAYS);

                    HBox rowBox = new HBox(8, lblMa, lblDvt, lblTen);
                    rowBox.setAlignment(Pos.CENTER_LEFT);
                    if (thung) {
                        Label tag = new Label("THÙNG");
                        tag.setStyle("-fx-background-color: #fdba74; -fx-text-fill: #7c2d12; "
                                + "-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-padding: 1 5; -fx-background-radius: 4;");
                        rowBox.getChildren().add(tag);
                    }
                    setText(null);
                    setGraphic(rowBox);
                    setStyle("-fx-padding: 4 8;");
                }
            }
        });
        vtPopup.setAutoHide(true);
        vtPopup.getContent().add(wrapPopupList(lvVtSuggest));
    }

    private VBox wrapPopupList(ListView<?> listView) {
        VBox box = new VBox(listView);
        box.setStyle("-fx-background-color: #ffffff; -fx-border-color: #0284c7; -fx-border-width: 1; "
                + "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.18), 10, 0, 0, 3);");
        return box;
    }

    // ==================== 6. GẮN SỰ KIỆN & PHÍM TẮT EXCEL ====================

    private void bindEvents(VBox root) {
        rows.addListener((ListChangeListener<RowModel>) c -> updateSummary());

        // --- Chọn Hợp đồng ---
        txtContractSearch.textProperty().addListener((obs, oldV, newV) -> {
            if (!suppressContractPopup && txtContractSearch.isFocused()) {
                showContractSuggestions(newV);
            }
        });
        txtContractSearch.setOnMouseClicked(e -> {
            if (!allContracts.isEmpty()) {
                boolean showingSelected = activeContract != null
                        && txtContractSearch.getText().equals(activeContract.displayLabel());
                if (showingSelected) {
                    txtContractSearch.selectAll();
                }
                showContractSuggestions(showingSelected ? "" : txtContractSearch.getText());
            }
        });
        btnClearContract.setOnAction(e -> {
            suppressContractPopup = true;
            try {
                txtContractSearch.clear();
            } finally {
                suppressContractPopup = false;
            }
            txtContractSearch.requestFocus();
            showContractSuggestions("");
        });
        txtContractSearch.focusedProperty().addListener((obs, wasF, isF) -> {
            if (isF && !suppressContractPopup && activeContract == null && !allContracts.isEmpty()) {
                showContractSuggestions(txtContractSearch.getText());
            }
        });
        btnShowContracts.setOnAction(e -> {
            if (contractPopup.isShowing()) {
                contractPopup.hide();
            } else {
                showContractSuggestions("");
                txtContractSearch.requestFocus();
            }
        });
        txtContractSearch.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode() == KeyCode.DOWN) {
                if (!contractPopup.isShowing()) {
                    showContractSuggestions(txtContractSearch.getText());
                }
                moveListSelection(lvContractSuggest, 1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.UP && contractPopup.isShowing()) {
                moveListSelection(lvContractSuggest, -1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.ENTER && contractPopup.isShowing()) {
                ContractOption sel = lvContractSuggest.getSelectionModel().getSelectedItem();
                if (sel == null && !lvContractSuggest.getItems().isEmpty()) {
                    sel = lvContractSuggest.getItems().get(0);
                }
                if (sel != null) {
                    selectContract(sel);
                    contractPopup.hide();
                    ev.consume();
                }
            } else if (ev.getCode() == KeyCode.ESCAPE && contractPopup.isShowing()) {
                contractPopup.hide();
                ev.consume();
            }
        });
        lvContractSuggest.setOnMouseClicked(e -> {
            ContractOption sel = lvContractSuggest.getSelectionModel().getSelectedItem();
            if (sel != null) {
                selectContract(sel);
                contractPopup.hide();
            }
        });

        // --- Gợi ý Vật tư theo Mã & Tên ---
        txtMaVt.textProperty().addListener((obs, oldV, newV) -> {
            updateMatchBadge(newV);
            if (!suppressVtPopup && txtMaVt.isFocused()) {
                vtPopupAnchor = txtMaVt;
                showVatTuSuggestions(newV);
            }
        });
        txtTenVt.textProperty().addListener((obs, oldV, newV) -> {
            updateMatchBadge(txtMaVt.getText());
            if (!suppressVtPopup && txtTenVt.isFocused() && NhapVatTuHopDongDao.isMissingCode(txtMaVt.getText())) {
                vtPopupAnchor = txtTenVt;
                showVatTuSuggestions(newV);
            }
        });

        bindVtPopupNavigation(txtMaVt, true);
        bindVtPopupNavigation(txtTenVt, false);

        lvVtSuggest.setOnMouseClicked(e -> {
            VatTu sel = lvVtSuggest.getSelectionModel().getSelectedItem();
            if (sel != null) {
                applyVatTuSuggestion(sel);
            }
        });

        // Khi rời ô Mã vật tư: tự khớp mã có sẵn nếu người dùng gõ đúng hoàn toàn
        txtMaVt.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
            if (wasFocused && !isNowFocused) {
                autoFillIfExactCode(txtMaVt.getText());
            }
        });

        // Chuỗi phím Enter cực nhanh giống Excel: ĐVT -> ĐM -> Tồn RK -> Đợt 1 Ngày -> Đợt 1 SL -> Ghi chú -> THÊM DÒNG!
        cbDvt.getEditor().setOnAction(e -> focusAndSelect(txtDinhMuc));
        txtDinhMuc.setOnAction(e -> addQuickEntryRow());
        txtTonRk.setOnAction(e -> addQuickEntryRow());
        txtDot1Ngay.setOnAction(e -> focusAndSelect(txtDot1Sl));
        txtDot1Sl.setOnAction(e -> addQuickEntryRow());
        txtGhiChu.setOnAction(e -> addQuickEntryRow());
        btnQuickAdd.setOnAction(e -> addQuickEntryRow());

        // Nút công cụ
        btnCancelEdit.setOnAction(e -> cancelEditMode());
        btnSuggestBom.setOnAction(e -> loadSuggestedBomForActiveContract());
        btnPasteExcel.setOnAction(e -> pasteFromExcelClipboard());
        btnEditSelected.setOnAction(e -> {
            RowModel sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                lblStatus.setText("⚠ Chọn 1 dòng trong bảng rồi bấm '✎ Sửa dòng chọn' (hoặc bấm nút ✎ ở cuối dòng).");
            } else {
                startEditingRow(sel);
            }
        });
        btnSwapCode.setOnAction(e -> openSwapDialog());
        btnAddBlank.setOnAction(e -> addBlankRowAndEdit());
        btnDeleteSelected.setOnAction(e -> deleteSelectedRows());
        btnSave.setOnAction(e -> saveAll());
        btnClose.setOnAction(e -> closeDialog());

        // Phím tắt toàn cửa sổ: Ctrl+S lưu, F2 thêm dòng trống, Esc hủy sửa, Ctrl+V dán Excel
        root.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN).match(ev)) {
                ev.consume();
                saveAll();
            } else if (ev.getCode() == KeyCode.F2) {
                ev.consume();
                addBlankRowAndEdit();
            } else if (ev.getCode() == KeyCode.ESCAPE && editingRow != null && !vtPopup.isShowing() && !contractPopup.isShowing()) {
                ev.consume();
                cancelEditMode();
            } else if (new KeyCodeCombination(KeyCode.V, KeyCombination.CONTROL_DOWN).match(ev)) {
                if (table.isFocused() || !(getDialogPane().getScene().getFocusOwner() instanceof TextField)) {
                    ev.consume();
                    pasteFromExcelClipboard();
                }
            } else if (ev.getCode() == KeyCode.DELETE && table.isFocused() && table.getEditingCell() == null) {
                ev.consume();
                deleteSelectedRows();
            }
        });
    }

    private void bindVtPopupNavigation(TextField field, boolean isCodeField) {
        field.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode() == KeyCode.DOWN) {
                if (!vtPopup.isShowing()) {
                    vtPopupAnchor = field;
                    showVatTuSuggestions(field.getText());
                }
                moveListSelection(lvVtSuggest, 1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.UP && vtPopup.isShowing()) {
                moveListSelection(lvVtSuggest, -1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.ESCAPE && vtPopup.isShowing()) {
                vtPopup.hide();
                ev.consume();
            } else if (ev.getCode() == KeyCode.ENTER) {
                if (vtPopup.isShowing()) {
                    VatTu sel = lvVtSuggest.getSelectionModel().getSelectedItem();
                    if (sel != null) {
                        applyVatTuSuggestion(sel);
                        ev.consume();
                        return;
                    }
                }
                if (isCodeField) {
                    if (autoFillIfExactCode(txtMaVt.getText())) {
                        focusAndSelect(txtDinhMuc);
                    } else {
                        // Dù có gõ mã mới hay để trống (tạo mã tạm) đều nhảy sang Tên vật tư
                        focusAndSelect(txtTenVt);
                    }
                    ev.consume();
                } else {
                    focusAndSelect(txtDinhMuc);
                    ev.consume();
                }
            } else if (ev.getCode() == KeyCode.TAB && vtPopup.isShowing()) {
                VatTu sel = lvVtSuggest.getSelectionModel().getSelectedItem();
                if (sel != null) {
                    applyVatTuSuggestion(sel);
                    ev.consume();
                } else {
                    vtPopup.hide();
                }
            }
        });
    }

    private void moveListSelection(ListView<?> lv, int delta) {
        int size = lv.getItems().size();
        if (size == 0) return;
        int cur = lv.getSelectionModel().getSelectedIndex();
        int next = (cur < 0) ? 0 : Math.max(0, Math.min(size - 1, cur + delta));
        lv.getSelectionModel().select(next);
        lv.scrollTo(next);
    }

    // ==================== 7. LOGIC GỢI Ý & TẢI DỮ LIỆU ====================

    private void loadInitialCatalogs() {
        setBusy(true, "Đang tải danh sách hợp đồng & danh mục vật tư...");
        Task<InitPayload> task = new Task<>() {
            @Override
            protected InitPayload call() {
                List<ContractOption> contracts = dao.findAllContracts();
                List<VatTu> vatTus = dao.findAllVatTu();
                Map<Long, BigDecimal> dmMap = dao.findDefaultDinhMucByVatTu();
                Map<String, BigDecimal> peMap = fullDao.findQuyDoiBocPeMap();
                return new InitPayload(contracts, vatTus, dmMap, peMap);
            }
        };
        task.setOnSucceeded(e -> {
            InitPayload p = task.getValue();
            this.allContracts = p.contracts();
            this.allVatTu = p.vatTus();
            this.defaultDinhMucByVt = p.defaultDm();
            this.quyDoiPeMap = p.peMap();

            vatTuByCodeUpper.clear();
            for (VatTu v : allVatTu) {
                String code = safe(v.getMaVT());
                if (!code.isEmpty()) {
                    vatTuByCodeUpper.putIfAbsent(code.toUpperCase(Locale.ROOT), v);
                }
            }

            setBusy(false, "Đã nạp " + allContracts.size() + " hợp đồng & " + allVatTu.size() + " mã vật tư gợi ý.");

            if (initialIdDonHang != null && initialIdDonHang > 0) {
                allContracts.stream()
                        .filter(c -> c.idDonHang() == initialIdDonHang)
                        .findFirst()
                        .ifPresent(this::selectContract);
            } else {
                Platform.runLater(() -> {
                    txtContractSearch.requestFocus();
                    showContractSuggestions("");
                });
            }
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            setBusy(false, "Lỗi tải danh mục: " + (ex != null ? ex.getMessage() : "Không xác định"));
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
            int limit = Math.min(35, allContracts.size());
            for (int i = 0; i < limit; i++) {
                matches.add(allContracts.get(i));
            }
        } else {
            String[] tokens = q.split("\\s+");
            record ScoredContract(ContractOption c, int score) {}
            List<ScoredContract> scored = new ArrayList<>();
            for (ContractOption c : allContracts) {
                String blob = (c.displayLabel() + " " + safe(c.hieuBaoBi())).toLowerCase(Locale.ROOT);
                boolean ok = true;
                for (String tk : tokens) {
                    if (!blob.contains(tk)) {
                        ok = false;
                        break;
                    }
                }
                if (!ok) continue;
                String hdLower = safe(c.hopDong()).toLowerCase(Locale.ROOT);
                int score = hdLower.equals(q) ? 0
                        : hdLower.startsWith(q) ? 1
                        : hdLower.contains(q) ? 2 : 3;
                scored.add(new ScoredContract(c, score));
            }
            scored.sort(Comparator.comparingInt(ScoredContract::score));
            int limit = Math.min(35, scored.size());
            for (int i = 0; i < limit; i++) {
                matches.add(scored.get(i).c());
            }
        }
        if (matches.isEmpty()) {
            contractPopup.hide();
            return;
        }
        lvContractSuggest.getItems().setAll(matches);
        lvContractSuggest.getSelectionModel().selectFirst();
        lvContractSuggest.setPrefWidth(Math.max(780, txtContractSearch.getWidth()));
        showPopupBelow(contractPopup, txtContractSearch);
    }

    private void selectContract(ContractOption contract) {
        cancelEditMode();
        this.activeContract = contract;
        this.removedVatTuIds.clear();

        suppressContractPopup = true;
        try {
            txtContractSearch.setText(contract.displayLabel());
        } finally {
            suppressContractPopup = false;
        }

        lblContractMeta.setText(
                "HĐ: " + safe(contract.hopDong())
                        + "   |   Tên hàng: " + safe(contract.tenHang())
                        + "   |   Size: " + safe(contract.size())
                        + "   |   Qui cách: " + safe(contract.quiCach())
                        + "   |   Hiệu BB: " + safe(contract.hieuBaoBi())
                        + "   |   Khách: " + safe(contract.khachHang())
                        + "   |   TLSX: " + QTY_FMT.format(contract.tlsx()) + " thùng"
        );

        setBusy(true, "Đang tải vật tư hiện có của hợp đồng " + safe(contract.hopDong()) + "...");
        Task<List<AllocationLine>> task = new Task<>() {
            @Override
            protected List<AllocationLine> call() {
                return dao.findAllocationsByContract(contract.idDonHang());
            }
        };
        task.setOnSucceeded(e -> {
            rows.clear();
            for (AllocationLine a : task.getValue()) {
                rows.add(RowModel.fromLine(a));
            }
            setBusy(false, "Đã nạp " + rows.size() + " vật tư của HĐ " + safe(contract.hopDong()) + ". Gõ mã vật tư để thêm nhanh!");
            updateSummary();
            Platform.runLater(txtMaVt::requestFocus);
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            setBusy(false, "Lỗi tải vật tư HĐ: " + (ex != null ? ex.getMessage() : "Không xác định"));
        });
        executor.submit(task);
    }

    private void showVatTuSuggestions(String rawQuery) {
        String q = safe(rawQuery).toLowerCase(Locale.ROOT);
        if (q.isEmpty() || allVatTu.isEmpty()) {
            vtPopup.hide();
            return;
        }
        String qUpper = q.toUpperCase(Locale.ROOT);
        List<ScoredVatTu> scored = new ArrayList<>();
        for (VatTu v : allVatTu) {
            String ma = safe(v.getMaVT());
            String maUpper = ma.toUpperCase(Locale.ROOT);
            String tenLower = safe(v.getTenVT()).toLowerCase(Locale.ROOT);

            int score = -1;
            if (maUpper.equals(qUpper)) {
                score = 0;
            } else if (maUpper.startsWith(qUpper)) {
                score = 1;
            } else if (maUpper.contains(qUpper)) {
                score = 2;
            } else if (tenLower.startsWith(q)) {
                score = 3;
            } else if (tenLower.contains(q)) {
                score = 4;
            }
            if (score >= 0) {
                // Ưu tiên mã chính thức lên trên các mã tạm TMP_
                if (NhapVatTuHopDongDao.isTempCode(ma)) {
                    score += 10;
                }
                scored.add(new ScoredVatTu(v, score));
            }
        }
        if (scored.isEmpty()) {
            vtPopup.hide();
            return;
        }
        scored.sort(Comparator.comparingInt(ScoredVatTu::score)
                .thenComparing(s -> safe(s.vt().getMaVT())));
        int limit = Math.min(18, scored.size());
        List<VatTu> top = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            top.add(scored.get(i).vt());
        }
        lvVtSuggest.getItems().setAll(top);
        lvVtSuggest.getSelectionModel().selectFirst();
        showPopupBelow(vtPopup, vtPopupAnchor != null ? vtPopupAnchor : txtMaVt);
    }

    private void applyVatTuSuggestion(VatTu vt) {
        vtPopup.hide();
        suppressVtPopup = true;
        try {
            txtMaVt.setText(safe(vt.getMaVT()));
            txtTenVt.setText(safe(vt.getTenVT()));
            String dvt = safe(vt.getDvt());
            cbDvt.setValue(dvt.isEmpty() ? "cái" : dvt);
            BigDecimal suggestedDm = vt.getIdVatTu() != null
                    ? defaultDinhMucByVt.getOrDefault(vt.getIdVatTu(), BigDecimal.ONE)
                    : BigDecimal.ONE;
            txtDinhMuc.setText(fmtNum(suggestedDm));
        } finally {
            suppressVtPopup = false;
        }
        updateMatchBadge(txtMaVt.getText());
        focusAndSelect(txtDinhMuc);
    }

    private boolean autoFillIfExactCode(String rawCode) {
        String code = safe(rawCode);
        if (code.isEmpty()) return false;
        VatTu matched = vatTuByCodeUpper.get(code.toUpperCase(Locale.ROOT));
        if (matched == null) return false;
        suppressVtPopup = true;
        try {
            txtMaVt.setText(safe(matched.getMaVT()));
            if (safe(txtTenVt.getText()).isEmpty()) {
                txtTenVt.setText(safe(matched.getTenVT()));
            }
            String dvt = safe(matched.getDvt());
            if (!dvt.isEmpty()) {
                cbDvt.setValue(dvt);
            }
            if (matched.getIdVatTu() != null && "1".equals(safe(txtDinhMuc.getText()))) {
                BigDecimal dm = defaultDinhMucByVt.get(matched.getIdVatTu());
                if (dm != null) {
                    txtDinhMuc.setText(fmtNum(dm));
                }
            }
        } finally {
            suppressVtPopup = false;
        }
        updateMatchBadge(txtMaVt.getText());
        return true;
    }

    private void updateMatchBadge(String rawCode) {
        String code = safe(rawCode);
        if (NhapVatTuHopDongDao.isMissingCode(code)) {
            if (!safe(txtTenVt.getText()).isEmpty()) {
                lblMatchBadge.setText("✦ Chưa có mã — sẽ tự tạo mã tạm (TMP_...) khi thêm");
                lblMatchBadge.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #b45309;");
            } else {
                lblMatchBadge.setText("Gõ mã/tên để tìm có sẵn — hoặc để trống mã để tự tạo mã tạm");
                lblMatchBadge.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
            }
            return;
        }
        VatTu matched = vatTuByCodeUpper.get(code.toUpperCase(Locale.ROOT));
        if (matched != null) {
            boolean alreadyInContract = rows.stream()
                    .anyMatch(r -> r != editingRow && safe(r.maVatTu).equalsIgnoreCase(code));
            if (alreadyInContract) {
                lblMatchBadge.setText("⚠ Mã này đã có trong hợp đồng (nhấn Enter sẽ cập nhật dòng hiện có)");
                lblMatchBadge.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #d97706;");
            } else {
                lblMatchBadge.setText("✓ Đã có sẵn trong Danh mục VT [" + safe(matched.getDvt()) + "]");
                lblMatchBadge.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #059669;");
            }
        } else {
            lblMatchBadge.setText("✦ Mã mới — sẽ tự thêm vào Danh mục Vật tư khi lưu");
            lblMatchBadge.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #ea580c;");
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

    // ==================== 8. THÊM / NẠP ĐỊNH MỨC / DÁN EXCEL / XÓA ====================

    private void addQuickEntryRow() {
        if (activeContract == null) {
            lblStatus.setText("⚠ Vui lòng chọn Hợp đồng ở mục 1 trước khi nhập vật tư.");
            txtContractSearch.requestFocus();
            return;
        }

        autoFillIfExactCode(txtMaVt.getText());
        String ma = safe(txtMaVt.getText());
        String tenInput = safe(txtTenVt.getText());
        boolean generatedTemp = false;
        if (NhapVatTuHopDongDao.isMissingCode(ma)) {
            if (tenInput.isEmpty()) {
                lblStatus.setText("⚠ Vui lòng nhập Mã vật tư hoặc Tên vật tư (để tự tạo mã tạm).");
                txtTenVt.requestFocus();
                return;
            }
            ma = NhapVatTuHopDongDao.generateTempCode(activeContract);
            generatedTemp = true;
        }

        VatTu catalogMatch = vatTuByCodeUpper.get(ma.toUpperCase(Locale.ROOT));
        String ten = tenInput;
        if (ten.isEmpty()) {
            ten = catalogMatch != null ? safe(catalogMatch.getTenVT()) : ma;
        }
        String dvt = safe(cbDvt.getEditor().getText());
        if (dvt.isEmpty()) {
            dvt = catalogMatch != null && !safe(catalogMatch.getDvt()).isEmpty() ? safe(catalogMatch.getDvt()) : "cái";
        }

        BigDecimal dm = parseDecimal(txtDinhMuc.getText());
        if (dm == null || dm.compareTo(BigDecimal.ZERO) <= 0) {
            dm = BigDecimal.ONE;
        }
        BigDecimal tonRk = parseDecimal(txtTonRk.getText());
        if (tonRk == null) tonRk = BigDecimal.ZERO;
        String d1Ngay = safe(txtDot1Ngay.getText());
        BigDecimal d1Sl = parseDecimal(txtDot1Sl.getText());
        String ghiChu = safe(txtGhiChu.getText());

        // Chế độ ĐANG SỬA 1 dòng (cho phép đổi Mã VT, Tên VT, ĐVT, ĐM, Tồn RK, Đợt 1, Ghi chú)
        if (editingRow != null) {
            for (RowModel other : rows) {
                if (other != editingRow && safe(other.maVatTu).equalsIgnoreCase(ma)) {
                    lblStatus.setText("⚠ Mã vật tư [" + ma + "] đã có ở dòng khác trong hợp đồng này.");
                    return;
                }
            }
            editingRow.idVatTu = catalogMatch != null ? catalogMatch.getIdVatTu() : null;
            editingRow.maVatTu = catalogMatch != null ? safe(catalogMatch.getMaVT()) : ma;
            editingRow.tenVatTu = ten;
            editingRow.dvt = dvt;
            editingRow.dinhMuc = dm;
            editingRow.tonRaKiem = tonRk;
            editingRow.dot1Ngay = d1Ngay;
            editingRow.dot1SoLuong = d1Sl;
            editingRow.ghiChu = ghiChu;
            editingRow.existingInCatalog = catalogMatch != null;
            editingRow.modified = true;

            int idx = rows.indexOf(editingRow);
            table.refresh();
            if (idx >= 0) {
                table.getSelectionModel().clearAndSelect(idx);
                table.scrollTo(idx);
            }
            String updatedCode = editingRow.maVatTu;
            cancelEditMode();
            lblStatus.setText("✓ Đã cập nhật dòng [" + updatedCode + "]. Bấm '💾 Lưu vật tư cho HĐ (Ctrl+S)' để lưu xuống CSDL.");
            updateSummary();
            return;
        }

        // Nếu mã đã có trong bảng -> cập nhật luôn dòng đó thay vì tạo trùng
        for (int i = 0; i < rows.size(); i++) {
            RowModel existing = rows.get(i);
            if (safe(existing.maVatTu).equalsIgnoreCase(ma)) {
                existing.tenVatTu = ten;
                existing.dvt = dvt;
                existing.dinhMuc = dm;
                existing.tonRaKiem = tonRk;
                if (!d1Ngay.isEmpty()) existing.dot1Ngay = d1Ngay;
                if (d1Sl != null) existing.dot1SoLuong = d1Sl;
                if (!ghiChu.isEmpty()) existing.ghiChu = ghiChu;
                existing.modified = true;
                table.refresh();
                table.getSelectionModel().clearAndSelect(i);
                table.scrollTo(i);
                lblStatus.setText("Đã cập nhật dòng có sẵn [" + ma + "] trong hợp đồng.");
                clearQuickEntryAndFocusMa();
                return;
            }
        }

        RowModel row = new RowModel();
        row.idVatTu = catalogMatch != null ? catalogMatch.getIdVatTu() : null;
        row.maVatTu = catalogMatch != null ? safe(catalogMatch.getMaVT()) : ma;
        row.tenVatTu = ten;
        row.dvt = dvt;
        row.dinhMuc = dm;
        row.tonRaKiem = tonRk;
        row.dot1Ngay = d1Ngay;
        row.dot1SoLuong = d1Sl;
        row.ghiChu = ghiChu;
        row.existingInContract = false;
        row.existingInCatalog = catalogMatch != null;

        rows.add(row);
        int lastIdx = rows.size() - 1;
        table.getSelectionModel().clearAndSelect(lastIdx);
        table.scrollTo(lastIdx);
        lblStatus.setText(generatedTemp
                ? "✦ Đã tự tạo mã tạm [" + row.maVatTu + "] cho \"" + row.tenVatTu + "\". Tiếp tục nhập hoặc Ctrl+S để lưu!"
                : "Đã thêm [" + row.maVatTu + "] vào danh sách. Tiếp tục gõ mã kế tiếp hoặc nhấn Ctrl+S để lưu!");
        clearQuickEntryAndFocusMa();
    }

    private void openSwapDialog() {
        Long idDh = activeContract != null ? activeContract.idDonHang() : null;
        RowModel sel = table.getSelectionModel().getSelectedItem();
        Long idVt = (sel != null && sel.originalIdVatTu != null) ? sel.originalIdVatTu
                : (sel != null ? sel.idVatTu : null);

        DoiMaVatTuDialog dlg = new DoiMaVatTuDialog(idDh, idVt, actor);
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            dlg.initOwner(getDialogPane().getScene().getWindow());
        }
        dlg.showAndWait().ifPresent(swapped -> {
            if (Boolean.TRUE.equals(swapped)) {
                savedAny = true;
                reloadCatalogCacheAsync();
                if (activeContract != null) {
                    selectContract(activeContract);
                }
            }
        });
    }

    private void startEditingRow(RowModel target) {
        if (target == null) return;
        this.editingRow = target;
        int rowNum = rows.indexOf(target) + 1;

        vtPopup.hide();
        suppressVtPopup = true;
        try {
            txtMaVt.setText(safe(target.maVatTu));
            txtTenVt.setText(safe(target.tenVatTu));
            cbDvt.setValue(safe(target.dvt).isEmpty() ? "cái" : safe(target.dvt));
            txtDinhMuc.setText(fmtNum(target.dinhMuc != null ? target.dinhMuc : BigDecimal.ONE));
            txtTonRk.setText(fmtNum(target.tonRaKiem != null ? target.tonRaKiem : BigDecimal.ZERO));
            txtDot1Ngay.setText(safe(target.dot1Ngay));
            txtDot1Sl.setText(fmtNum(target.dot1SoLuong));
            txtGhiChu.setText(safe(target.ghiChu));
        } finally {
            suppressVtPopup = false;
        }

        lblQuickEntryTitle.setText("✎ ĐANG SỬA DÒNG #" + rowNum + " — Đổi Mã VT / Tên VT / ĐM rồi nhấn Enter để cập nhật (Esc để hủy)");
        lblQuickEntryTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #b45309;");
        if (quickEntryCard != null) {
            quickEntryCard.setStyle("-fx-background-color: #fffbeb; -fx-background-radius: 8; "
                    + "-fx-border-color: #f59e0b; -fx-border-width: 1.5; -fx-border-radius: 8;");
        }
        btnQuickAdd.setText("✓ Cập nhật dòng (Enter)");
        btnQuickAdd.setStyle("-fx-background-color: #d97706; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 7 16; -fx-cursor: hand;");
        btnCancelEdit.setVisible(true);
        btnCancelEdit.setManaged(true);
        updateMatchBadge(txtMaVt.getText());
        lblStatus.setText("✎ Đang sửa dòng #" + rowNum + " [" + safe(target.maVatTu) + "] — bạn có thể đổi mã vật tư mới hoặc sửa số lượng.");
        focusAndSelect(txtMaVt);
    }

    private void cancelEditMode() {
        boolean wasEditing = (this.editingRow != null);
        this.editingRow = null;
        lblQuickEntryTitle.setText("2. NHẬP NHANH VẬT TƯ (GÕ MÃ/TÊN ĐỂ GỢI Ý • ĐỂ TRỐNG MÃ = TỰ TẠO MÃ TẠM TMP_...)");
        lblQuickEntryTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");
        if (quickEntryCard != null) {
            quickEntryCard.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                    + "-fx-border-color: #99f6e4; -fx-border-radius: 8;");
        }
        btnQuickAdd.setText("+ Thêm vào bảng (Enter)");
        btnQuickAdd.setStyle("-fx-background-color: #0284c7; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 7 16; -fx-cursor: hand;");
        btnCancelEdit.setVisible(false);
        btnCancelEdit.setManaged(false);
        if (wasEditing) {
            clearQuickEntryAndFocusMa();
        }
    }

    private void clearQuickEntryAndFocusMa() {
        vtPopup.hide();
        suppressVtPopup = true;
        try {
            txtMaVt.clear();
            txtTenVt.clear();
            cbDvt.setValue("cái");
            txtDinhMuc.setText("1");
            txtTonRk.setText("0");
            txtDot1Ngay.clear();
            txtDot1Sl.clear();
            txtGhiChu.clear();
        } finally {
            suppressVtPopup = false;
        }
        updateMatchBadge("");
        Platform.runLater(txtMaVt::requestFocus);
    }

    private void loadSuggestedBomForActiveContract() {
        if (activeContract == null) {
            lblStatus.setText("⚠ Chọn hợp đồng trước khi nạp định mức.");
            return;
        }
        setBusy(true, "Đang tìm bộ vật tư chuẩn trong dinh_muc_dong_goi...");
        Task<List<AllocationLine>> task = new Task<>() {
            @Override
            protected List<AllocationLine> call() {
                return dao.findSuggestedBom(activeContract.tenHang(), activeContract.quiCach(), activeContract.size());
            }
        };
        task.setOnSucceeded(e -> {
            List<AllocationLine> suggested = task.getValue();
            int added = 0;
            Set<String> existingCodes = new HashSet<>();
            for (RowModel r : rows) {
                existingCodes.add(safe(r.maVatTu).toUpperCase(Locale.ROOT));
            }
            for (AllocationLine line : suggested) {
                String key = safe(line.getMaVatTu()).toUpperCase(Locale.ROOT);
                if (!key.isEmpty() && existingCodes.add(key)) {
                    rows.add(RowModel.fromLine(line));
                    added++;
                }
            }
            setBusy(false, added > 0
                    ? "⚡ Đã nạp " + added + " vật tư chuẩn theo (" + safe(activeContract.tenHang()) + " / " + safe(activeContract.quiCach()) + " / " + safe(activeContract.size()) + ")."
                    : "Không có vật tư định mức chuẩn mới nào để nạp thêm.");
            updateSummary();
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            setBusy(false, "Lỗi nạp định mức: " + (ex != null ? ex.getMessage() : "Không xác định"));
        });
        executor.submit(task);
    }

    private void pasteFromExcelClipboard() {
        if (activeContract == null) {
            lblStatus.setText("⚠ Vui lòng chọn Hợp đồng trước khi dán từ Excel.");
            return;
        }
        Clipboard cb = Clipboard.getSystemClipboard();
        String content = cb.hasString() ? cb.getString() : null;
        if (content == null || content.isBlank()) {
            lblStatus.setText("⚠ Clipboard trống. Hãy copy các dòng vật tư từ Excel rồi bấm Dán (Ctrl+V).");
            return;
        }

        Map<String, RowModel> existingByCode = new LinkedHashMap<>();
        for (RowModel r : rows) {
            String k = safe(r.maVatTu).toUpperCase(Locale.ROOT);
            if (!k.isEmpty()) existingByCode.put(k, r);
        }

        int added = 0;
        int updated = 0;
        int tempCreated = 0;
        String[] rawLines = content.split("\\r?\\n");
        for (String rawLine : rawLines) {
            if (rawLine == null || rawLine.isBlank()) continue;
            String[] cols = rawLine.split("\\t", -1);
            String ma = cols.length > 0 ? safe(cols[0]) : "";
            String tenCol = cols.length > 1 ? safe(cols[1]) : "";
            if ("mã vật tư".equalsIgnoreCase(ma) || "ma_vat_tu".equalsIgnoreCase(ma)
                    || "tên vật tư".equalsIgnoreCase(tenCol)) {
                continue;
            }
            if (NhapVatTuHopDongDao.isMissingCode(ma)) {
                if (tenCol.isEmpty()) {
                    continue;
                }
                ma = NhapVatTuHopDongDao.generateTempCode(activeContract);
                tempCreated++;
            }

            VatTu catalog = vatTuByCodeUpper.get(ma.toUpperCase(Locale.ROOT));
            String ten = !tenCol.isEmpty()
                    ? tenCol
                    : (catalog != null ? safe(catalog.getTenVT()) : ma);
            String dvt = (cols.length > 2 && !safe(cols[2]).isEmpty())
                    ? safe(cols[2])
                    : (catalog != null && !safe(catalog.getDvt()).isEmpty() ? safe(catalog.getDvt()) : "cái");

            BigDecimal dm = (cols.length > 3) ? parseDecimal(cols[3]) : null;
            if (dm == null || dm.compareTo(BigDecimal.ZERO) <= 0) {
                dm = (catalog != null && catalog.getIdVatTu() != null)
                        ? defaultDinhMucByVt.getOrDefault(catalog.getIdVatTu(), BigDecimal.ONE)
                        : BigDecimal.ONE;
            }
            BigDecimal tonRk = (cols.length > 4) ? parseDecimal(cols[4]) : null;
            String d1Ngay = (cols.length > 5) ? safe(cols[5]) : "";
            BigDecimal d1Sl = (cols.length > 6) ? parseDecimal(cols[6]) : null;
            String ghiChu = (cols.length > 7) ? safe(cols[7]) : "";

            String key = ma.toUpperCase(Locale.ROOT);
            RowModel cur = existingByCode.get(key);
            if (cur != null) {
                cur.tenVatTu = ten;
                cur.dvt = dvt;
                cur.dinhMuc = dm;
                if (tonRk != null) cur.tonRaKiem = tonRk;
                if (!d1Ngay.isEmpty()) cur.dot1Ngay = d1Ngay;
                if (d1Sl != null) cur.dot1SoLuong = d1Sl;
                if (!ghiChu.isEmpty()) cur.ghiChu = ghiChu;
                updated++;
            } else {
                RowModel r = new RowModel();
                r.idVatTu = catalog != null ? catalog.getIdVatTu() : null;
                r.maVatTu = catalog != null ? safe(catalog.getMaVT()) : ma;
                r.tenVatTu = ten;
                r.dvt = dvt;
                r.dinhMuc = dm;
                r.tonRaKiem = tonRk != null ? tonRk : BigDecimal.ZERO;
                r.dot1Ngay = d1Ngay;
                r.dot1SoLuong = d1Sl;
                r.ghiChu = ghiChu;
                r.existingInContract = false;
                r.existingInCatalog = catalog != null;
                rows.add(r);
                existingByCode.put(key, r);
                added++;
            }
        }
        table.refresh();
        updateSummary();
        lblStatus.setText("📋 Đã dán từ Excel: thêm mới " + added + " dòng"
                + (tempCreated > 0 ? " (" + tempCreated + " mã tạm)" : "")
                + ", cập nhật " + updated + " dòng.");
    }

    private void addBlankRowAndEdit() {
        if (activeContract == null) {
            lblStatus.setText("⚠ Chọn hợp đồng trước khi thêm dòng.");
            return;
        }
        RowModel r = new RowModel();
        r.dvt = "cái";
        r.dinhMuc = BigDecimal.ONE;
        r.tonRaKiem = BigDecimal.ZERO;
        rows.add(r);
        int idx = rows.size() - 1;
        table.getSelectionModel().clearAndSelect(idx);
        table.scrollTo(idx);
        Platform.runLater(() -> table.edit(idx, table.getColumns().get(2)));
    }

    private void deleteSelectedRows() {
        List<RowModel> selected = new ArrayList<>(table.getSelectionModel().getSelectedItems());
        if (selected.isEmpty()) return;
        for (RowModel r : selected) {
            if (r == editingRow) cancelEditMode();
            Long origId = r.originalIdVatTu != null ? r.originalIdVatTu : (r.existingInContract ? r.idVatTu : null);
            if (origId != null && origId > 0) {
                removedVatTuIds.add(origId);
            }
            rows.remove(r);
        }
        updateSummary();
        lblStatus.setText("Đã gỡ " + selected.size() + " dòng (bấm Lưu để cập nhật xuống CSDL).");
    }

    private void removeRowAt(int idx) {
        RowModel r = rows.remove(idx);
        if (r != null) {
            if (r == editingRow) cancelEditMode();
            Long origId = r.originalIdVatTu != null ? r.originalIdVatTu : (r.existingInContract ? r.idVatTu : null);
            if (origId != null && origId > 0) {
                removedVatTuIds.add(origId);
            }
        }
        updateSummary();
    }

    // ==================== 9. LƯU XUỐNG CSDL ====================

    private void saveAll() {
        if (activeContract == null) {
            lblStatus.setText("⚠ Vui lòng chọn Hợp đồng trước khi lưu.");
            return;
        }

        List<AllocationLine> payload = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();
        Set<Long> replacedOriginalIds = new HashSet<>();
        for (RowModel r : rows) {
            String ma = safe(r.maVatTu);
            String ten = safe(r.tenVatTu);
            if (NhapVatTuHopDongDao.isMissingCode(ma)) {
                if (ten.isEmpty()) continue;
                ma = NhapVatTuHopDongDao.generateTempCode(activeContract);
                r.maVatTu = ma;
                r.idVatTu = null;
                r.existingInCatalog = false;
            }
            String key = ma.toUpperCase(Locale.ROOT);
            if (!seenCodes.add(key)) {
                lblStatus.setText("⚠ Có mã vật tư bị trùng trong danh sách: " + ma);
                return;
            }
            if (r.originalIdVatTu != null && !r.originalIdVatTu.equals(r.idVatTu)) {
                replacedOriginalIds.add(r.originalIdVatTu);
            }
            payload.add(r.toLine());
        }

        Set<Long> removedSnapshot = new HashSet<>(removedVatTuIds);
        removedSnapshot.addAll(replacedOriginalIds);

        if (payload.isEmpty() && removedSnapshot.isEmpty()) {
            lblStatus.setText("⚠ Chưa có vật tư nào để lưu.");
            return;
        }

        ContractOption targetContract = activeContract;
        setBusy(true, "Đang lưu " + payload.size() + " vật tư cho HĐ " + safe(targetContract.hopDong()) + "...");

        Task<SaveResult> task = new Task<>() {
            @Override
            protected SaveResult call() {
                return dao.saveContractMaterials(targetContract, payload, removedSnapshot, quyDoiPeMap, actor);
            }
        };
        task.setOnSucceeded(e -> {
            SaveResult res = task.getValue();
            savedAny = true;
            removedVatTuIds.clear();

            // Cập nhật lại cache gợi ý nếu có tạo mới mã vật tư trong danh mục
            if (res.createdCatalogCount() > 0) {
                reloadCatalogCacheAsync();
            }

            String msg = "Đã lưu " + res.savedCount() + " vật tư cho HĐ " + safe(targetContract.hopDong())
                    + (res.createdCatalogCount() > 0 ? " (thêm mới " + res.createdCatalogCount() + " mã vào Danh mục VT)" : "")
                    + (res.deletedCount() > 0 ? " (đã gỡ " + res.deletedCount() + " mã)" : "") + ".";

            // Nạp lại danh sách sạch từ CSDL để đồng bộ ID & badge
            selectContract(targetContract);
            lblStatus.setText("✓ " + msg);
            if (getDialogPane().getScene() != null) {
                Notification.showInfo(getDialogPane().getScene().getWindow(), "Lưu thành công", msg, null);
            }
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            if (ex != null) ex.printStackTrace();
            String msg = ex != null ? ex.getMessage() : "Lỗi không xác định";
            setBusy(false, "Lỗi lưu CSDL: " + msg);
            if (getDialogPane().getScene() != null) {
                Notification.showError(getDialogPane().getScene().getWindow(), "Lỗi lưu vật tư", msg, null);
            }
        });
        executor.submit(task);
    }

    private void reloadCatalogCacheAsync() {
        Task<List<VatTu>> task = new Task<>() {
            @Override
            protected List<VatTu> call() {
                return dao.findAllVatTu();
            }
        };
        task.setOnSucceeded(e -> {
            this.allVatTu = task.getValue();
            vatTuByCodeUpper.clear();
            for (VatTu v : allVatTu) {
                String code = safe(v.getMaVT());
                if (!code.isEmpty()) {
                    vatTuByCodeUpper.putIfAbsent(code.toUpperCase(Locale.ROOT), v);
                }
            }
        });
        executor.submit(task);
    }

    private void closeDialog() {
        setResult(savedAny);
        close();
    }

    // ==================== 10. TIỆN ÍCH HIỂN THỊ ====================

    private void setBusy(boolean busy, String statusMsg) {
        btnSave.setDisable(busy);
        btnQuickAdd.setDisable(busy);
        btnSuggestBom.setDisable(busy);
        btnPasteExcel.setDisable(busy);
        if (statusMsg != null) {
            lblStatus.setText(statusMsg);
        }
    }

    private void updateSummary() {
        int total = rows.size();
        int newCatalog = 0;
        int tempCodes = 0;
        int thung = 0;
        for (RowModel r : rows) {
            if (NhapVatTuHopDongDao.isTempCode(r.maVatTu)) {
                tempCodes++;
            } else if (!r.existingInCatalog && !safe(r.maVatTu).isEmpty()) {
                newCatalog++;
            }
            if (r.isThung()) thung++;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(total).append(" vật tư");
        if (thung > 0) sb.append(" • ").append(thung).append(" thùng");
        if (tempCodes > 0) sb.append(" • ").append(tempCodes).append(" mã tạm");
        if (newCatalog > 0) sb.append(" • ").append(newCatalog).append(" mã mới");
        if (!removedVatTuIds.isEmpty()) sb.append(" • -").append(removedVatTuIds.size()).append(" gỡ");
        lblRowSummary.setText(sb.toString());
    }

    private String formatLanhHd(RowModel r) {
        if (activeContract == null || r == null) return "";
        BigDecimal lanh = NhapVatTuHopDongDao.computeLanhTheoHd(
                activeContract.tlsx(), r.dinhMuc, r.maVatTu, r.dvt, quyDoiPeMap);
        return QTY_FMT.format(lanh);
    }

    private void focusAndSelect(TextField tf) {
        Platform.runLater(() -> {
            tf.requestFocus();
            tf.selectAll();
        });
    }

    private static String badgeStyle(String label) {
        if ("Đã lưu".equals(label)) {
            return "-fx-background-color: #dbeafe; -fx-text-fill: #1d4ed8; -fx-font-size: 10px; "
                    + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 10;";
        }
        if ("Đã sửa".equals(label)) {
            return "-fx-background-color: #e0e7ff; -fx-text-fill: #4338ca; -fx-font-size: 10px; "
                    + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 10;";
        }
        if ("Mã tạm".equals(label)) {
            return "-fx-background-color: #fef3c7; -fx-text-fill: #b45309; -fx-font-size: 10px; "
                    + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 10;";
        }
        if ("VT mới".equals(label)) {
            return "-fx-background-color: #ffedd5; -fx-text-fill: #c2410c; -fx-font-size: 10px; "
                    + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 10;";
        }
        return "-fx-background-color: #dcfce7; -fx-text-fill: #15803d; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 10;";
    }

    private static boolean isThungMaterial(String maVatTu, String tenVatTu) {
        TheoDoiBaoBiFull probe = new TheoDoiBaoBiFull();
        probe.setMaVatTu(maVatTu);
        probe.setTenVatTu(tenVatTu);
        return TheoDoiBaoBiFullView.isVatTuThung(probe);
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String fmtNum(BigDecimal val) {
        return val == null ? "" : NUM_FMT.format(val);
    }

    private static BigDecimal parseDecimal(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String cleaned = raw.trim().replace(" ", "");
        if (cleaned.contains(",") && cleaned.contains(".")) {
            cleaned = cleaned.replace(",", "");
        } else if (cleaned.contains(",")) {
            cleaned = cleaned.matches("^-?\\d+,\\d{1,4}$")
                    ? cleaned.replace(",", ".")
                    : cleaned.replace(",", "");
        }
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private record InitPayload(
            List<ContractOption> contracts,
            List<VatTu> vatTus,
            Map<Long, BigDecimal> defaultDm,
            Map<String, BigDecimal> peMap
    ) {}

    private record ScoredVatTu(VatTu vt, int score) {}

    private static final class RowModel {
        Long originalIdVatTu;
        Long idVatTu;
        String maVatTu = "";
        String tenVatTu = "";
        String dvt = "cái";
        BigDecimal dinhMuc = BigDecimal.ONE;
        BigDecimal tonRaKiem = BigDecimal.ZERO;
        String dot1Ngay = "";
        BigDecimal dot1SoLuong;
        String dot2Ngay = "";
        BigDecimal dot2SoLuong;
        String dot3Ngay = "";
        BigDecimal dot3SoLuong;
        String ghiChu = "";
        boolean existingInContract;
        boolean existingInCatalog;
        boolean modified;

        String statusBadge() {
            if (NhapVatTuHopDongDao.isTempCode(maVatTu)) return "Mã tạm";
            if (modified && existingInContract) return "Đã sửa";
            if (existingInContract) return "Đã lưu";
            return existingInCatalog ? "Mới" : "VT mới";
        }

        boolean isThung() {
            return isThungMaterial(maVatTu, tenVatTu);
        }

        static RowModel fromLine(AllocationLine a) {
            RowModel r = new RowModel();
            r.originalIdVatTu = a.isExistingInContract() ? a.getIdVatTu() : null;
            r.idVatTu = a.getIdVatTu();
            r.maVatTu = safe(a.getMaVatTu());
            r.tenVatTu = safe(a.getTenVatTu());
            r.dvt = safe(a.getDvt()).isEmpty() ? "cái" : safe(a.getDvt());
            r.dinhMuc = a.getDinhMuc() != null ? a.getDinhMuc() : BigDecimal.ONE;
            r.tonRaKiem = a.getTonRaKiem() != null ? a.getTonRaKiem() : BigDecimal.ZERO;
            r.dot1Ngay = safe(a.getDot1Ngay());
            r.dot1SoLuong = a.getDot1SoLuong();
            r.dot2Ngay = safe(a.getDot2Ngay());
            r.dot2SoLuong = a.getDot2SoLuong();
            r.dot3Ngay = safe(a.getDot3Ngay());
            r.dot3SoLuong = a.getDot3SoLuong();
            r.ghiChu = safe(a.getGhiChu());
            r.existingInContract = a.isExistingInContract();
            r.existingInCatalog = a.isExistingInCatalog();
            return r;
        }

        AllocationLine toLine() {
            AllocationLine a = new AllocationLine();
            a.setIdVatTu(idVatTu);
            a.setMaVatTu(maVatTu);
            a.setTenVatTu(tenVatTu);
            a.setDvt(dvt);
            a.setDinhMuc(dinhMuc);
            a.setTonRaKiem(tonRaKiem);
            a.setDot1Ngay(dot1Ngay);
            a.setDot1SoLuong(dot1SoLuong);
            a.setDot2Ngay(dot2Ngay);
            a.setDot2SoLuong(dot2SoLuong);
            a.setDot3Ngay(dot3Ngay);
            a.setDot3SoLuong(dot3SoLuong);
            a.setGhiChu(ghiChu);
            a.setExistingInContract(existingInContract);
            a.setExistingInCatalog(existingInCatalog);
            return a;
        }
    }
}
