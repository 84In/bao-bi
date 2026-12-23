package com.stapimex.baobi.view;

import com.stapimex.baobi.dao.ChuyenHopDongDao;
import com.stapimex.baobi.dao.ChuyenHopDongDao.SourceMaterialOption;
import com.stapimex.baobi.dao.ChuyenHopDongDao.TargetContractCandidate;
import com.stapimex.baobi.dao.ChuyenHopDongDao.TransferHistoryRow;
import com.stapimex.baobi.dao.ChuyenHopDongDao.TransferSummary;
import com.stapimex.baobi.dao.ChuyenHopDongDao.TransferTargetRequest;
import com.stapimex.baobi.dao.ChuyenHopDongDao.TransferType;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.ContractOption;
import com.stapimex.baobi.view.ui.Notification;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.KeyCode;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Cửa sổ Chuyển Hợp đồng (từ 1 HĐ nguồn rải số lượng sang 1, 2, 3... N hợp đồng đích):
 * - Loại 1: Chuyển NHẬP dư thừa (HĐ nguồn đã sản xuất, nhập về dư vật tư).
 * - Loại 2: Chuyển NHẬP & XUẤT (HĐ nguồn nghỉ sử dụng vật tư đó, chuyển đúng SL Nhập & Xuất người dùng nhập).
 */
public class ChuyenHopDongDialog extends Dialog<Boolean> {

    private static final DecimalFormat QTY_FMT = new DecimalFormat("#,##0.##");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final String TABLE_CSS = Base64.getEncoder().encodeToString((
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
                    ".list-view .list-cell.target-has-vt {" +
                    "    -fx-background-color: #dcfce7;" +
                    "    -fx-border-color: transparent transparent #bbf7d0 transparent;" +
                    "    -fx-padding: 6 10;" +
                    "}" +
                    ".list-view .list-cell.target-has-vt:hover {" +
                    "    -fx-background-color: #bbf7d0;" +
                    "}" +
                    ".list-view .list-cell.target-has-vt:selected {" +
                    "    -fx-background-color: #86efac;" +
                    "}" +
                    ".list-view .list-cell.target-no-vt {" +
                    "    -fx-background-color: #ffedd5;" +
                    "    -fx-border-color: transparent transparent #fed7aa transparent;" +
                    "    -fx-padding: 6 10;" +
                    "}" +
                    ".list-view .list-cell.target-no-vt:hover {" +
                    "    -fx-background-color: #fed7aa;" +
                    "}" +
                    ".list-view .list-cell.target-no-vt:selected {" +
                    "    -fx-background-color: #fdba74;" +
                    "}"
    ).getBytes(StandardCharsets.UTF_8));

    private final ChuyenHopDongDao dao = new ChuyenHopDongDao();
    private final NhapVatTuHopDongDao nhapDao = new NhapVatTuHopDongDao();
    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "baobi-chuyen-hd-bg");
        t.setDaemon(true);
        return t;
    });

    private final Long initialSourceIdDonHang;
    private final Long initialIdVatTu;
    private final String actor;

    private List<ContractOption> allContracts = List.of();
    private List<TargetContractCandidate> targetCandidates = List.of();

    private ContractOption sourceContract;
    private SourceMaterialOption sourceMaterial;
    private TargetContractCandidate pendingTarget;

    private final ObservableList<TargetRow> targetRows = FXCollections.observableArrayList();
    private final ObservableList<TransferHistoryRow> historyRows = FXCollections.observableArrayList();

    private boolean transferredAny = false;
    private boolean suppressSourcePopup = false;
    private boolean suppressTargetPopup = false;
    private final AtomicLong sourceLoadSeq = new AtomicLong(0);
    private final AtomicLong targetLoadSeq = new AtomicLong(0);

    // Khu vực 1: HĐ nguồn & Vật tư nguồn
    private final TextField txtSourceContract = new TextField();
    private final Button btnClearSource = new Button("✕");
    private final Button btnDropSource = new Button("▾");
    private final ComboBox<SourceMaterialOption> cbSourceVatTu = new ComboBox<>();
    private final Popup sourcePopup = new Popup();
    private final ListView<ContractOption> lvSource = new ListView<>();

    // Thanh KPI nguồn & số dư sau chuyển
    private final Label lblKpiLanh = new Label("0");
    private final Label lblKpiNhap = new Label("0");
    private final Label lblKpiXuat = new Label("0");
    private final Label lblKpiNhapDu = new Label("0");
    private final Label lblKpiConLai = new Label("Chưa chọn vật tư");

    // Khu vực 2: Loại chuyển
    private final ToggleGroup typeGroup = new ToggleGroup();
    private final RadioButton rbLoai1NhapDu = new RadioButton("Loại 1: Chuyển NHẬP dư thừa");
    private final RadioButton rbLoai2NhapXuat = new RadioButton("Loại 2: Chuyển NHẬP & XUẤT (HĐ nghỉ sử dụng VT này)");

    // Khu vực 3: Thêm HĐ đích (1 -> N hợp đồng)
    private final TextField txtTargetContract = new TextField();
    private final Button btnClearTarget = new Button("✕");
    private final Button btnDropTarget = new Button("▾");
    private final CheckBox chkOnlySameTargets = new CheckBox("Chỉ hiện HĐ đã có sẵn VT này");
    private final TextField txtSlNhapChuyen = new TextField();
    private final TextField txtSlXuatChuyen = new TextField();
    private final VBox boxSlXuatInput = new VBox(3);
    private final TextField txtNoteTarget = new TextField();
    private final Button btnFillRemaining = new Button("⚡ Điền hết còn lại");
    private final Button btnAddTarget = new Button("+ Thêm HĐ đích (Enter)");
    private final Popup targetPopup = new Popup();
    private final ListView<TargetContractCandidate> lvTarget = new ListView<>();

    private final TableView<TargetRow> tblTargets = new TableView<>();
    private TableColumn<TargetRow, String> colTargetXuat;

    // Tab 2: Lịch sử chuyển
    private final TableView<TransferHistoryRow> tblHistory = new TableView<>();
    private final Button btnRefreshHistory = new Button("↻ Làm mới lịch sử");

    // Footer
    private final Label lblStatus = new Label("Đang tải danh sách hợp đồng...");
    private final Label lblFooterSummary = new Label("0 HĐ đích");
    private final Button btnExecute = new Button("✓ Xác nhận chuyển HĐ");
    private final Button btnClose = new Button("Đóng");

    public ChuyenHopDongDialog(Long initialSourceIdDonHang, Long initialIdVatTu, String actor) {
        this.initialSourceIdDonHang = initialSourceIdDonHang;
        this.initialIdVatTu = initialIdVatTu;
        this.actor = (actor == null || actor.isBlank()) ? System.getProperty("user.name", "system") : actor;

        setTitle("Chuyển Hợp đồng — Phân bổ Nhập dư / Chuyển Nhập & Xuất");
        setResizable(true);

        ButtonType hiddenClose = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().add(hiddenClose);
        Button hiddenBtn = (Button) getDialogPane().lookupButton(hiddenClose);
        if (hiddenBtn != null) {
            hiddenBtn.setVisible(false);
            hiddenBtn.setManaged(false);
            hiddenBtn.setDefaultButton(false);
        }

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab tabTransfer = new Tab("🔀 Thực hiện chuyển Hợp đồng", buildTransferTabContent());
        Tab tabHistory = new Tab("🕒 Lịch sử chuyển HĐ", buildHistoryTabContent());
        tabs.getTabs().addAll(tabTransfer, tabHistory);
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n == tabHistory) {
                loadHistoryAsync();
            }
        });

        Rectangle2D sb = Screen.getPrimary().getVisualBounds();
        double targetW = Math.min(Math.max(1200, sb.getWidth() * 0.93), sb.getWidth() - 24);
        double targetH = Math.min(Math.max(700, sb.getHeight() * 0.90), sb.getHeight() - 24);

        VBox root = new VBox(tabs);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        root.setPrefSize(targetW, targetH);
        root.setStyle("-fx-background-color: #f3f5f8; -fx-font-size: 13px;");

        getDialogPane().setContent(root);
        getDialogPane().setPrefSize(targetW, targetH);
        getDialogPane().setPadding(Insets.EMPTY);

        setOnShown(ev -> {
            Window win = getDialogPane().getScene() != null ? getDialogPane().getScene().getWindow() : null;
            if (win instanceof Stage stage) {
                Rectangle2D vb = Screen.getScreensForRectangle(stage.getX(), stage.getY(), 1, 1)
                        .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
                double w = Math.min(Math.max(1200, vb.getWidth() * 0.93), vb.getWidth() - 20);
                double h = Math.min(Math.max(700, vb.getHeight() * 0.90), vb.getHeight() - 20);
                stage.setMinWidth(1000);
                stage.setMinHeight(640);
                stage.setWidth(w);
                stage.setHeight(h);
                stage.setX(vb.getMinX() + (vb.getWidth() - w) / 2.0);
                stage.setY(vb.getMinY() + (vb.getHeight() - h) / 2.0);
            }
        });

        setupPopups();
        bindEvents();
        applyTransferTypeUi(TransferType.CHUYEN_NHAP_DU);

        setResultConverter(bt -> transferredAny);
        setOnHidden(e -> {
            sourcePopup.hide();
            targetPopup.hide();
            executor.shutdownNow();
        });

        loadInitialContracts();
    }

    // ==================== TAB 1: THỰC HIỆN CHUYỂN HỢP ĐỒNG ====================

    private VBox buildTransferTabContent() {
        VBox page = new VBox(10,
                buildSourceCard(),
                buildTypeCard(),
                buildTargetSection(),
                buildFooter()
        );
        page.setPadding(new Insets(12));
        page.setStyle("-fx-background-color: #f3f5f8;");
        VBox.setVgrow(page.getChildren().get(2), Priority.ALWAYS);
        return page;
    }

    private VBox buildSourceCard() {
        Label lbl = new Label("1. CHỌN HỢP ĐỒNG NGUỒN & VẬT TƯ CẦN CHUYỂN");
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0284c7;");

        txtSourceContract.setPromptText("Gõ số HĐ nguồn, nhãn hiệu BB, tên hàng, khách hàng hoặc size...");
        txtSourceContract.setStyle("-fx-font-size: 13px; -fx-pref-height: 34;");
        HBox.setHgrow(txtSourceContract, Priority.ALWAYS);

        btnClearSource.setMinWidth(34);
        btnClearSource.setStyle("-fx-font-size: 13px; -fx-pref-height: 34; -fx-text-fill: #64748b; -fx-cursor: hand;");
        btnDropSource.setMinWidth(36);
        btnDropSource.setStyle("-fx-font-size: 13px; -fx-pref-height: 34; -fx-font-weight: bold; -fx-cursor: hand;");

        HBox srcContractBox = new HBox(4, txtSourceContract, btnClearSource, btnDropSource);
        srcContractBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(srcContractBox, Priority.ALWAYS);

        cbSourceVatTu.setPromptText("Chọn vật tư trong HĐ nguồn...");
        cbSourceVatTu.setPrefWidth(460);
        cbSourceVatTu.setMinWidth(320);
        cbSourceVatTu.setStyle("-fx-font-size: 13px; -fx-pref-height: 34;");
        cbSourceVatTu.setCellFactory(lv -> createSourceMaterialCell());
        cbSourceVatTu.setButtonCell(createSourceMaterialCell());

        HBox topPickers = new HBox(10,
                labeledBox("Hợp đồng nguồn *", srcContractBox, true),
                labeledBox("Vật tư cần chuyển *", cbSourceVatTu, false)
        );
        topPickers.setAlignment(Pos.BOTTOM_LEFT);

        HBox kpiBar = new HBox(10,
                kpiChip("SL theo HĐ", lblKpiLanh, "#334155", "#f8fafc", "#cbd5e1"),
                kpiChip("Tổng Nhập nguồn", lblKpiNhap, "#0369a1", "#f0f9ff", "#bae6fd"),
                kpiChip("Tổng Xuất nguồn", lblKpiXuat, "#7c3aed", "#f5f3ff", "#ddd6fe"),
                kpiChip("Vật tư dư (Nhập - SL HĐ)", lblKpiNhapDu, "#15803d", "#f0fdf4", "#bbf7d0"),
                buildRemainingChip()
        );
        kpiBar.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(8, lbl, topPickers, kpiBar);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return card;
    }

    private HBox kpiChip(String caption, Label valueLbl, String fg, String bg, String border) {
        Label cap = new Label(caption + ":");
        cap.setMinWidth(Region.USE_PREF_SIZE);
        cap.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        valueLbl.setMinWidth(Region.USE_PREF_SIZE);
        valueLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + fg + ";");
        HBox chip = new HBox(5, cap, valueLbl);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setPadding(new Insets(5, 10, 5, 10));
        chip.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 6; "
                + "-fx-border-color: " + border + "; -fx-border-radius: 6;");
        return chip;
    }

    private HBox buildRemainingChip() {
        lblKpiConLai.setMinWidth(Region.USE_PREF_SIZE);
        lblKpiConLai.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");
        HBox chip = new HBox(lblKpiConLai);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setPadding(new Insets(5, 12, 5, 12));
        chip.setStyle("-fx-background-color: #f0fdfa; -fx-background-radius: 6; "
                + "-fx-border-color: #99f6e4; -fx-border-radius: 6;");
        HBox.setHgrow(chip, Priority.ALWAYS);
        return chip;
    }

    private ListCell<SourceMaterialOption> createSourceMaterialCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(SourceMaterialOption item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(safe(item.maVatTu()) + " | HĐ: " + QTY_FMT.format(item.slLanhHd())
                            + " • Nhập: " + QTY_FMT.format(item.tongNhap())
                            + " • Dư: " + QTY_FMT.format(item.nhapDu())
                            + " • Xuất: " + item.tongXuat() + " — " + safe(item.tenVatTu()));
                }
            }
        };
    }

    private VBox buildTypeCard() {
        Label lbl = new Label("2. CHỌN LOẠI CHUYỂN HỢP ĐỒNG");
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");

        rbLoai1NhapDu.setToggleGroup(typeGroup);
        rbLoai1NhapDu.setSelected(true);
        rbLoai1NhapDu.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0369a1;");
        Label desc1 = new Label("HĐ nguồn đã sản xuất, nhập về bị dư vật tư → chỉ cắt đúng số lượng NHẬP người dùng nhập sang 1 hoặc nhiều HĐ đích (giữ nguyên Xuất).");
        desc1.setWrapText(true);
        desc1.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569; -fx-padding: 0 0 0 22;");
        VBox opt1 = new VBox(3, rbLoai1NhapDu, desc1);
        opt1.setPadding(new Insets(8, 12, 8, 12));
        opt1.setStyle("-fx-background-color: #f0f9ff; -fx-background-radius: 6; -fx-border-color: #bae6fd; -fx-border-radius: 6;");
        HBox.setHgrow(opt1, Priority.ALWAYS);

        rbLoai2NhapXuat.setToggleGroup(typeGroup);
        rbLoai2NhapXuat.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #b45309;");
        Label desc2 = new Label("HĐ nguồn nghỉ sử dụng vật tư này → chuyển đúng số lượng NHẬP và XUẤT người dùng nhập rải sang 1, 2, 3... N hợp đồng đích.");
        desc2.setWrapText(true);
        desc2.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569; -fx-padding: 0 0 0 22;");
        VBox opt2 = new VBox(3, rbLoai2NhapXuat, desc2);
        opt2.setPadding(new Insets(8, 12, 8, 12));
        opt2.setStyle("-fx-background-color: #fffbeb; -fx-background-radius: 6; -fx-border-color: #fde68a; -fx-border-radius: 6;");
        HBox.setHgrow(opt2, Priority.ALWAYS);

        HBox row = new HBox(10, opt1, opt2);
        VBox card = new VBox(6, lbl, row);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return card;
    }

    @SuppressWarnings("unchecked")
    private VBox buildTargetSection() {
        Label lbl = new Label("3. PHÂN BỔ SỐ LƯỢNG CHUYỂN CHO CÁC HỢP ĐỒNG ĐÍCH (CÓ THỂ RẢI RA 2, 3... N HỢP ĐỒNG)");
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #15803d;");

        Region hdrSp = new Region();
        HBox.setHgrow(hdrSp, Priority.ALWAYS);
        Label legendGreen = new Label("● Xanh: Đã có sẵn VT");
        legendGreen.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #15803d;");
        Label legendOrange = new Label("● Cam: Chưa có VT (tự thêm)");
        legendOrange.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #c2410c;");
        chkOnlySameTargets.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        HBox titleRow = new HBox(10, lbl, hdrSp, legendGreen, legendOrange, chkOnlySameTargets);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        String fieldStyle = "-fx-font-size: 13px; -fx-pref-height: 34;";

        txtTargetContract.setPromptText("Gõ số HĐ đích hoặc nhãn hiệu BB (xanh = đã có VT, cam = chưa có VT)...");
        txtTargetContract.setStyle(fieldStyle);
        HBox.setHgrow(txtTargetContract, Priority.ALWAYS);

        btnClearTarget.setMinWidth(32);
        btnClearTarget.setStyle("-fx-font-size: 13px; -fx-pref-height: 34; -fx-text-fill: #64748b; -fx-cursor: hand;");
        btnDropTarget.setMinWidth(34);
        btnDropTarget.setStyle("-fx-font-size: 13px; -fx-pref-height: 34; -fx-font-weight: bold; -fx-cursor: hand;");
        HBox targetPicker = new HBox(4, txtTargetContract, btnClearTarget, btnDropTarget);
        targetPicker.setAlignment(Pos.CENTER_LEFT);

        txtSlNhapChuyen.setPromptText("SL Nhập");
        txtSlNhapChuyen.setPrefWidth(105);
        txtSlNhapChuyen.setStyle(fieldStyle);

        txtSlXuatChuyen.setPromptText("SL Xuất");
        txtSlXuatChuyen.setPrefWidth(105);
        txtSlXuatChuyen.setStyle(fieldStyle);

        Label lblXuatInput = new Label("SL Xuất chuyển");
        lblXuatInput.setMinWidth(Region.USE_PREF_SIZE);
        lblXuatInput.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #b45309;");
        boxSlXuatInput.getChildren().setAll(lblXuatInput, txtSlXuatChuyen);

        txtNoteTarget.setPromptText("Ghi chú (tùy chọn)...");
        txtNoteTarget.setPrefWidth(180);
        txtNoteTarget.setStyle(fieldStyle);

        btnFillRemaining.setMinWidth(Region.USE_PREF_SIZE);
        btnFillRemaining.setStyle("-fx-background-color: #ecfdf5; -fx-text-fill: #047857; "
                + "-fx-border-color: #6ee7b7; -fx-border-radius: 5; -fx-background-radius: 5; "
                + "-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-padding: 6 10; -fx-cursor: hand;");
        btnFillRemaining.setTooltip(new Tooltip("Tự điền toàn bộ số lượng còn lại vào ô nhập"));

        btnAddTarget.setMinWidth(Region.USE_PREF_SIZE);
        btnAddTarget.setStyle("-fx-background-color: #0284c7; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 7 14; -fx-cursor: hand;");

        HBox addBar = new HBox(8,
                labeledBox("Hợp đồng đích *", targetPicker, true),
                labeledBox("SL Nhập chuyển", txtSlNhapChuyen, false),
                boxSlXuatInput,
                labeledBox("Ghi chú", txtNoteTarget, false),
                alignBottom(btnFillRemaining),
                alignBottom(btnAddTarget)
        );
        addBar.setAlignment(Pos.BOTTOM_LEFT);

        // Bảng danh sách HĐ đích
        tblTargets.setItems(targetRows);
        tblTargets.setEditable(true);
        tblTargets.setFixedCellSize(34);
        tblTargets.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tblTargets.getStylesheets().add("data:text/css;base64," + TABLE_CSS);
        tblTargets.setPlaceholder(new Label("Chưa thêm hợp đồng đích nào. Chọn HĐ đích, nhập số lượng rồi bấm '+ Thêm HĐ đích (Enter)'."));

        TableColumn<TargetRow, Number> colStt = new TableColumn<>("STT");
        colStt.setPrefWidth(45);
        colStt.setSortable(false);
        colStt.setCellValueFactory(c -> new SimpleObjectProperty<>(targetRows.indexOf(c.getValue()) + 1));
        colStt.setCellFactory(c -> new TableCell<>() {
            { getStyleClass().add("center-cell"); }
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : String.valueOf(getIndex() + 1));
            }
        });

        TableColumn<TargetRow, String> colHd = readOnlyCol("Hợp đồng đích", 135, r -> safe(r.target.hopDong()), false);
        TableColumn<TargetRow, String> colBrand = readOnlyCol("Nhãn hiệu BB", 115, r -> safe(r.target.hieuBaoBi()), false);

        TableColumn<TargetRow, String> colVtStatus = new TableColumn<>("Trạng thái VT");
        colVtStatus.setPrefWidth(108);
        colVtStatus.setEditable(false);
        colVtStatus.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().target.sameMaterial() ? "Đã có VT" : "Chưa có VT"
        ));
        colVtStatus.setCellFactory(c -> new TableCell<>() {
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
                boolean hasVt = "Đã có VT".equals(item);
                badge.setText(hasVt ? "✓ Đã có VT" : "✦ Chưa có VT");
                badge.setStyle(hasVt
                        ? "-fx-background-color: #dcfce7; -fx-text-fill: #15803d; -fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;"
                        : "-fx-background-color: #ffedd5; -fx-text-fill: #c2410c; -fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");
                setText(null);
                setGraphic(badge);
            }
        });

        TableColumn<TargetRow, String> colHang = readOnlyCol("Tên hàng • Size • Qui cách", 210,
                r -> safe(r.target.tenHang()) + " • " + safe(r.target.size()) + " • " + safe(r.target.quiCach()), false);
        TableColumn<TargetRow, String> colKh = readOnlyCol("Khách hàng", 130, r -> safe(r.target.khachHang()), false);
        TableColumn<TargetRow, String> colLanh = readOnlyCol("Lãnh HĐ đích", 100, r -> QTY_FMT.format(r.target.slLanhHd()), true);
        TableColumn<TargetRow, String> colDaNhap = readOnlyCol("Đã nhập đích", 100, r -> QTY_FMT.format(r.target.daNhap()), true);

        TableColumn<TargetRow, String> colNhapChuyen = new TableColumn<>("SL Nhập chuyển *");
        colNhapChuyen.setPrefWidth(130);
        colNhapChuyen.setCellValueFactory(c -> new SimpleStringProperty(QTY_FMT.format(c.getValue().slNhapChuyen)));
        colNhapChuyen.setCellFactory(c -> {
            TextFieldTableCell<TargetRow, String> cell = new TextFieldTableCell<>(new javafx.util.converter.DefaultStringConverter());
            cell.getStyleClass().add("num-cell");
            cell.setStyle("-fx-font-weight: bold; -fx-text-fill: #0369a1;");
            return cell;
        });
        colNhapChuyen.setOnEditCommit(ev -> {
            BigDecimal v = parseDecimal(ev.getNewValue());
            ev.getRowValue().slNhapChuyen = (v != null && v.compareTo(BigDecimal.ZERO) >= 0) ? v : BigDecimal.ZERO;
            tblTargets.refresh();
            updateLiveBalance();
        });

        colTargetXuat = new TableColumn<>("SL Xuất chuyển *");
        colTargetXuat.setPrefWidth(130);
        colTargetXuat.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().slXuatChuyen)));
        colTargetXuat.setCellFactory(c -> {
            TextFieldTableCell<TargetRow, String> cell = new TextFieldTableCell<>(new javafx.util.converter.DefaultStringConverter());
            cell.getStyleClass().add("num-cell");
            cell.setStyle("-fx-font-weight: bold; -fx-text-fill: #b45309;");
            return cell;
        });
        colTargetXuat.setOnEditCommit(ev -> {
            int v = parseNonNegInt(ev.getNewValue());
            ev.getRowValue().slXuatChuyen = v;
            tblTargets.refresh();
            updateLiveBalance();
        });

        TableColumn<TargetRow, String> colNote = new TableColumn<>("Ghi chú");
        colNote.setPrefWidth(180);
        colNote.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().ghiChu)));
        colNote.setCellFactory(TextFieldTableCell.forTableColumn());
        colNote.setOnEditCommit(ev -> {
            ev.getRowValue().ghiChu = safe(ev.getNewValue());
            tblTargets.refresh();
        });

        TableColumn<TargetRow, Void> colDel = new TableColumn<>("Gỡ");
        colDel.setPrefWidth(48);
        colDel.setSortable(false);
        colDel.setCellFactory(c -> new TableCell<>() {
            private final Button btn = new Button("✕");
            {
                getStyleClass().add("center-cell");
                btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-cursor: hand;");
                btn.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < targetRows.size()) {
                        targetRows.remove(idx);
                        updateLiveBalance();
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        tblTargets.getColumns().addAll(
                colStt, colHd, colBrand, colVtStatus, colHang, colKh, colLanh, colDaNhap, colNhapChuyen, colTargetXuat, colNote, colDel
        );
        VBox.setVgrow(tblTargets, Priority.ALWAYS);

        VBox card = new VBox(8, titleRow, addBar, tblTargets);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #bbf7d0; -fx-border-radius: 8;");
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    private TableColumn<TargetRow, String> readOnlyCol(
            String title, double width, java.util.function.Function<TargetRow, String> getter, boolean rightAlign
    ) {
        TableColumn<TargetRow, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setEditable(false);
        col.setCellValueFactory(c -> new SimpleStringProperty(getter.apply(c.getValue())));
        if (rightAlign) {
            col.setCellFactory(c -> new TableCell<>() {
                { getStyleClass().add("num-cell"); }
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? "" : item);
                }
            });
        }
        return col;
    }

    private VBox labeledBox(String label, javafx.scene.Node node, boolean grow) {
        Label l = new Label(label);
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #475569;");
        VBox box = new VBox(3, l, node);
        if (grow) HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private VBox alignBottom(Button btn) {
        VBox box = new VBox(btn);
        box.setAlignment(Pos.BOTTOM_CENTER);
        return box;
    }

    private HBox buildFooter() {
        lblStatus.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #475569;");
        lblFooterSummary.setMinWidth(Region.USE_PREF_SIZE);
        lblFooterSummary.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        btnExecute.setMinWidth(Region.USE_PREF_SIZE);
        btnExecute.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-padding: 8 20; -fx-cursor: hand;");
        btnClose.setMinWidth(Region.USE_PREF_SIZE);
        btnClose.setStyle("-fx-font-size: 13px; -fx-padding: 8 16; -fx-cursor: hand;");

        HBox bar = new HBox(12, lblStatus, sp, lblFooterSummary, btnExecute, btnClose);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 12, 8, 12));
        bar.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 8;");
        return bar;
    }

    // ==================== TAB 2: LỊCH SỬ CHUYỂN HỢP ĐỒNG ====================

    @SuppressWarnings("unchecked")
    private VBox buildHistoryTabContent() {
        Label title = new Label("LỊCH SỬ CHUYỂN HỢP ĐỒNG GẦN ĐÂY (lich_su_chuyen_hop_dong_bb)");
        title.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        btnRefreshHistory.setStyle("-fx-cursor: hand; -fx-padding: 5 12;");
        HBox top = new HBox(8, title, sp, btnRefreshHistory);
        top.setAlignment(Pos.CENTER_LEFT);

        tblHistory.setItems(historyRows);
        tblHistory.setFixedCellSize(32);
        tblHistory.getStylesheets().add("data:text/css;base64," + TABLE_CSS);
        tblHistory.setPlaceholder(new Label("Chưa có lịch sử chuyển hợp đồng."));

        tblHistory.getColumns().addAll(
                histCol("Thời gian", 130, r -> r.thoiGianChuyen() == null ? "" : TS_FMT.format(r.thoiGianChuyen().toLocalDateTime()), false),
                histCol("Số phiếu", 125, r -> safe(r.soPhieu()), false),
                histCol("HĐ Nguồn", 120, r -> safe(r.hopDongNguon()), false),
                histCol("Hàng / Size nguồn", 130, r -> safe(r.tenHangNguon()) + " • " + safe(r.sizeNguon()), false),
                histCol("HĐ Đích", 120, r -> safe(r.hopDongDich()), false),
                histCol("Hàng / Size đích", 130, r -> safe(r.tenHangDich()) + " • " + safe(r.sizeDich()), false),
                histCol("Mã vật tư", 145, r -> safe(r.maVatTu()), false),
                histCol("SL chuyển", 95, r -> r.soLuongChuyen() == null ? "0" : QTY_FMT.format(r.soLuongChuyen()), true),
                histCol("Người thực hiện", 120, r -> safe(r.nguoiThucHien()), false),
                histCol("Ghi chú", 320, r -> safe(r.ghiChu()), false)
        );
        VBox.setVgrow(tblHistory, Priority.ALWAYS);

        VBox box = new VBox(10, top, tblHistory);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #f3f5f8;");
        return box;
    }

    private TableColumn<TransferHistoryRow, String> histCol(
            String title, double width, java.util.function.Function<TransferHistoryRow, String> getter, boolean right
    ) {
        TableColumn<TransferHistoryRow, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new SimpleStringProperty(getter.apply(c.getValue())));
        if (right) {
            col.setCellFactory(c -> new TableCell<>() {
                { getStyleClass().add("num-cell"); }
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? "" : item);
                    setStyle(empty ? "" : "-fx-font-weight: bold; -fx-text-fill: #0369a1;");
                }
            });
        }
        return col;
    }

    // ==================== POPUPS ====================

    private void setupPopups() {
        lvSource.setPrefWidth(780);
        lvSource.setPrefHeight(270);
        lvSource.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ContractOption item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label hd = new Label(safe(item.hopDong()));
                    hd.setMinWidth(115);
                    hd.setStyle("-fx-font-weight: bold; -fx-text-fill: #0369a1; -fx-font-size: 13px;");
                    Label info = new Label(safe(item.tenHang()) + " • " + safe(item.size())
                            + " • " + safe(item.quiCach()) + " — " + safe(item.khachHang()));
                    info.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12.5px;");
                    HBox.setHgrow(info, Priority.ALWAYS);
                    Label tlsx = new Label("TLSX: " + QTY_FMT.format(item.tlsx()));
                    tlsx.setMinWidth(Region.USE_PREF_SIZE);
                    tlsx.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; -fx-font-size: 11px; "
                            + "-fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");
                    HBox box = new HBox(8, hd);
                    if (!safe(item.hieuBaoBi()).isEmpty()) {
                        Label brand = new Label("Nhãn: " + safe(item.hieuBaoBi()));
                        brand.setMinWidth(Region.USE_PREF_SIZE);
                        brand.setStyle("-fx-background-color: #f3e8ff; -fx-text-fill: #6b21a8; -fx-font-size: 11px; "
                                + "-fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");
                        box.getChildren().add(brand);
                    }
                    box.getChildren().addAll(info, tlsx);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setText(null);
                    setGraphic(box);
                    setStyle("-fx-padding: 5 10;");
                }
            }
        });
        sourcePopup.setAutoHide(true);
        sourcePopup.getContent().add(wrapPopup(lvSource));

        lvTarget.setPrefWidth(860);
        lvTarget.setPrefHeight(310);
        lvTarget.getStylesheets().add("data:text/css;base64," + TABLE_CSS);
        lvTarget.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(TargetContractCandidate item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("target-has-vt", "target-no-vt");
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    boolean hasVt = item.sameMaterial();
                    getStyleClass().add(hasVt ? "target-has-vt" : "target-no-vt");

                    Label hd = new Label(safe(item.hopDong()));
                    hd.setMinWidth(115);
                    hd.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: "
                            + (hasVt ? "#14532d;" : "#9a3412;"));

                    Label info = new Label(safe(item.tenHang()) + " • " + safe(item.size())
                            + " • " + safe(item.quiCach()) + " — " + safe(item.khachHang()));
                    info.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 12.5px;");
                    HBox.setHgrow(info, Priority.ALWAYS);

                    Label stat = new Label(hasVt
                            ? "✓ Đã có VT  |  Lãnh: " + QTY_FMT.format(item.slLanhHd())
                            + " • Nhập: " + QTY_FMT.format(item.daNhap())
                            + " • Thiếu: " + QTY_FMT.format(item.conThieu())
                            : "✦ Chưa có VT này (tự thêm)");
                    stat.setMinWidth(Region.USE_PREF_SIZE);
                    stat.setStyle(hasVt
                            ? "-fx-background-color: #16a34a; -fx-text-fill: #ffffff; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 2 8; -fx-background-radius: 10;"
                            : "-fx-background-color: #ea580c; -fx-text-fill: #ffffff; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 2 8; -fx-background-radius: 10;");

                    HBox box = new HBox(8, hd);
                    if (!safe(item.hieuBaoBi()).isEmpty()) {
                        Label brand = new Label("Nhãn: " + safe(item.hieuBaoBi()));
                        brand.setMinWidth(Region.USE_PREF_SIZE);
                        brand.setStyle("-fx-background-color: #f3e8ff; -fx-text-fill: #6b21a8; -fx-font-size: 11px; "
                                + "-fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");
                        box.getChildren().add(brand);
                    }
                    box.getChildren().addAll(info, stat);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setText(null);
                    setGraphic(box);
                }
            }
        });
        targetPopup.setAutoHide(true);
        targetPopup.getContent().add(wrapPopup(lvTarget));
    }

    private VBox wrapPopup(ListView<?> lv) {
        VBox box = new VBox(lv);
        box.setStyle("-fx-background-color: #ffffff; -fx-border-color: #0284c7; -fx-border-width: 1; "
                + "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.18), 10, 0, 0, 3);");
        return box;
    }

    // ==================== SỰ KIỆN ====================

    private void bindEvents() {
        targetRows.addListener((ListChangeListener<TargetRow>) c -> updateLiveBalance());

        // Loại chuyển
        typeGroup.selectedToggleProperty().addListener((obs, o, n) -> applyTransferTypeUi(currentTransferType()));

        // HĐ nguồn
        txtSourceContract.textProperty().addListener((obs, o, n) -> {
            if (!suppressSourcePopup && txtSourceContract.isFocused()) showSourceSuggestions(n);
        });
        txtSourceContract.setOnMouseClicked(e -> {
            if (!allContracts.isEmpty()) {
                boolean showing = sourceContract != null && txtSourceContract.getText().equals(sourceContract.displayLabel());
                if (showing) txtSourceContract.selectAll();
                showSourceSuggestions(showing ? "" : txtSourceContract.getText());
            }
        });
        btnClearSource.setOnAction(e -> {
            suppressSourcePopup = true;
            try { txtSourceContract.clear(); } finally { suppressSourcePopup = false; }
            txtSourceContract.requestFocus();
            showSourceSuggestions("");
        });
        btnDropSource.setOnAction(e -> {
            if (sourcePopup.isShowing()) sourcePopup.hide();
            else { txtSourceContract.requestFocus(); showSourceSuggestions(""); }
        });
        bindPopupNav(txtSourceContract, sourcePopup, lvSource, () -> {
            ContractOption sel = lvSource.getSelectionModel().getSelectedItem();
            if (sel != null) { selectSourceContract(sel, null); sourcePopup.hide(); }
        }, () -> showSourceSuggestions(txtSourceContract.getText()));
        lvSource.setOnMouseClicked(e -> {
            ContractOption sel = lvSource.getSelectionModel().getSelectedItem();
            if (sel != null) { selectSourceContract(sel, null); sourcePopup.hide(); }
        });

        // Vật tư nguồn
        cbSourceVatTu.valueProperty().addListener((obs, o, n) -> {
            this.sourceMaterial = n;
            this.pendingTarget = null;
            this.targetCandidates = List.of();
            lvTarget.getItems().clear();
            targetPopup.hide();
            targetRows.clear();
            clearTargetInputs();
            updateSourceKpis();
            if (sourceContract != null && n != null) {
                loadTargetCandidatesAsync();
            } else {
                targetLoadSeq.incrementAndGet();
            }
        });

        // HĐ đích
        chkOnlySameTargets.setOnAction(e -> {
            if (sourceContract != null && sourceMaterial != null) {
                loadTargetCandidatesAsync();
            }
        });
        txtTargetContract.textProperty().addListener((obs, o, n) -> {
            if (!suppressTargetPopup && txtTargetContract.isFocused()) {
                pendingTarget = null;
                showTargetSuggestions(n);
            }
        });
        txtTargetContract.setOnMouseClicked(e -> {
            if (!targetCandidates.isEmpty()) {
                boolean showing = pendingTarget != null && txtTargetContract.getText().equals(pendingTarget.displayLabel());
                if (showing) txtTargetContract.selectAll();
                showTargetSuggestions(showing ? "" : txtTargetContract.getText());
            }
        });
        btnClearTarget.setOnAction(e -> {
            pendingTarget = null;
            suppressTargetPopup = true;
            try { txtTargetContract.clear(); } finally { suppressTargetPopup = false; }
            txtTargetContract.requestFocus();
            showTargetSuggestions("");
        });
        btnDropTarget.setOnAction(e -> {
            if (targetPopup.isShowing()) targetPopup.hide();
            else { txtTargetContract.requestFocus(); showTargetSuggestions(""); }
        });
        bindPopupNav(txtTargetContract, targetPopup, lvTarget, () -> {
            TargetContractCandidate sel = lvTarget.getSelectionModel().getSelectedItem();
            if (sel != null) { selectPendingTarget(sel); targetPopup.hide(); }
        }, () -> showTargetSuggestions(txtTargetContract.getText()));
        lvTarget.setOnMouseClicked(e -> {
            TargetContractCandidate sel = lvTarget.getSelectionModel().getSelectedItem();
            if (sel != null) { selectPendingTarget(sel); targetPopup.hide(); }
        });

        txtSlNhapChuyen.setOnAction(e -> {
            if (currentTransferType() == TransferType.CHUYEN_NHAP_XUAT) {
                txtSlXuatChuyen.requestFocus();
                txtSlXuatChuyen.selectAll();
            } else {
                addTargetRow();
            }
        });
        txtSlXuatChuyen.setOnAction(e -> addTargetRow());
        txtNoteTarget.setOnAction(e -> addTargetRow());
        btnFillRemaining.setOnAction(e -> fillRemainingIntoInputs());
        btnAddTarget.setOnAction(e -> addTargetRow());

        btnExecute.setOnAction(e -> confirmAndExecuteTransfer());
        btnClose.setOnAction(e -> { setResult(transferredAny); close(); });
        btnRefreshHistory.setOnAction(e -> loadHistoryAsync());
    }

    private void bindPopupNav(
            TextField field, Popup popup, ListView<?> lv, Runnable onEnterPick, Runnable onOpen
    ) {
        field.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode() == KeyCode.DOWN) {
                if (!popup.isShowing()) onOpen.run();
                int size = lv.getItems().size();
                if (size > 0) {
                    int next = Math.min(size - 1, Math.max(0, lv.getSelectionModel().getSelectedIndex() + 1));
                    lv.getSelectionModel().select(next);
                    lv.scrollTo(next);
                }
                ev.consume();
            } else if (ev.getCode() == KeyCode.UP && popup.isShowing()) {
                int size = lv.getItems().size();
                if (size > 0) {
                    int next = Math.max(0, lv.getSelectionModel().getSelectedIndex() - 1);
                    lv.getSelectionModel().select(next);
                    lv.scrollTo(next);
                }
                ev.consume();
            } else if (ev.getCode() == KeyCode.ENTER && popup.isShowing()) {
                if (lv.getSelectionModel().getSelectedItem() == null && !lv.getItems().isEmpty()) {
                    lv.getSelectionModel().selectFirst();
                }
                onEnterPick.run();
                ev.consume();
            } else if (ev.getCode() == KeyCode.ESCAPE && popup.isShowing()) {
                popup.hide();
                ev.consume();
            }
        });
    }

    private TransferType currentTransferType() {
        return rbLoai2NhapXuat.isSelected() ? TransferType.CHUYEN_NHAP_XUAT : TransferType.CHUYEN_NHAP_DU;
    }

    private void applyTransferTypeUi(TransferType type) {
        boolean isLoai2 = (type == TransferType.CHUYEN_NHAP_XUAT);
        boxSlXuatInput.setVisible(isLoai2);
        boxSlXuatInput.setManaged(isLoai2);
        if (colTargetXuat != null) {
            colTargetXuat.setVisible(isLoai2);
        }
        if (!isLoai2) {
            txtSlXuatChuyen.clear();
            for (TargetRow r : targetRows) r.slXuatChuyen = 0;
            tblTargets.refresh();
        }
        updateLiveBalance();
    }

    // ==================== TẢI DỮ LIỆU ====================

    private void loadInitialContracts() {
        setBusy(true, "Đang tải danh sách hợp đồng...");
        Task<List<ContractOption>> task = new Task<>() {
            @Override
            protected List<ContractOption> call() {
                return nhapDao.findAllContracts();
            }
        };
        task.setOnSucceeded(e -> {
            allContracts = task.getValue();
            setBusy(false, "Đã nạp " + allContracts.size() + " hợp đồng. Chọn HĐ nguồn và vật tư để chuyển.");
            if (initialSourceIdDonHang != null && initialSourceIdDonHang > 0) {
                allContracts.stream()
                        .filter(c -> c.idDonHang() == initialSourceIdDonHang)
                        .findFirst()
                        .ifPresent(c -> selectSourceContract(c, initialIdVatTu));
            } else {
                Platform.runLater(() -> {
                    txtSourceContract.requestFocus();
                    showSourceSuggestions("");
                });
            }
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            setBusy(false, "Lỗi tải danh sách HĐ: " + (ex != null ? ex.getMessage() : "Không xác định"));
        });
        executor.submit(task);
    }

    private void selectSourceContract(ContractOption c, Long preselectIdVt) {
        final long srcSeq = sourceLoadSeq.incrementAndGet();
        targetLoadSeq.incrementAndGet();

        this.sourceContract = c;
        this.sourceMaterial = null;
        this.pendingTarget = null;
        this.targetCandidates = List.of();
        lvTarget.getItems().clear();
        targetPopup.hide();
        targetRows.clear();
        clearTargetInputs();
        cbSourceVatTu.setValue(null);
        cbSourceVatTu.getItems().clear();

        suppressSourcePopup = true;
        try {
            txtSourceContract.setText(c.displayLabel());
        } finally {
            suppressSourcePopup = false;
        }

        setBusy(true, "Đang tải vật tư & số liệu Nhập/Xuất của HĐ " + safe(c.hopDong()) + "...");
        Task<List<SourceMaterialOption>> task = new Task<>() {
            @Override
            protected List<SourceMaterialOption> call() {
                return dao.findSourceMaterials(c.idDonHang());
            }
        };
        task.setOnSucceeded(e -> {
            if (srcSeq != sourceLoadSeq.get()) return;
            List<SourceMaterialOption> list = task.getValue();
            cbSourceVatTu.getItems().setAll(list);
            setBusy(false, list.isEmpty()
                    ? "HĐ " + safe(c.hopDong()) + " chưa có vật tư nào."
                    : "Đã tải " + list.size() + " vật tư của HĐ " + safe(c.hopDong()) + ".");

            SourceMaterialOption toPick = null;
            if (preselectIdVt != null && preselectIdVt > 0) {
                for (SourceMaterialOption m : list) {
                    if (m.idVatTu() == preselectIdVt) { toPick = m; break; }
                }
            }
            if (toPick == null && !list.isEmpty()) toPick = list.get(0);
            cbSourceVatTu.setValue(toPick);
        });
        task.setOnFailed(e -> {
            if (srcSeq != sourceLoadSeq.get()) return;
            Throwable ex = task.getException();
            setBusy(false, "Lỗi tải vật tư nguồn: " + (ex != null ? ex.getMessage() : "Không xác định"));
        });
        executor.submit(task);
    }

    private void loadTargetCandidatesAsync() {
        ContractOption src = sourceContract;
        SourceMaterialOption mat = sourceMaterial;
        boolean onlySame = chkOnlySameTargets.isSelected();
        final long reqSeq = targetLoadSeq.incrementAndGet();
        this.targetCandidates = List.of();
        lvTarget.getItems().clear();
        targetPopup.hide();
        if (src == null || mat == null) return;

        Task<List<TargetContractCandidate>> task = new Task<>() {
            @Override
            protected List<TargetContractCandidate> call() {
                return dao.findTargetCandidates(src.idDonHang(), src.hopDong(), mat.idVatTu(), onlySame);
            }
        };
        task.setOnSucceeded(e -> {
            if (reqSeq != targetLoadSeq.get()
                    || sourceContract == null
                    || sourceContract.idDonHang() != src.idDonHang()) {
                return;
            }
            List<TargetContractCandidate> filtered = new ArrayList<>();
            for (TargetContractCandidate cand : task.getValue()) {
                if (!isSameAsSource(cand)) {
                    filtered.add(cand);
                }
            }
            targetCandidates = filtered;
            long sameCount = targetCandidates.stream().filter(TargetContractCandidate::sameMaterial).count();
            long otherCount = targetCandidates.size() - sameCount;
            lblStatus.setText("Tìm thấy " + sameCount + " HĐ đã có sẵn mã " + safe(mat.maVatTu()) + " (màu xanh)"
                    + (otherCount > 0 ? " và " + otherCount + " HĐ khác chưa có VT này (màu cam)." : "."));
        });
        executor.submit(task);
    }

    private boolean isSameAsSource(TargetContractCandidate c) {
        if (sourceContract == null || c == null) return false;
        if (c.idDonHang() == sourceContract.idDonHang()) return true;
        String srcHd = safe(sourceContract.hopDong());
        return !srcHd.isEmpty() && srcHd.equalsIgnoreCase(safe(c.hopDong()));
    }

    private void loadHistoryAsync() {
        Task<List<TransferHistoryRow>> task = new Task<>() {
            @Override
            protected List<TransferHistoryRow> call() {
                return dao.findRecentHistory(150);
            }
        };
        task.setOnSucceeded(e -> historyRows.setAll(task.getValue()));
        executor.submit(task);
    }

    // ==================== GỢI Ý & PHÂN BỔ ĐÍCH ====================

    private void showSourceSuggestions(String query) {
        if (allContracts.isEmpty()) { sourcePopup.hide(); return; }
        String q = safe(query).toLowerCase(Locale.ROOT);
        List<ContractOption> matches = new ArrayList<>();
        if (q.isEmpty()) {
            for (int i = 0; i < Math.min(30, allContracts.size()); i++) matches.add(allContracts.get(i));
        } else {
            String[] tokens = q.split("\\s+");
            record Sc(ContractOption c, int score) {}
            List<Sc> scored = new ArrayList<>();
            for (ContractOption c : allContracts) {
                String blob = (c.displayLabel() + " " + safe(c.hieuBaoBi())).toLowerCase(Locale.ROOT);
                boolean ok = true;
                for (String tk : tokens) { if (!blob.contains(tk)) { ok = false; break; } }
                if (!ok) continue;
                String hd = safe(c.hopDong()).toLowerCase(Locale.ROOT);
                int score = hd.equals(q) ? 0 : hd.startsWith(q) ? 1 : hd.contains(q) ? 2 : 3;
                scored.add(new Sc(c, score));
            }
            scored.sort(Comparator.comparingInt(Sc::score));
            for (int i = 0; i < Math.min(30, scored.size()); i++) matches.add(scored.get(i).c());
        }
        if (matches.isEmpty()) { sourcePopup.hide(); return; }
        lvSource.getItems().setAll(matches);
        lvSource.getSelectionModel().selectFirst();
        lvSource.setPrefWidth(Math.max(700, txtSourceContract.getWidth() + 70));
        showPopupBelow(sourcePopup, txtSourceContract);
    }

    private void showTargetSuggestions(String query) {
        if (targetCandidates.isEmpty()) { targetPopup.hide(); return; }
        String q = safe(query).toLowerCase(Locale.ROOT);
        List<TargetContractCandidate> matches = new ArrayList<>();
        if (q.isEmpty()) {
            for (TargetContractCandidate c : targetCandidates) {
                if (isSameAsSource(c)) continue;
                matches.add(c);
                if (matches.size() >= 60) break;
            }
        } else {
            String[] tokens = q.split("\\s+");
            record Sc(TargetContractCandidate c, int score) {}
            List<Sc> scored = new ArrayList<>();
            for (TargetContractCandidate c : targetCandidates) {
                if (isSameAsSource(c)) continue;
                String blob = (c.displayLabel() + " " + safe(c.hieuBaoBi())).toLowerCase(Locale.ROOT);
                boolean ok = true;
                for (String tk : tokens) { if (!blob.contains(tk)) { ok = false; break; } }
                if (!ok) continue;
                String hd = safe(c.hopDong()).toLowerCase(Locale.ROOT);
                int score = hd.equals(q) ? 0 : hd.startsWith(q) ? 1 : hd.contains(q) ? 2 : 3;
                if (!c.sameMaterial()) score += 5;
                scored.add(new Sc(c, score));
            }
            scored.sort(Comparator.comparingInt(Sc::score));
            for (int i = 0; i < Math.min(60, scored.size()); i++) matches.add(scored.get(i).c());
        }
        if (matches.isEmpty()) { targetPopup.hide(); return; }
        lvTarget.getItems().setAll(matches);
        lvTarget.getSelectionModel().selectFirst();
        lvTarget.setPrefWidth(Math.max(760, txtTargetContract.getWidth() + 70));
        showPopupBelow(targetPopup, txtTargetContract);
    }

    private void selectPendingTarget(TargetContractCandidate dst) {
        if (isSameAsSource(dst)) {
            this.pendingTarget = null;
            lblStatus.setText("⚠ Hợp đồng đích không được trùng với hợp đồng nguồn.");
            return;
        }
        this.pendingTarget = dst;
        suppressTargetPopup = true;
        try {
            txtTargetContract.setText(dst.displayLabel());
        } finally {
            suppressTargetPopup = false;
        }
        Platform.runLater(() -> {
            txtSlNhapChuyen.requestFocus();
            txtSlNhapChuyen.selectAll();
        });
    }

    private void fillRemainingIntoInputs() {
        if (sourceMaterial == null) return;
        BigDecimal usedNhap = totalPlannedNhap();
        int usedXuat = totalPlannedXuat();

        if (currentTransferType() == TransferType.CHUYEN_NHAP_DU) {
            BigDecimal remDu = sourceMaterial.nhapDu().subtract(usedNhap);
            if (remDu.compareTo(BigDecimal.ZERO) < 0) remDu = BigDecimal.ZERO;
            txtSlNhapChuyen.setText(QTY_FMT.format(remDu));
            if (remDu.compareTo(BigDecimal.ZERO) == 0) {
                lblStatus.setText("ℹ Vật tư này hiện không còn phần dư (Nhập ≤ SL theo HĐ); bạn vẫn có thể tự gõ SL Nhập muốn chuyển.");
            }
        } else {
            BigDecimal remNhap = sourceMaterial.tongNhap().subtract(usedNhap);
            if (remNhap.compareTo(BigDecimal.ZERO) < 0) remNhap = BigDecimal.ZERO;
            int remXuat = Math.max(0, sourceMaterial.tongXuat() - usedXuat);
            txtSlNhapChuyen.setText(QTY_FMT.format(remNhap));
            txtSlXuatChuyen.setText(String.valueOf(remXuat));
        }
        txtSlNhapChuyen.requestFocus();
        txtSlNhapChuyen.selectAll();
    }

    private void addTargetRow() {
        if (sourceContract == null || sourceMaterial == null) {
            lblStatus.setText("⚠ Vui lòng chọn Hợp đồng nguồn và Vật tư cần chuyển trước.");
            return;
        }
        if (pendingTarget == null) {
            lblStatus.setText("⚠ Vui lòng chọn 1 Hợp đồng đích từ danh sách gợi ý.");
            txtTargetContract.requestFocus();
            showTargetSuggestions(txtTargetContract.getText());
            return;
        }
        if (isSameAsSource(pendingTarget)) {
            lblStatus.setText("⚠ Hợp đồng đích không được trùng với hợp đồng nguồn.");
            pendingTarget = null;
            txtTargetContract.requestFocus();
            return;
        }

        TransferType type = currentTransferType();
        BigDecimal slNhap = parseDecimal(txtSlNhapChuyen.getText());
        if (slNhap == null) slNhap = BigDecimal.ZERO;
        int slXuat = (type == TransferType.CHUYEN_NHAP_XUAT) ? parseNonNegInt(txtSlXuatChuyen.getText()) : 0;

        if (slNhap.compareTo(BigDecimal.ZERO) < 0 || slXuat < 0) {
            lblStatus.setText("⚠ Số lượng chuyển không được nhỏ hơn 0.");
            return;
        }
        if (slNhap.compareTo(BigDecimal.ZERO) == 0 && slXuat == 0) {
            lblStatus.setText("⚠ Vui lòng nhập số lượng chuyển lớn hơn 0.");
            txtSlNhapChuyen.requestFocus();
            return;
        }

        String note = safe(txtNoteTarget.getText());
        // Nếu HĐ đích đã có trong danh sách -> cộng dồn hoặc cập nhật luôn
        for (int i = 0; i < targetRows.size(); i++) {
            TargetRow ex = targetRows.get(i);
            if (ex.target.idDonHang() == pendingTarget.idDonHang()) {
                ex.slNhapChuyen = ex.slNhapChuyen.add(slNhap);
                ex.slXuatChuyen += slXuat;
                if (!note.isEmpty()) ex.ghiChu = note;
                tblTargets.refresh();
                tblTargets.getSelectionModel().clearAndSelect(i);
                updateLiveBalance();
                clearTargetInputs();
                lblStatus.setText("Đã cộng thêm số lượng chuyển cho HĐ đích " + safe(ex.target.hopDong()) + ".");
                return;
            }
        }

        targetRows.add(new TargetRow(pendingTarget, slNhap, slXuat, note));
        tblTargets.getSelectionModel().clearAndSelect(targetRows.size() - 1);
        updateLiveBalance();
        lblStatus.setText("Đã thêm HĐ đích " + safe(pendingTarget.hopDong()) + ". Có thể tiếp tục chọn HĐ đích khác để rải số lượng!");
        clearTargetInputs();
    }

    private void clearTargetInputs() {
        pendingTarget = null;
        suppressTargetPopup = true;
        try {
            txtTargetContract.clear();
        } finally {
            suppressTargetPopup = false;
        }
        txtSlNhapChuyen.clear();
        txtSlXuatChuyen.clear();
        txtNoteTarget.clear();
        Platform.runLater(txtTargetContract::requestFocus);
    }

    private void updateSourceKpis() {
        if (sourceMaterial == null) {
            lblKpiLanh.setText("0");
            lblKpiNhap.setText("0");
            lblKpiXuat.setText("0");
            lblKpiNhapDu.setText("0");
            lblKpiConLai.setText("Chưa chọn vật tư");
            return;
        }
        lblKpiLanh.setText(QTY_FMT.format(sourceMaterial.slLanhHd()));
        lblKpiNhap.setText(QTY_FMT.format(sourceMaterial.tongNhap()));
        lblKpiXuat.setText(String.valueOf(sourceMaterial.tongXuat()));
        lblKpiNhapDu.setText(QTY_FMT.format(sourceMaterial.nhapDu()));
        updateLiveBalance();
    }

    private BigDecimal totalPlannedNhap() {
        BigDecimal sum = BigDecimal.ZERO;
        for (TargetRow r : targetRows) {
            if (r.slNhapChuyen != null) sum = sum.add(r.slNhapChuyen);
        }
        return sum;
    }

    private int totalPlannedXuat() {
        int sum = 0;
        for (TargetRow r : targetRows) sum += Math.max(0, r.slXuatChuyen);
        return sum;
    }

    private void updateLiveBalance() {
        BigDecimal sumNhap = totalPlannedNhap();
        int sumXuat = totalPlannedXuat();
        TransferType type = currentTransferType();

        lblFooterSummary.setText(targetRows.size() + " HĐ đích  •  Tổng Nhập chuyển: " + QTY_FMT.format(sumNhap)
                + (type == TransferType.CHUYEN_NHAP_XUAT ? "  •  Tổng Xuất chuyển: " + sumXuat : ""));

        if (sourceMaterial == null) return;

        BigDecimal remNhap = sourceMaterial.tongNhap().subtract(sumNhap);
        int remXuat = sourceMaterial.tongXuat() - sumXuat;

        boolean overNhap = remNhap.compareTo(BigDecimal.ZERO) < 0;
        boolean overXuat = (type == TransferType.CHUYEN_NHAP_XUAT) && remXuat < 0;
        boolean overDuWarn = (type == TransferType.CHUYEN_NHAP_DU)
                && !overNhap
                && sumNhap.compareTo(sourceMaterial.nhapDu()) > 0;

        if (overNhap || overXuat) {
            lblKpiConLai.setText("⚠ VƯỢT QUÁ TỒN NGUỒN! Còn lại Nhập: " + QTY_FMT.format(remNhap)
                    + (type == TransferType.CHUYEN_NHAP_XUAT ? " | Xuất: " + remXuat : ""));
            lblKpiConLai.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #dc2626;");
        } else if (overDuWarn) {
            lblKpiConLai.setText("⚠ Lưu ý: Chuyển vượt phần Vật tư dư (" + QTY_FMT.format(sourceMaterial.nhapDu())
                    + " = Nhập - SL HĐ) — Nhập còn lại: " + QTY_FMT.format(remNhap));
            lblKpiConLai.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #d97706;");
        } else {
            lblKpiConLai.setText("Sau chuyển HĐ nguồn còn: Nhập = " + QTY_FMT.format(remNhap)
                    + " | Xuất = " + (type == TransferType.CHUYEN_NHAP_XUAT ? remXuat : sourceMaterial.tongXuat()));
            lblKpiConLai.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");
        }
    }

    // ==================== THỰC THI CHUYỂN ====================

    private void confirmAndExecuteTransfer() {
        if (sourceContract == null || sourceMaterial == null) {
            lblStatus.setText("⚠ Chưa chọn HĐ nguồn hoặc Vật tư.");
            return;
        }
        if (targetRows.isEmpty()) {
            lblStatus.setText("⚠ Vui lòng thêm ít nhất 1 hợp đồng đích vào bảng trước khi xác nhận.");
            return;
        }
        for (TargetRow r : targetRows) {
            if (isSameAsSource(r.target)) {
                lblStatus.setText("⚠ Có hợp đồng đích trùng với hợp đồng nguồn (" + safe(sourceContract.hopDong()) + "). Vui lòng gỡ ra trước khi chuyển.");
                return;
            }
        }

        TransferType type = currentTransferType();
        BigDecimal sumNhap = totalPlannedNhap();
        int sumXuat = totalPlannedXuat();

        if (sumNhap.compareTo(sourceMaterial.tongNhap()) > 0) {
            lblStatus.setText("⚠ Tổng SL Nhập chuyển (" + QTY_FMT.format(sumNhap)
                    + ") vượt quá Tổng Nhập của HĐ nguồn (" + QTY_FMT.format(sourceMaterial.tongNhap()) + ").");
            return;
        }
        if (type == TransferType.CHUYEN_NHAP_XUAT && sumXuat > sourceMaterial.tongXuat()) {
            lblStatus.setText("⚠ Tổng SL Xuất chuyển (" + sumXuat
                    + ") vượt quá Tổng Xuất của HĐ nguồn (" + sourceMaterial.tongXuat() + ").");
            return;
        }

        StringBuilder confirmMsg = new StringBuilder();
        confirmMsg.append("Loại chuyển: ").append(type.getLabel()).append("\n");
        confirmMsg.append("HĐ nguồn: ").append(safe(sourceContract.hopDong()))
                .append(safe(sourceContract.hieuBaoBi()).isEmpty() ? "" : " [" + safe(sourceContract.hieuBaoBi()) + "]")
                .append("  |  Mã VT: ").append(safe(sourceMaterial.maVatTu())).append("\n\n");
        confirmMsg.append("Chi tiết phân bổ sang ").append(targetRows.size()).append(" HĐ đích:\n");
        for (TargetRow r : targetRows) {
            confirmMsg.append("• ").append(safe(r.target.hopDong()))
                    .append(safe(r.target.hieuBaoBi()).isEmpty() ? "" : " [" + safe(r.target.hieuBaoBi()) + "]")
                    .append(" (").append(safe(r.target.tenHang())).append(" - ").append(safe(r.target.size())).append(")")
                    .append(" → Nhập: ").append(QTY_FMT.format(r.slNhapChuyen));
            if (type == TransferType.CHUYEN_NHAP_XUAT) {
                confirmMsg.append(", Xuất: ").append(r.slXuatChuyen);
            }
            confirmMsg.append("\n");
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, confirmMsg.toString(), ButtonType.OK, ButtonType.CANCEL);
        confirm.setTitle("Xác nhận chuyển Hợp đồng");
        confirm.setHeaderText("Xác nhận chuyển vật tư từ HĐ " + safe(sourceContract.hopDong()));
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            confirm.initOwner(getDialogPane().getScene().getWindow());
        }
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        List<TransferTargetRequest> reqs = new ArrayList<>();
        for (TargetRow r : targetRows) {
            reqs.add(new TransferTargetRequest(r.target, r.slNhapChuyen, r.slXuatChuyen, r.ghiChu));
        }

        ContractOption src = sourceContract;
        SourceMaterialOption mat = sourceMaterial;
        setBusy(true, "Đang thực hiện chuyển vật tư sang " + reqs.size() + " HĐ đích...");

        Task<TransferSummary> task = new Task<>() {
            @Override
            protected TransferSummary call() {
                return dao.executeTransfer(src, mat, type, reqs, actor);
            }
        };
        task.setOnSucceeded(e -> {
            TransferSummary res = task.getValue();
            transferredAny = true;
            String okMsg = "Đã chuyển thành công từ HĐ " + safe(src.hopDong())
                    + " (" + safe(mat.maVatTu()) + ") sang " + res.targetCount() + " HĐ đích!\n"
                    + "• Tổng Nhập đã chuyển: " + QTY_FMT.format(res.totalNhapMoved())
                    + (type == TransferType.CHUYEN_NHAP_XUAT ? "\n• Tổng Xuất đã chuyển: " + res.totalXuatMoved() : "")
                    + "\n• Đã ghi " + res.historyRowsInserted() + " dòng lịch sử chuyển hợp đồng.";
            if (getDialogPane().getScene() != null) {
                Notification.showInfo(getDialogPane().getScene().getWindow(), "Chuyển Hợp đồng thành công", okMsg, null);
            }
            // Tải lại số liệu mới nhất của HĐ nguồn để người dùng thấy ngay số dư đã cập nhật
            selectSourceContract(src, mat.idVatTu());
            lblStatus.setText("✓ Chuyển thành công sang " + res.targetCount() + " HĐ đích.");
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            if (ex != null) ex.printStackTrace();
            String err = ex != null ? ex.getMessage() : "Lỗi không xác định";
            setBusy(false, "Lỗi chuyển HĐ: " + err);
            if (getDialogPane().getScene() != null) {
                Notification.showError(getDialogPane().getScene().getWindow(), "Lỗi chuyển Hợp đồng", err, null);
            }
        });
        executor.submit(task);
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

    private void setBusy(boolean busy, String msg) {
        btnExecute.setDisable(busy);
        btnAddTarget.setDisable(busy);
        cbSourceVatTu.setDisable(busy);
        if (msg != null) lblStatus.setText(msg);
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static BigDecimal parseDecimal(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String cleaned = raw.trim().replace(" ", "");
        if (cleaned.contains(",") && cleaned.contains(".")) {
            cleaned = cleaned.replace(",", "");
        } else if (cleaned.contains(",")) {
            cleaned = cleaned.matches("^-?\\d+,\\d{1,4}$") ? cleaned.replace(",", ".") : cleaned.replace(",", "");
        }
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseNonNegInt(String raw) {
        BigDecimal bd = parseDecimal(raw);
        if (bd == null || bd.compareTo(BigDecimal.ZERO) < 0) return 0;
        return bd.intValue();
    }

    private static final class TargetRow {
        final TargetContractCandidate target;
        BigDecimal slNhapChuyen;
        int slXuatChuyen;
        String ghiChu;

        TargetRow(TargetContractCandidate target, BigDecimal slNhapChuyen, int slXuatChuyen, String ghiChu) {
            this.target = target;
            this.slNhapChuyen = slNhapChuyen != null ? slNhapChuyen : BigDecimal.ZERO;
            this.slXuatChuyen = Math.max(0, slXuatChuyen);
            this.ghiChu = ghiChu == null ? "" : ghiChu;
        }
    }
}
