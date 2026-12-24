package com.stapimex.baobi.view;

import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class TheoDoiBaoBiFullView extends VBox {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.##");
    private static final PseudoClass THUNG_ROW_PSEUDO_CLASS = PseudoClass.getPseudoClass("thung-row");
    private static final PseudoClass GROUP_HEADER_PSEUDO_CLASS = PseudoClass.getPseudoClass("group-header-row");
    private static final PseudoClass GROUP_PAUSED_PSEUDO_CLASS = PseudoClass.getPseudoClass("group-paused-row");
    private static final PseudoClass GROUP_COMPLETED_PSEUDO_CLASS = PseudoClass.getPseudoClass("group-completed-row");
    private static final PseudoClass PAUSED_DATA_ROW_PSEUDO_CLASS = PseudoClass.getPseudoClass("paused-data-row");
    private static final PseudoClass REPEATED_GROUP_ROW_PSEUDO_CLASS = PseudoClass.getPseudoClass("repeated-group-row");
    private static final PseudoClass EMPTY_MATERIAL_ROW_PSEUDO_CLASS = PseudoClass.getPseudoClass("empty-material-row");
    private static final PseudoClass EMPTY_COUNT_PSEUDO_CLASS = PseudoClass.getPseudoClass("empty-count");

    // Bảng màu header giống ảnh Excel
    private static final String HDR_BLUE   = "#d9effc";
    private static final String HDR_YELLOW = "#ffff00";
    private static final String HDR_GREEN  = "#92d050";
    private static final String HDR_MINT   = "#e2efda";
    private static final String HDR_WHITE  = "#ffffff";

    private static final String TXT_DARK = "#0f172a";
    private static final String TXT_RED  = "#dc2626";

    private static final String TABLE_CSS = Base64.getEncoder().encodeToString((
            ".table-view .column-header-background {" +
                    "    -fx-background-color: #f1f5f9;" +
                    "    -fx-border-color: transparent transparent #64748b transparent;" +
                    "    -fx-border-width: 0 0 1 0;" +
                    "}" +
                    ".table-view .column-header, .table-view .filler {" +
                    "    -fx-padding: 0;" +
                    "    -fx-size: 56;" +
                    "    -fx-border-color: #64748b;" +
                    "    -fx-border-width: 0 0.5 0.5 0;" +
                    "}" +
                    ".table-view .column-header.hdr-blue { -fx-background-color: #d9effc; }" +
                    ".table-view .column-header.hdr-yellow { -fx-background-color: #ffff00; }" +
                    ".table-view .column-header.hdr-green { -fx-background-color: #92d050; }" +
                    ".table-view .column-header.hdr-mint { -fx-background-color: #e2efda; }" +
                    ".table-view .column-header.hdr-white { -fx-background-color: #ffffff; }" +
                    ".table-view .column-header > .label { -fx-padding: 0; }" +
                    ".table-view .show-hide-columns-button { -fx-background-color: #e2e8f0; }" +
                    ".frozen-table .scroll-bar:vertical {" +
                    "    -fx-pref-width: 0; -fx-min-width: 0; -fx-max-width: 0; -fx-opacity: 0; -fx-padding: 0;" +
                    "}" +
                    ".frozen-table .scroll-bar:vertical .increment-button," +
                    ".frozen-table .scroll-bar:vertical .decrement-button {" +
                    "    -fx-padding: 0; -fx-pref-width: 0; -fx-pref-height: 0;" +
                    "}" +
                    ".split-pane { -fx-padding: 0; -fx-background-color: transparent; }" +
                    ".split-pane > .split-pane-divider {" +
                    "    -fx-padding: 0 2 0 2; -fx-background-color: #0284c7; -fx-cursor: h-resize;" +
                    "}" +
                    ".table-view .table-cell {" +
                    "    -fx-background-color: transparent;" +
                    "    -fx-border-color: #cbd5e1;" +
                    "    -fx-border-width: 0 0.5 0.5 0;" +
                    "}" +
                    ".table-view .table-cell:empty { -fx-border-color: transparent; }" +
                    ".table-view .table-cell.num-cell { -fx-alignment: CENTER-RIGHT; }" +
                    ".table-view .table-cell.date-cell { -fx-alignment: CENTER; }" +
                    // === GROUP HEADER ROW (pure CSS nền liền mạch cho cả bảng phải không cần overlay!) ===
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:odd:group-header-row {" +
                    "    -color-cell-bg: #e0f2fe;" +
                    "    -color-cell-bg-odd: #e0f2fe;" +
                    "    -fx-background-color: #0284c7, #93c5fd, #e0f2fe;" +
                    "    -fx-background-insets: 0, 1.5 0 0 0, 1.5 0 1 0;" +
                    "    -fx-cursor: hand;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:hover," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:selected {" +
                    "    -fx-background-color: #0284c7, #60a5fa, #bae6fd;" +
                    "    -fx-background-insets: 0, 1.5 0 0 0, 1.5 0 1 0;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row > .table-cell {" +
                    "    -fx-border-color: transparent;" +
                    "}" +
                    // Tạm ngưng (vàng hổ phách nổi bật)
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:group-paused-row," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:odd:group-header-row:group-paused-row {" +
                    "    -color-cell-bg: #fef3c7;" +
                    "    -color-cell-bg-odd: #fef3c7;" +
                    "    -fx-background-color: #d97706, #f59e0b, #fef3c7;" +
                    "    -fx-background-insets: 0, 2 0 0 0, 2 0 1.5 0;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:group-paused-row:hover," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:group-paused-row:selected {" +
                    "    -fx-background-color: #b45309, #d97706, #fde68a;" +
                    "    -fx-background-insets: 0, 2 0 0 0, 2 0 1.5 0;" +
                    "}" +
                    // Đã hoàn thành (xanh lá)
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:group-completed-row," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:odd:group-header-row:group-completed-row {" +
                    "    -color-cell-bg: #dcfce7;" +
                    "    -color-cell-bg-odd: #dcfce7;" +
                    "    -fx-background-color: #16a34a, #86efac, #dcfce7;" +
                    "    -fx-background-insets: 0, 1.5 0 0 0, 1.5 0 1 0;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:group-completed-row:hover," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:group-header-row:group-completed-row:selected {" +
                    "    -fx-background-color: #15803d, #4ade80, #bbf7d0;" +
                    "    -fx-background-insets: 0, 1.5 0 0 0, 1.5 0 1 0;" +
                    "}" +
                    // === GROUP BANNER OVERLAY (chỉ gắn chữ trên bảng trái, style 100% qua CSS không gọi setStyle lúc cuộn) ===
                    ".group-banner-pane { -fx-background-color: transparent; }" +
                    ".group-toggle { -fx-text-fill: #0369a1; -fx-font-size: 11px; -fx-font-weight: bold; }" +
                    ".table-row-cell:group-paused-row .group-toggle { -fx-text-fill: #b45309; }" +
                    ".table-row-cell:group-completed-row .group-toggle { -fx-text-fill: #15803d; }" +
                    ".group-hd-pill {" +
                    "    -fx-background-color: #0369a1; -fx-text-fill: #ffffff;" +
                    "    -fx-font-weight: bold; -fx-font-size: 11.5px; -fx-padding: 2 8; -fx-background-radius: 4;" +
                    "}" +
                    ".table-row-cell:group-paused-row .group-hd-pill { -fx-background-color: #d97706; }" +
                    ".table-row-cell:group-completed-row .group-hd-pill { -fx-background-color: #15803d; }" +
                    ".group-kh-lbl { -fx-text-fill: #0f172a; -fx-font-weight: bold; -fx-font-size: 12px; }" +
                    ".group-hang-lbl { -fx-text-fill: #0c4a6e; -fx-font-weight: bold; -fx-font-size: 12px; }" +
                    ".group-brand-pill {" +
                    "    -fx-background-color: #f3e8ff; -fx-text-fill: #6b21a8;" +
                    "    -fx-border-color: #d8b4fe; -fx-border-radius: 4; -fx-background-radius: 4;" +
                    "    -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 1 7;" +
                    "}" +
                    ".group-qc-lbl { -fx-text-fill: #334155; -fx-font-size: 12px; }" +
                    ".group-size-lbl { -fx-text-fill: #1e293b; -fx-font-weight: bold; -fx-font-size: 12px; }" +
                    ".group-dot { -fx-text-fill: #64748b; -fx-font-weight: bold; }" +
                    ".group-count-pill {" +
                    "    -fx-background-color: #ffffff; -fx-text-fill: #0369a1;" +
                    "    -fx-border-color: #38bdf8; -fx-border-radius: 10; -fx-background-radius: 10;" +
                    "    -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 1 8;" +
                    "}" +
                    ".group-count-pill:empty-count {" +
                    "    -fx-background-color: #fef3c7; -fx-text-fill: #92400e; -fx-border-color: #f59e0b;" +
                    "}" +
                    ".group-status-badge {" +
                    "    -fx-text-fill: #ffffff; -fx-border-radius: 10; -fx-background-radius: 10;" +
                    "    -fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 1 8;" +
                    "}" +
                    ".table-row-cell:group-paused-row .group-status-badge {" +
                    "    -fx-background-color: #d97706; -fx-border-color: #b45309;" +
                    "}" +
                    ".table-row-cell:group-completed-row .group-status-badge {" +
                    "    -fx-background-color: #16a34a; -fx-border-color: #15803d;" +
                    "}" +
                    // === DATA ROW STYLES ===
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:paused-data-row," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:odd:paused-data-row {" +
                    "    -color-cell-bg: #fffbeb;" +
                    "    -color-cell-bg-odd: #fffbeb;" +
                    "    -fx-background-color: -color-cell-border, #fffbeb;" +
                    "    -fx-background-insets: 0, 0 0 1 0;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:odd:thung-row {" +
                    "    -color-cell-bg: #fdba74;" +
                    "    -color-cell-bg-odd: #fdba74;" +
                    "    -fx-background-color: -color-cell-border, #fdba74;" +
                    "    -fx-background-insets: 0, 0 0 1 0;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row > .table-cell {" +
                    "    -fx-background-color: transparent; -fx-text-fill: #0f172a;" +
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
                    "    -fx-background-color: transparent; -fx-text-fill: #0f172a;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:repeated-group-row > .table-cell.group-key-cell {" +
                    "    -fx-text-fill: #64748b;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:thung-row:repeated-group-row > .table-cell.group-key-cell {" +
                    "    -fx-text-fill: #475569;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:empty-material-row," +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:odd:empty-material-row {" +
                    "    -color-cell-bg: #fffbeb;" +
                    "    -color-cell-bg-odd: #fffbeb;" +
                    "    -fx-background-color: -color-cell-border, #fffbeb;" +
                    "    -fx-background-insets: 0, 0 0 1 0;" +
                    "}" +
                    ".table-view > .virtual-flow > .clipped-container > .sheet > .table-row-cell:filled:empty-material-row > .table-cell {" +
                    "    -fx-text-fill: #92400e; -fx-font-style: italic;" +
                    "}"
    ).getBytes(StandardCharsets.UTF_8));

    /**
     * Dòng hiển thị trong bảng: có thể là dòng tiêu đề nhóm hoặc dòng vật tư chi tiết.
     */
    public static final class DisplayRow {
        private final boolean groupHeader;
        private final String groupKey;
        private final String hopDong;
        private final String khachHang;
        private final String tenHang;
        private final String hieuBaoBi;
        private final String quiCach;
        private final String size;
        private final String trangThai;
        private final int materialCount;
        private final boolean expanded;
        private final boolean firstInGroup;
        private final TheoDoiBaoBiFull data;

        private DisplayRow(
                boolean groupHeader,
                String groupKey,
                String hopDong,
                String khachHang,
                String tenHang,
                String hieuBaoBi,
                String quiCach,
                String size,
                String trangThai,
                int materialCount,
                boolean expanded,
                boolean firstInGroup,
                TheoDoiBaoBiFull data
        ) {
            this.groupHeader = groupHeader;
            this.groupKey = groupKey;
            this.hopDong = hopDong;
            this.khachHang = khachHang;
            this.tenHang = tenHang;
            this.hieuBaoBi = hieuBaoBi;
            this.quiCach = quiCach;
            this.size = size;
            this.trangThai = trangThai;
            this.materialCount = materialCount;
            this.expanded = expanded;
            this.firstInGroup = firstInGroup;
            this.data = data;
        }

        public static DisplayRow groupHeader(
                String groupKey,
                TheoDoiBaoBiFull representative,
                int materialCount,
                boolean expanded
        ) {
            return new DisplayRow(
                    true,
                    groupKey,
                    trimSafe(representative.getHopDong()),
                    trimSafe(representative.getKhachHang()),
                    trimSafe(representative.getTenHang()),
                    trimSafe(representative.getHieuBaoBi()),
                    trimSafe(representative.getQuiCach()),
                    trimSafe(representative.getSize()),
                    trimSafe(representative.getTrangThai()),
                    materialCount,
                    expanded,
                    false,
                    representative
            );
        }

        public static DisplayRow dataRow(String groupKey, TheoDoiBaoBiFull data, boolean firstInGroup) {
            return new DisplayRow(
                    false,
                    groupKey,
                    trimSafe(data.getHopDong()),
                    trimSafe(data.getKhachHang()),
                    trimSafe(data.getTenHang()),
                    trimSafe(data.getHieuBaoBi()),
                    trimSafe(data.getQuiCach()),
                    trimSafe(data.getSize()),
                    trimSafe(data.getTrangThai()),
                    hasMaterial(data) ? 1 : 0,
                    true,
                    firstInGroup,
                    data
            );
        }

        public boolean isGroupHeader() { return groupHeader; }
        public String getGroupKey() { return groupKey; }
        public String getHopDong() { return hopDong; }
        public String getKhachHang() { return khachHang; }
        public String getTenHang() { return tenHang; }
        public String getHieuBaoBi() { return hieuBaoBi; }
        public String getQuiCach() { return quiCach; }
        public String getSize() { return size; }
        public String getTrangThai() { return trangThai; }
        public int getMaterialCount() { return materialCount; }
        public boolean isExpanded() { return expanded; }
        public boolean isFirstInGroup() { return firstInGroup; }
        public TheoDoiBaoBiFull getData() { return data; }
    }

    private final TextField txtKeyword = new TextField();
    private final ComboBox<String> cbKhachHang = new ComboBox<>();
    private final ComboBox<String> cbTrangThai = new ComboBox<>();
    private final ComboBox<Integer> cbLimit = new ComboBox<>();
    private final Button btnSearch = new Button("Tìm kiếm");
    private final Button btnRefresh = new Button("Làm mới");
    private final Button btnNhapVatTu = new Button("+ Nhập vật tư HĐ");
    private final Button btnDoiMaVatTu = new Button("🔄 Đổi mã VT");
    private final Button btnChuyenHd = new Button("🔀 Chuyển HĐ");
    private final Button btnExportCsv = new Button("Xuất CSV");
    private final CheckBox chkGroupByContract = new CheckBox("Nhóm theo HĐ");
    private final CheckBox chkPinColumns = new CheckBox("📌 Ghim 10 cột");
    private final Button btnExpandAll = new Button("Mở hết");
    private final Button btnCollapseAll = new Button("Thu gọn hết");
    private final Label lblSummary = new Label("0 dòng");

    private final TableView<DisplayRow> frozenTable = new TableView<>();
    private final TableView<DisplayRow> mainTable = new TableView<>();
    private final SplitPane tableSplitPane = new SplitPane();
    private final VBox tableHostBox = new VBox();
    private final Region frozenBottomSpacer = new Region();
    private final Region mainBottomSpacer = new Region();
    private final VBox frozenWrapper = new VBox();
    private final VBox mainWrapper = new VBox();

    private final List<TableColumn<DisplayRow, ?>> frozenPinnedColumns = new ArrayList<>();
    private final List<TableColumn<DisplayRow, ?>> mainFirstTenColumns = new ArrayList<>();
    private final List<TableColumn<DisplayRow, ?>> scrollableColumns = new ArrayList<>();
    private final List<Label> pinnedHeaderLabels = new ArrayList<>();
    private final DoubleProperty syncedHeaderHeight = new SimpleDoubleProperty(169);
    private final DoubleProperty frozenHScrollOffset = new SimpleDoubleProperty(0);
    private final DoubleProperty mainHScrollOffset = new SimpleDoubleProperty(0);

    private boolean mainHScrollBound = false;
    private boolean tablesSynced = false;
    private boolean syncingVScroll = false;
    private boolean suppressVScrollSync = false;
    private long vScrollSyncGen = 0;
    private boolean syncingSelection = false;
    private double savedDividerPosition = 0.58;
    private VirtualFlow<?> boundFrozenFlow;
    private VirtualFlow<?> boundMainFlow;
    private ScrollBar boundFrozenVBar;
    private ScrollBar boundMainVBar;
    private Runnable syncHeaderHeightsAction;
    private Runnable syncBottomSpacersAction;
    private Runnable syncFrozenVScrollFromMainAction;

    private final ObservableList<DisplayRow> displayItems = FXCollections.observableArrayList();
    private final List<TheoDoiBaoBiFull> allDataRows = new ArrayList<>();
    private final Set<String> collapsedGroups = new HashSet<>();
    private int currentGroupCount = 0;

    private TableColumn<DisplayRow, BigDecimal> colTlsx;
    private BiConsumer<Integer, TheoDoiBaoBiFull> onRowDoubleClick;

    private final Popup keywordPopup = new Popup();
    private final ListView<SearchSuggestion> lvKeywordSuggest = new ListView<>();
    private final List<SearchSuggestion> suggestionCatalog = new ArrayList<>();
    private boolean suppressKeywordPopup = false;
    private Runnable onKeywordSuggestionChosen;

    private record SearchSuggestion(String kind, String keywordValue, String primary, String brandTag, String secondary, String searchBlob) {}

    public TheoDoiBaoBiFullView() {
        setMinWidth(0);
        setSpacing(12);
        setPadding(new Insets(4));
        getChildren().addAll(buildFilterBar(), buildTableContainer());
        setupKeywordSuggestions();
    }

    /**
     * Khóa gom nhóm theo 6 trường: Hợp đồng - Tên khách hàng - Tên hàng - Nhãn hiệu bao bì - Qui cách - Size.
     */
    public static String buildGroupKey(TheoDoiBaoBiFull row) {
        if (row == null) {
            return "";
        }
        return normalizeKeyPart(row.getHopDong()) + "|"
                + normalizeKeyPart(row.getKhachHang()) + "|"
                + normalizeKeyPart(row.getTenHang()) + "|"
                + normalizeKeyPart(row.getHieuBaoBi()) + "|"
                + normalizeKeyPart(row.getQuiCach()) + "|"
                + normalizeKeyPart(row.getSize());
    }

    public static Map<String, List<TheoDoiBaoBiFull>> groupRowsByContractSpec(List<TheoDoiBaoBiFull> rows) {
        Map<String, List<TheoDoiBaoBiFull>> groups = new LinkedHashMap<>();
        if (rows == null || rows.isEmpty()) {
            return groups;
        }
        for (TheoDoiBaoBiFull row : rows) {
            if (row == null) continue;
            String key = buildGroupKey(row);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        return groups;
    }

    private static String normalizeKeyPart(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean hasMaterial(TheoDoiBaoBiFull row) {
        if (row == null) {
            return false;
        }
        return row.getIdVatTu() > 0
                || (row.getMaVatTu() != null && !row.getMaVatTu().isBlank());
    }

    public static boolean isVatTuThung(TheoDoiBaoBiFull row) {
        if (row == null) {
            return false;
        }
        String ten = row.getTenVatTu();
        if (ten != null) {
            String lower = ten.trim().toLowerCase(Locale.ROOT);
            if (lower.startsWith("thùng") || lower.startsWith("thung") || lower.startsWith("thïng")) {
                return true;
            }
        }
        String ma = row.getMaVatTu();
        if (ma != null) {
            String upper = ma.trim().toUpperCase(Locale.ROOT);
            if (upper.startsWith("VBBTH") || "THÙNG".equals(upper) || "THUNG".equals(upper)) {
                return true;
            }
        }
        return false;
    }

    private VBox buildFilterBar() {
        txtKeyword.setPromptText("Tìm hợp đồng, nhãn hiệu BB, tên hàng, mã/tên vật tư (VD: 26WOO033 TBS)...");
        txtKeyword.setMinWidth(140);
        txtKeyword.setPrefWidth(220);
        HBox.setHgrow(txtKeyword, Priority.ALWAYS);

        cbKhachHang.getItems().add("Tất cả");
        cbKhachHang.setValue("Tất cả");
        cbKhachHang.setMinWidth(120);
        cbKhachHang.setPrefWidth(180);

        cbTrangThai.getItems().addAll(TheoDoiBaoBiFullDao.FILTER_CHUA_HOAN_THANH, "Tất cả");
        cbTrangThai.setValue(TheoDoiBaoBiFullDao.FILTER_CHUA_HOAN_THANH);
        cbTrangThai.setMinWidth(145);
        cbTrangThai.setPrefWidth(190);

        cbLimit.getItems().addAll(0, 500, 1000, 200);
        cbLimit.setValue(0);
        cbLimit.setMinWidth(95);
        cbLimit.setPrefWidth(110);
        cbLimit.setCellFactory(lv -> createLimitCell());
        cbLimit.setButtonCell(createLimitCell());

        Label lblKh = noTruncLabel("Khách hàng:");
        Label lblTt = noTruncLabel("Trạng thái:");
        Label lblLim = noTruncLabel("Hiển thị:");

        HBox filterRow = new HBox(
                8,
                txtKeyword,
                lblKh, cbKhachHang,
                lblTt, cbTrangThai,
                lblLim, cbLimit
        );
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setMinWidth(0);

        btnSearch.setMinWidth(Region.USE_PREF_SIZE);
        btnSearch.setStyle("-fx-background-color: #0284c7; -fx-text-fill: #ffffff; -fx-font-weight: bold; "
                + "-fx-padding: 6 14; -fx-cursor: hand;");

        btnRefresh.setMinWidth(Region.USE_PREF_SIZE);
        btnRefresh.setStyle("-fx-padding: 6 12; -fx-cursor: hand;");

        btnNhapVatTu.setMinWidth(Region.USE_PREF_SIZE);
        btnNhapVatTu.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; -fx-font-weight: bold; "
                + "-fx-padding: 6 14; -fx-cursor: hand;");

        btnDoiMaVatTu.setMinWidth(Region.USE_PREF_SIZE);
        btnDoiMaVatTu.setStyle("-fx-background-color: #ea580c; -fx-text-fill: #ffffff; -fx-font-weight: bold; "
                + "-fx-padding: 6 14; -fx-cursor: hand;");

        btnChuyenHd.setMinWidth(Region.USE_PREF_SIZE);
        btnChuyenHd.setStyle("-fx-background-color: #7c3aed; -fx-text-fill: #ffffff; -fx-font-weight: bold; "
                + "-fx-padding: 6 14; -fx-cursor: hand;");

        btnExportCsv.setMinWidth(Region.USE_PREF_SIZE);
        btnExportCsv.setStyle("-fx-padding: 6 12; -fx-cursor: hand;");

        chkGroupByContract.setSelected(true);
        chkGroupByContract.setMinWidth(Region.USE_PREF_SIZE);
        chkGroupByContract.setStyle("-fx-font-weight: bold; -fx-text-fill: #0369a1; -fx-font-size: 12px;");
        chkGroupByContract.setTooltip(new Tooltip("Nhóm các vật tư theo Hợp đồng - Khách hàng - Tên hàng - Nhãn hiệu BB - Qui cách - Size"));
        chkGroupByContract.selectedProperty().addListener((obs, oldV, grouped) -> {
            btnExpandAll.setDisable(!grouped);
            btnCollapseAll.setDisable(!grouped);
            rebuildDisplayRows(null);
        });

        chkPinColumns.setSelected(true);
        chkPinColumns.setMinWidth(Region.USE_PREF_SIZE);
        chkPinColumns.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f766e; -fx-font-size: 12px;");
        chkPinColumns.setTooltip(new Tooltip("Ghim cố định 10 cột thông tin đầu (Tên hàng → Size) khi cuộn ngang sang phải. Kéo vạch xanh giữa bảng để chỉnh độ rộng."));
        chkPinColumns.selectedProperty().addListener((obs, oldV, pinned) -> applyPinnedMode(pinned));

        btnExpandAll.setMinWidth(Region.USE_PREF_SIZE);
        btnExpandAll.setStyle("-fx-padding: 5 10; -fx-font-size: 11.5px; -fx-cursor: hand;");
        btnExpandAll.setOnAction(e -> {
            collapsedGroups.clear();
            rebuildDisplayRows(null);
        });

        btnCollapseAll.setMinWidth(Region.USE_PREF_SIZE);
        btnCollapseAll.setStyle("-fx-padding: 5 10; -fx-font-size: 11.5px; -fx-cursor: hand;");
        btnCollapseAll.setOnAction(e -> {
            collapsedGroups.clear();
            for (TheoDoiBaoBiFull row : allDataRows) {
                collapsedGroups.add(buildGroupKey(row));
            }
            rebuildDisplayRows(null);
        });

        lblSummary.setMinWidth(Region.USE_PREF_SIZE);
        lblSummary.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a; "
                + "-fx-background-color: #f1f5f9; -fx-padding: 5 12; -fx-background-radius: 14; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 14;");

        FlowPane actionButtons = new FlowPane(
                8, 6,
                btnSearch,
                btnRefresh,
                btnNhapVatTu,
                btnDoiMaVatTu,
                btnChuyenHd,
                btnExportCsv,
                chkGroupByContract,
                chkPinColumns,
                btnExpandAll,
                btnCollapseAll
        );
        actionButtons.setAlignment(Pos.CENTER_LEFT);
        actionButtons.setRowValignment(VPos.CENTER);
        actionButtons.setMinWidth(0);
        actionButtons.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(actionButtons, Priority.ALWAYS);

        HBox actionRow = new HBox(10, actionButtons, lblSummary);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        actionRow.setMinWidth(0);

        VBox bar = new VBox(8, filterRow, actionRow);
        bar.setMinWidth(0);
        bar.setPadding(new Insets(10, 12, 10, 12));
        bar.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 10; "
                + "-fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        return bar;
    }

    private Label noTruncLabel(String text) {
        Label l = new Label(text);
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.setStyle("-fx-font-weight: bold; -fx-text-fill: #475569; -fx-font-size: 12px;");
        return l;
    }

    private ListCell<Integer> createLimitCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else if (item <= 0) {
                    setText("Tất cả");
                } else {
                    setText(NUM_FMT.format(item) + " dòng");
                }
            }
        };
    }

    @SuppressWarnings("unchecked")
    private VBox buildTableContainer() {
        String cssUrl = "data:text/css;base64," + TABLE_CSS;

        configureTable(frozenTable, true, cssUrl);
        frozenTable.getStyleClass().add("frozen-table");
        frozenTable.setStyle("-fx-border-color: #64748b; -fx-border-width: 1 0 1 1;");

        configureTable(mainTable, false, cssUrl);
        mainTable.setStyle("-fx-border-color: #64748b; -fx-border-width: 1 1 1 0;");

        // === 10 CỘT THÔNG TIN ĐẦU (tạo 2 bộ độc lập cho bảng ghim trái và bảng chính, không bao giờ di chuyển TableColumn/Label graphic qua lại giữa 2 TableView) ===
        frozenPinnedColumns.addAll(buildFirstTenColumns(true));
        mainFirstTenColumns.addAll(buildFirstTenColumns(false));
        for (Label lbl : pinnedHeaderLabels) {
            lbl.minHeightProperty().bind(syncedHeaderHeight);
            lbl.prefHeightProperty().bind(syncedHeaderHeight);
        }

        // === CÁC CỘT CUỘN NGANG BÊN PHẢI (APSX → SL Tồn kho Tổng) ===
        TableColumn<DisplayRow, ?> groupDot1 = buildDotGroup("Đợt 1",
                textCol("NGÀY", 95, TheoDoiBaoBiFull::getDot1Ngay, HDR_BLUE, TXT_DARK, false, false),
                numCol("SỐ LƯỢNG", 95, TheoDoiBaoBiFull::getDot1SoLuong, HDR_BLUE, TXT_DARK, false));

        TableColumn<DisplayRow, ?> groupDot2 = buildDotGroup("Đợt 2",
                textCol("NGÀY", 95, TheoDoiBaoBiFull::getDot2Ngay, HDR_BLUE, TXT_DARK, false, false),
                numCol("SỐ LƯỢNG", 95, TheoDoiBaoBiFull::getDot2SoLuong, HDR_BLUE, TXT_DARK, false));

        TableColumn<DisplayRow, ?> groupDot3 = buildDotGroup("Đợt 3",
                textCol("NGÀY", 95, TheoDoiBaoBiFull::getDot3Ngay, HDR_BLUE, TXT_DARK, false, false),
                numCol("SỐ LƯỢNG", 95, TheoDoiBaoBiFull::getDot3SoLuong, HDR_BLUE, TXT_DARK, false));

        TableColumn<DisplayRow, ?> groupNgayHd = new TableColumn<>();
        groupNgayHd.getStyleClass().add("hdr-blue");
        Label grpNgayHdr = headerLabel("NGÀY CÓ BAO BÌ THEO THÔNG TIN HỢP ĐỒNG\n(13)", HDR_BLUE, TXT_DARK, 570, 32);
        grpNgayHdr.prefWidthProperty().bind(
                groupDot1.widthProperty().add(groupDot2.widthProperty()).add(groupDot3.widthProperty())
        );
        groupNgayHd.setGraphic(grpNgayHdr);
        groupNgayHd.getColumns().addAll(List.of(groupDot1, groupDot2, groupDot3));

        colTlsx = numCol("TLSX\n(ẩn)", 100, TheoDoiBaoBiFull::getTlsx, HDR_BLUE, TXT_DARK, false);
        colTlsx.setVisible(false);

        scrollableColumns.addAll(List.of(
                numCol("APSX\n(10)", 95, TheoDoiBaoBiFull::getApsx, HDR_BLUE, TXT_DARK, false),
                numCol("SỐ LƯỢNG\nLÃNH THEO HĐ\n(12)", 120, TheoDoiBaoBiFull::getSoLuongLanhTheoHd, HDR_YELLOW, TXT_DARK, false),
                groupNgayHd,
                numCol("TỒN/ RÀ\nKIỂM\n(14)", 105, TheoDoiBaoBiFull::getTonRaKiem, HDR_GREEN, TXT_RED, false),
                numCol("NHẬP\n(15)", 95, TheoDoiBaoBiFull::getNhap, HDR_GREEN, TXT_RED, false),
                numCol("XUẤT\n(16)", 95, TheoDoiBaoBiFull::getXuat, HDR_GREEN, TXT_RED, false),
                numCol("SL Chuyển\nAn Phú\n(17)", 115, TheoDoiBaoBiFull::getSlChuyenAnPhu, HDR_WHITE, TXT_DARK, false),
                numCol("SL cần bao\ngói thêm\n(18)=(12)-(16)", 135, TheoDoiBaoBiFull::getSlThungCanBaoGoiThem, HDR_YELLOW, TXT_RED, false),
                numCol("SL cần nhận\nthêm\n(19)=(12)-(14)-(15)-(17)", 150, TheoDoiBaoBiFull::getSlThungCanNhanThem, HDR_WHITE, TXT_RED, false),
                numCol("SL Tồn kho\nXNTL", 115, TheoDoiBaoBiFull::getTonKhoVatTu, HDR_BLUE, TXT_RED, false),
                textCol("Chứng nhận\n(20)", 115, TheoDoiBaoBiFull::getChungNhan, HDR_WHITE, TXT_DARK, false, false),
                textCol("THỜI GIAN HOÀN\nTHÀNH\n(21)", 130, TheoDoiBaoBiFull::getThoiGianHoanThanh, HDR_BLUE, TXT_DARK, false, false),
                textCol("Chưa thay\nbao bì\n(22)", 105, TheoDoiBaoBiFull::getChuaThayBaoBi, HDR_WHITE, TXT_DARK, false, false),
                numCol("TỒN\nNGẬM\n(23)", 95, TheoDoiBaoBiFull::getTonNgam, HDR_MINT, TXT_RED, false),
                numCol("SL PHÂN BỔ\nMỚI\n(24)", 105, TheoDoiBaoBiFull::getSlPhanBoMoi, HDR_MINT, TXT_RED, false),
                numCol("SL PHÂN BỔ\n(25)", 105, TheoDoiBaoBiFull::getSlPhanBo, HDR_MINT, TXT_RED, false),
                numCol("LXH\n(26)", 85, TheoDoiBaoBiFull::getLxh, HDR_MINT, TXT_RED, false),
                numCol("TBB\n(27)", 85, TheoDoiBaoBiFull::getTbb, HDR_MINT, TXT_RED, false),
                numCol("KH\nPHÂN BỔ\n(28)", 95, TheoDoiBaoBiFull::getKhPhanBo, HDR_MINT, TXT_RED, false),
                numCol("TỔNG SL GỢI Ý\nLÃNH BB\n(29)", 130, TheoDoiBaoBiFull::getTongSlGoiYLanhBb, HDR_YELLOW, TXT_RED, false),
                numCol("SỐ LƯỢNG\nCẦN LẤY\n(30)", 105, TheoDoiBaoBiFull::getSoLuongCanLay, HDR_WHITE, TXT_DARK, false),
                textCol("LOẠI\nPHIẾU\n(31)", 95, TheoDoiBaoBiFull::getLoaiPhieu, HDR_WHITE, TXT_DARK, false, false),
                textCol("GHI CHÚ\n(32)", 220, TheoDoiBaoBiFull::getGhiChu, HDR_WHITE, TXT_DARK, false, false),
                numCol("SL Tồn kho Tổng", 125, TheoDoiBaoBiFull::getTonKhoTong, HDR_BLUE, TXT_RED, false),
                colTlsx
        ));

        // Cài đặt cột cố định 1 lần duy nhất cho từng bảng
        frozenTable.getColumns().setAll(frozenPinnedColumns);
        List<TableColumn<DisplayRow, ?>> allMainCols = new ArrayList<>(mainFirstTenColumns.size() + scrollableColumns.size());
        allMainCols.addAll(mainFirstTenColumns);
        allMainCols.addAll(scrollableColumns);
        mainTable.getColumns().setAll(allMainCols);

        // Đồng bộ lựa chọn dòng 2 chiều giữa bảng ghim trái và bảng cuộn phải (chỉ khi đang bật chế độ ghim)
        frozenTable.getSelectionModel().selectedIndexProperty().addListener((obs, oldIdx, newIdx) -> {
            if (syncingSelection || !chkPinColumns.isSelected()) return;
            syncingSelection = true;
            try {
                int idx = newIdx == null ? -1 : newIdx.intValue();
                if (idx >= 0 && idx < displayItems.size()) {
                    mainTable.getSelectionModel().select(idx);
                } else {
                    mainTable.getSelectionModel().clearSelection();
                }
            } finally {
                syncingSelection = false;
            }
        });
        mainTable.getSelectionModel().selectedIndexProperty().addListener((obs, oldIdx, newIdx) -> {
            if (syncingSelection || !chkPinColumns.isSelected()) return;
            syncingSelection = true;
            try {
                int idx = newIdx == null ? -1 : newIdx.intValue();
                if (idx >= 0 && idx < displayItems.size()) {
                    frozenTable.getSelectionModel().select(idx);
                } else {
                    frozenTable.getSelectionModel().clearSelection();
                }
            } finally {
                syncingSelection = false;
            }
        });

        setSpacerHeight(frozenBottomSpacer, 0);
        frozenBottomSpacer.setStyle("-fx-background-color: #f8fafc;");
        VBox.setVgrow(frozenTable, Priority.ALWAYS);
        frozenWrapper.getChildren().setAll(frozenTable, frozenBottomSpacer);
        frozenWrapper.setMinWidth(200);

        setSpacerHeight(mainBottomSpacer, 0);
        mainBottomSpacer.setStyle("-fx-background-color: #f8fafc;");
        VBox.setVgrow(mainTable, Priority.ALWAYS);
        mainWrapper.getChildren().setAll(mainTable, mainBottomSpacer);
        mainWrapper.setMinWidth(200);

        tableSplitPane.setOrientation(Orientation.HORIZONTAL);
        tableSplitPane.getStylesheets().add(cssUrl);
        tableSplitPane.setMinWidth(0);
        VBox.setVgrow(tableSplitPane, Priority.ALWAYS);

        tableHostBox.setMinWidth(0);
        tableHostBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 10; "
                + "-fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-padding: 6;");
        VBox.setVgrow(tableHostBox, Priority.ALWAYS);

        applyPinnedMode(true);

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                Platform.runLater(this::tryBindTableSynchronization);
            }
        });
        mainTable.skinProperty().addListener((obs, o, n) -> Platform.runLater(this::tryBindTableSynchronization));
        frozenTable.skinProperty().addListener((obs, o, n) -> Platform.runLater(this::tryBindTableSynchronization));

        return tableHostBox;
    }

    private List<TableColumn<DisplayRow, ?>> buildFirstTenColumns(boolean forFrozenTable) {
        return List.of(
                textCol("TÊN HÀNG\n(1)", 92, TheoDoiBaoBiFull::getTenHang, HDR_BLUE, TXT_DARK, true, forFrozenTable),
                textCol("N.HIỆU BAO BÌ\n(2)", 112, TheoDoiBaoBiFull::getHieuBaoBi, HDR_BLUE, TXT_DARK, true, forFrozenTable),
                textCol("MÃ VẬT TƯ\n(3)", 122, TheoDoiBaoBiFull::getMaVatTu, HDR_YELLOW, TXT_DARK, false, forFrozenTable),
                textCol("TÊN VẬT TƯ\n(4)", 205,
                        r -> hasMaterial(r) ? r.getTenVatTu() : "(Chưa có vật tư — nhấp đúp hoặc bấm '+ Nhập vật tư HĐ')",
                        HDR_YELLOW, TXT_DARK, false, forFrozenTable),
                textCol("ĐVT\n(5)", 48, TheoDoiBaoBiFull::getDvt, HDR_YELLOW, TXT_DARK, false, forFrozenTable),
                numCol("SL ĐỊNH MỨC", 72, TheoDoiBaoBiFull::getSoLuongTheoDinhMuc, HDR_YELLOW, TXT_DARK, forFrozenTable),
                textCol("KHÁCH HÀNG\n(6)", 112, TheoDoiBaoBiFull::getKhachHang, HDR_BLUE, TXT_DARK, true, forFrozenTable),
                textCol("HỢP ĐỒNG\n(7)", 108, TheoDoiBaoBiFull::getHopDong, HDR_BLUE, TXT_DARK, true, forFrozenTable),
                textCol("QUI CÁCH\n(8)", 95, TheoDoiBaoBiFull::getQuiCach, HDR_BLUE, TXT_DARK, true, forFrozenTable),
                textCol("SIZE\n(9)", 74, TheoDoiBaoBiFull::getSize, HDR_BLUE, TXT_DARK, true, forFrozenTable)
        );
    }

    private void configureTable(TableView<DisplayRow> tbl, boolean isFrozenSide, String cssUrl) {
        tbl.setMinWidth(0);
        tbl.setItems(displayItems);
        tbl.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        tbl.setFixedCellSize(30);
        tbl.setPlaceholder(new Label(isFrozenSide ? "Chưa có dữ liệu theo dõi." : ""));
        tbl.getStylesheets().add(cssUrl);
        tbl.setRowFactory(tv -> new GroupedTableRow(isFrozenSide));
    }

    private void applyPinnedMode(boolean pinned) {
        if (pinned) {
            tableHostBox.getChildren().clear();
            for (TableColumn<DisplayRow, ?> col : mainFirstTenColumns) {
                col.setVisible(false);
            }
            mainTable.setStyle("-fx-border-color: #64748b; -fx-border-width: 1 1 1 0;");
            if (!frozenWrapper.getChildren().contains(frozenTable)) {
                frozenWrapper.getChildren().setAll(frozenTable, frozenBottomSpacer);
            }
            if (!mainWrapper.getChildren().contains(mainTable)) {
                mainWrapper.getChildren().setAll(mainTable, mainBottomSpacer);
            }
            tableSplitPane.getItems().setAll(frozenWrapper, mainWrapper);
            tableHostBox.getChildren().setAll(tableSplitPane);
            VBox.setVgrow(tableSplitPane, Priority.ALWAYS);

            syncingSelection = true;
            try {
                int selIdx = mainTable.getSelectionModel().getSelectedIndex();
                if (selIdx >= 0 && selIdx < displayItems.size()) {
                    frozenTable.getSelectionModel().select(selIdx);
                } else {
                    frozenTable.getSelectionModel().clearSelection();
                }
            } finally {
                syncingSelection = false;
            }

            suppressVScrollSync = true;
            final long gen = ++vScrollSyncGen;
            Platform.runLater(() -> {
                if (gen != vScrollSyncGen) {
                    return;
                }
                tableSplitPane.setDividerPositions(savedDividerPosition);
                tryBindTableSynchronization();
                if (syncHeaderHeightsAction != null) {
                    syncHeaderHeightsAction.run();
                }
                if (syncBottomSpacersAction != null) {
                    syncBottomSpacersAction.run();
                }
                try {
                    mainTable.applyCss();
                    mainTable.layout();
                    frozenTable.applyCss();
                    frozenTable.layout();
                    forceSyncFrozenToMainExact();
                } finally {
                    suppressVScrollSync = false;
                }
                frozenTable.refresh();
                mainTable.refresh();
                Platform.runLater(() -> {
                    if (gen == vScrollSyncGen && chkPinColumns.isSelected()) {
                        forceSyncFrozenToMainExact();
                    }
                });
            });
        } else {
            ++vScrollSyncGen;
            suppressVScrollSync = false;
            double[] divs = tableSplitPane.getDividerPositions();
            if (divs != null && divs.length > 0 && divs[0] > 0.1 && divs[0] < 0.9) {
                savedDividerPosition = divs[0];
            }
            tableHostBox.getChildren().clear();
            tableSplitPane.getItems().clear();
            setSpacerHeight(frozenBottomSpacer, 0);
            setSpacerHeight(mainBottomSpacer, 0);

            for (TableColumn<DisplayRow, ?> col : mainFirstTenColumns) {
                col.setVisible(true);
            }
            mainTable.setStyle("-fx-border-color: #64748b; -fx-border-width: 1;");
            if (!mainWrapper.getChildren().contains(mainTable)) {
                mainWrapper.getChildren().setAll(mainTable, mainBottomSpacer);
            }
            tableHostBox.getChildren().setAll(mainWrapper);
            VBox.setVgrow(mainWrapper, Priority.ALWAYS);

            Platform.runLater(() -> {
                tryBindTableSynchronization();
                ScrollBar mainHBar = findScrollBar(mainTable, Orientation.HORIZONTAL);
                if (mainHBar != null) {
                    mainHBar.setValue(0);
                    mainHScrollOffset.set(0);
                }
                mainTable.refresh();
            });
        }
        mainTable.refresh();
        frozenTable.refresh();
    }

    private void tryBindTableSynchronization() {
        if (!mainHScrollBound) {
            ScrollBar mainHBar = findScrollBar(mainTable, Orientation.HORIZONTAL);
            if (mainHBar != null) {
                mainHScrollBound = true;
                mainHScrollOffset.set(Math.max(0.0, mainHBar.getValue()));
                mainHBar.valueProperty().addListener((obs, o, n) ->
                        mainHScrollOffset.set(n == null ? 0.0 : Math.max(0.0, n.doubleValue())));
            }
        }

        if (tablesSynced || !chkPinColumns.isSelected()) {
            return;
        }
        ScrollBar frozenVBar = findScrollBar(frozenTable, Orientation.VERTICAL);
        ScrollBar mainVBar = findScrollBar(mainTable, Orientation.VERTICAL);
        ScrollBar frozenHBar = findScrollBar(frozenTable, Orientation.HORIZONTAL);
        ScrollBar mainHBar = findScrollBar(mainTable, Orientation.HORIZONTAL);
        VirtualFlow<?> frozenFlow = findVirtualFlow(frozenTable);
        VirtualFlow<?> mainFlow = findVirtualFlow(mainTable);
        Region mainHdr = (Region) mainTable.lookup(".column-header-background");
        Region frozenHdr = (Region) frozenTable.lookup(".column-header-background");

        if (frozenVBar == null || mainVBar == null || frozenFlow == null || mainFlow == null
                || mainHdr == null || frozenHdr == null) {
            return;
        }
        tablesSynced = true;
        boundFrozenFlow = frozenFlow;
        boundMainFlow = mainFlow;
        boundFrozenVBar = frozenVBar;
        boundMainVBar = mainVBar;

        if (frozenHBar != null) {
            frozenHScrollOffset.set(Math.max(0.0, frozenHBar.getValue()));
            frozenHBar.valueProperty().addListener((obs, o, n) ->
                    frozenHScrollOffset.set(n == null ? 0.0 : Math.max(0.0, n.doubleValue())));
        }

        syncHeaderHeightsAction = () -> {
            if (!chkPinColumns.isSelected()) return;
            double h = mainHdr.getHeight();
            if (h > 40) {
                if (Math.abs(syncedHeaderHeight.get() - h) > 0.5) {
                    syncedHeaderHeight.set(h);
                }
                if (Math.abs(frozenHdr.getPrefHeight() - h) > 0.5) {
                    frozenHdr.setMinHeight(h);
                    frozenHdr.setPrefHeight(h);
                    frozenHdr.setMaxHeight(h);
                }
            }
        };
        mainHdr.heightProperty().addListener((obs, o, n) -> syncHeaderHeightsAction.run());
        syncHeaderHeightsAction.run();

        syncFrozenVScrollFromMainAction = this::forceSyncFrozenToMainExact;

        frozenVBar.valueProperty().addListener((obs, oldV, newV) -> {
            if (syncingVScroll || suppressVScrollSync || !chkPinColumns.isSelected()) return;
            double v = newV.doubleValue();
            if (Math.abs(mainVBar.getValue() - v) < 1e-6) return;
            syncingVScroll = true;
            try {
                mainVBar.setValue(v);
            } finally {
                syncingVScroll = false;
            }
        });
        mainVBar.valueProperty().addListener((obs, oldV, newV) -> {
            if (syncingVScroll || suppressVScrollSync || !chkPinColumns.isSelected()) return;
            double v = newV.doubleValue();
            if (Math.abs(frozenVBar.getValue() - v) < 1e-6) return;
            syncingVScroll = true;
            try {
                frozenVBar.setValue(v);
            } finally {
                syncingVScroll = false;
            }
        });

        if (frozenHBar != null && mainHBar != null) {
            syncBottomSpacersAction = () -> {
                if (!chkPinColumns.isSelected()) {
                    setSpacerHeight(frozenBottomSpacer, 0);
                    setSpacerHeight(mainBottomSpacer, 0);
                    return;
                }
                double fH = frozenHBar.isVisible() ? frozenHBar.getHeight() : 0.0;
                double mH = mainHBar.isVisible() ? mainHBar.getHeight() : 0.0;
                setSpacerHeight(frozenBottomSpacer, Math.max(0.0, mH - fH));
                setSpacerHeight(mainBottomSpacer, Math.max(0.0, fH - mH));
            };
            frozenHBar.visibleProperty().addListener((obs, o, n) -> syncBottomSpacersAction.run());
            frozenHBar.heightProperty().addListener((obs, o, n) -> syncBottomSpacersAction.run());
            mainHBar.visibleProperty().addListener((obs, o, n) -> syncBottomSpacersAction.run());
            mainHBar.heightProperty().addListener((obs, o, n) -> syncBottomSpacersAction.run());
            syncBottomSpacersAction.run();
        }
    }

    private static void setSpacerHeight(Region spacer, double h) {
        if (Math.abs(spacer.getPrefHeight() - h) < 0.5) return;
        spacer.setMinHeight(h);
        spacer.setPrefHeight(h);
        spacer.setMaxHeight(h);
    }

    private static VirtualFlow<?> findVirtualFlow(TableView<?> tbl) {
        Node node = tbl.lookup(".virtual-flow");
        return (node instanceof VirtualFlow<?> vf) ? vf : null;
    }

    /**
     * Căn chỉnh chính xác đến từng pixel vị trí cuộn dọc của bảng ghim trái theo bảng chính.
     * Tránh lệch dòng khi số lượng dòng (cellCount) thay đổi đột ngột (bỏ/bật nhóm, thu gọn/mở rộng).
     */
    private void forceSyncFrozenToMainExact() {
        if (!chkPinColumns.isSelected()) {
            return;
        }
        VirtualFlow<?> frozenFlow = boundFrozenFlow != null ? boundFrozenFlow : findVirtualFlow(frozenTable);
        VirtualFlow<?> mainFlow = boundMainFlow != null ? boundMainFlow : findVirtualFlow(mainTable);
        if (frozenFlow == null || mainFlow == null) {
            return;
        }
        if (displayItems.isEmpty()) {
            return;
        }
        syncingVScroll = true;
        try {
            IndexedCell<?> mainFirst = mainFlow.getFirstVisibleCell();
            if (mainFirst != null && mainFirst.getIndex() >= 0 && mainFirst.getIndex() < displayItems.size()) {
                int idx = mainFirst.getIndex();
                double mainTopY = mainFirst.getLayoutY();
                frozenFlow.scrollToTop(idx);
                frozenTable.layout();
                IndexedCell<?> frozenFirst = frozenFlow.getFirstVisibleCell();
                if (frozenFirst != null) {
                    double cellSize = frozenTable.getFixedCellSize() > 0 ? frozenTable.getFixedCellSize() : 30.0;
                    double delta = (idx - frozenFirst.getIndex()) * cellSize + (frozenFirst.getLayoutY() - mainTopY);
                    if (Math.abs(delta) > 0.5) {
                        frozenFlow.scrollPixels(delta);
                        frozenTable.layout();
                    }
                }
            } else if (boundFrozenVBar != null && boundMainVBar != null) {
                double v = Math.max(boundFrozenVBar.getMin(), Math.min(boundFrozenVBar.getMax(), boundMainVBar.getValue()));
                frozenFlow.setPosition(v);
                boundFrozenVBar.setValue(v);
            }
        } finally {
            syncingVScroll = false;
        }
    }

    private void scrollBothTablesToTop(int index) {
        if (displayItems.isEmpty()) {
            return;
        }
        int clamped = Math.max(0, Math.min(index, displayItems.size() - 1));
        VirtualFlow<?> mainFlow = boundMainFlow != null ? boundMainFlow : findVirtualFlow(mainTable);
        VirtualFlow<?> frozenFlow = boundFrozenFlow != null ? boundFrozenFlow : findVirtualFlow(frozenTable);
        syncingVScroll = true;
        try {
            if (mainFlow != null) {
                mainFlow.scrollToTop(clamped);
                mainTable.layout();
            } else {
                mainTable.scrollTo(clamped);
            }
            if (chkPinColumns.isSelected()) {
                if (frozenFlow != null) {
                    frozenFlow.scrollToTop(clamped);
                    frozenTable.layout();
                } else {
                    frozenTable.scrollTo(clamped);
                }
            }
        } finally {
            syncingVScroll = false;
        }
        if (chkPinColumns.isSelected()) {
            forceSyncFrozenToMainExact();
        }
    }

    private static ScrollBar findScrollBar(TableView<?> tbl, Orientation orientation) {
        for (Node node : tbl.lookupAll(".scroll-bar")) {
            if (node instanceof ScrollBar sb && sb.getOrientation() == orientation) {
                return sb;
            }
        }
        return null;
    }

    /**
     * TableRow tối ưu hiệu năng cao (60fps khi cuộn):
     * - Không gọi setStyle(...) trong updateItem (100% dùng CSS class & pseudo-class biên dịch sẵn).
     * - Không gọi toFront()/toBack() dư thừa gây rebuild cây layout mỗi khung hình.
     * - Bảng phải (khi đang ghim cột) KHÔNG khởi tạo overlay banner — vẽ nền thanh nhóm bằng CSS thuần.
     */
    private final class GroupedTableRow extends TableRow<DisplayRow> {
        private final boolean isFrozenSide;

        // Khởi tạo lười (lazy) chỉ khi dòng thực sự cần hiện chữ tiêu đề nhóm
        private Label lblToggle;
        private Label lblHopDong;
        private Label lblKhachHang;
        private Label lblTenHang;
        private Label lblHieuBaoBi;
        private Label lblQuiCach;
        private Label lblSize;
        private Label lblCount;
        private Label lblTrangThaiBadge;
        private HBox bannerContent;
        private StackPane groupBanner;
        private boolean bannerAttached = false;

        GroupedTableRow(boolean isFrozenSide) {
            this.isFrozenSide = isFrozenSide;

            setOnMouseClicked(e -> {
                DisplayRow it = getItem();
                if (isEmpty() || it == null) {
                    return;
                }
                if (it.isGroupHeader()) {
                    if (e.getClickCount() == 1) {
                        toggleGroup(it.getGroupKey());
                    }
                    return;
                }
                if (e.getClickCount() == 2 && onRowDoubleClick != null) {
                    onRowDoubleClick.accept(getIndex(), it.getData());
                }
            });
        }

        private void ensureBannerCreated() {
            if (groupBanner != null) {
                return;
            }
            lblToggle = new Label("▼");
            lblToggle.setMinWidth(16);
            lblToggle.getStyleClass().add("group-toggle");

            lblHopDong = new Label();
            lblHopDong.getStyleClass().add("group-hd-pill");

            lblKhachHang = new Label();
            lblKhachHang.getStyleClass().add("group-kh-lbl");

            lblTenHang = new Label();
            lblTenHang.getStyleClass().add("group-hang-lbl");

            lblHieuBaoBi = new Label();
            lblHieuBaoBi.getStyleClass().add("group-brand-pill");

            lblQuiCach = new Label();
            lblQuiCach.getStyleClass().add("group-qc-lbl");

            lblSize = new Label();
            lblSize.getStyleClass().add("group-size-lbl");

            lblCount = new Label();
            lblCount.getStyleClass().add("group-count-pill");

            lblTrangThaiBadge = new Label();
            lblTrangThaiBadge.getStyleClass().add("group-status-badge");

            bannerContent = new HBox(
                    8,
                    lblToggle,
                    lblHopDong,
                    lblKhachHang,
                    dotSep(),
                    lblTenHang,
                    lblHieuBaoBi,
                    dotSep(),
                    lblQuiCach,
                    dotSep(),
                    lblSize,
                    lblCount,
                    lblTrangThaiBadge
            );
            bannerContent.setAlignment(Pos.CENTER_LEFT);
            bannerContent.setPadding(new Insets(0, 12, 0, 10));
            bannerContent.setMouseTransparent(true);

            groupBanner = new StackPane(bannerContent);
            groupBanner.getStyleClass().add("group-banner-pane");
            groupBanner.setAlignment(Pos.CENTER_LEFT);
            groupBanner.setMouseTransparent(false);
            groupBanner.setManaged(false);
            groupBanner.setVisible(false);
            groupBanner.setOnMouseClicked(e -> {
                DisplayRow it = getItem();
                if (!isEmpty() && it != null && it.isGroupHeader() && e.getClickCount() == 1) {
                    toggleGroup(it.getGroupKey());
                    e.consume();
                }
            });

            DoubleProperty hScrollProp = isFrozenSide ? frozenHScrollOffset : mainHScrollOffset;
            hScrollProp.addListener((obs, oldV, newV) -> {
                if (groupBanner != null && groupBanner.isVisible()) {
                    double tx = newV == null ? 0.0 : Math.max(0.0, newV.doubleValue());
                    if (Math.abs(bannerContent.getTranslateX() - tx) > 0.5) {
                        bannerContent.setTranslateX(tx);
                    }
                }
            });
        }

        private Label dotSep() {
            Label sep = new Label("•");
            sep.getStyleClass().add("group-dot");
            return sep;
        }

        private boolean needsBannerText() {
            return isFrozenSide || !chkPinColumns.isSelected();
        }

        @Override
        protected void updateItem(DisplayRow item, boolean empty) {
            super.updateItem(item, empty);
            boolean isHeader = !empty && item != null && item.isGroupHeader();
            String tt = (!empty && item != null) ? item.getTrangThai() : "";
            boolean isPaused = "tam_ngung".equalsIgnoreCase(tt);
            boolean isCompleted = "da_hoan_thanh".equalsIgnoreCase(tt);
            boolean isEmptyMat = !empty && item != null && !isHeader && !hasMaterial(item.getData());
            boolean isThung = !empty && item != null && !isHeader && !isEmptyMat && isVatTuThung(item.getData());
            boolean isPausedData = !empty && item != null && !isHeader && !isThung && isPaused;
            boolean isRepeated = !empty && item != null && !isHeader
                    && chkGroupByContract.isSelected() && !item.isFirstInGroup();

            pseudoClassStateChanged(GROUP_HEADER_PSEUDO_CLASS, isHeader);
            pseudoClassStateChanged(GROUP_PAUSED_PSEUDO_CLASS, isHeader && isPaused);
            pseudoClassStateChanged(GROUP_COMPLETED_PSEUDO_CLASS, isHeader && isCompleted);
            pseudoClassStateChanged(PAUSED_DATA_ROW_PSEUDO_CLASS, isPausedData);
            pseudoClassStateChanged(EMPTY_MATERIAL_ROW_PSEUDO_CLASS, isEmptyMat);
            pseudoClassStateChanged(THUNG_ROW_PSEUDO_CLASS, isThung);
            pseudoClassStateChanged(REPEATED_GROUP_ROW_PSEUDO_CLASS, isRepeated);

            boolean showBanner = isHeader && needsBannerText();
            if (showBanner) {
                ensureBannerCreated();
                lblToggle.setText(item.isExpanded() ? "▼" : "▶");
                lblHopDong.setText("HĐ: " + valueOrDash(item.getHopDong()));
                lblKhachHang.setText("KH: " + valueOrDash(item.getKhachHang()));
                lblTenHang.setText("Hàng: " + valueOrDash(item.getTenHang()));

                boolean hasBrand = item.getHieuBaoBi() != null && !item.getHieuBaoBi().isBlank();
                if (hasBrand) {
                    lblHieuBaoBi.setText("Nhãn: " + item.getHieuBaoBi());
                }
                if (lblHieuBaoBi.isVisible() != hasBrand) {
                    lblHieuBaoBi.setVisible(hasBrand);
                    lblHieuBaoBi.setManaged(hasBrand);
                }

                lblQuiCach.setText("QC: " + valueOrDash(item.getQuiCach()));
                lblSize.setText("Size: " + valueOrDash(item.getSize()));

                boolean noMat = item.getMaterialCount() == 0;
                lblCount.setText(noMat ? "Chưa có vật tư" : (item.getMaterialCount() + " vật tư"));
                lblCount.pseudoClassStateChanged(EMPTY_COUNT_PSEUDO_CLASS, noMat);

                boolean showStatus = isCompleted || isPaused;
                if (showStatus) {
                    lblTrangThaiBadge.setText(isCompleted ? "✓ Đã hoàn thành" : "⏸ Tạm ngưng");
                }
                if (lblTrangThaiBadge.isVisible() != showStatus) {
                    lblTrangThaiBadge.setVisible(showStatus);
                    lblTrangThaiBadge.setManaged(showStatus);
                }

                attachBannerIfNeeded();
                if (!groupBanner.isVisible()) {
                    groupBanner.setVisible(true);
                }
                groupBanner.setMouseTransparent(false);
                double tx = Math.max(0.0, (isFrozenSide ? frozenHScrollOffset : mainHScrollOffset).get());
                if (Math.abs(bannerContent.getTranslateX() - tx) > 0.5) {
                    bannerContent.setTranslateX(tx);
                }
                groupBanner.resizeRelocate(0, 0, getWidth(), getHeight());
            } else if (groupBanner != null) {
                if (groupBanner.isVisible()) {
                    groupBanner.setVisible(false);
                }
                groupBanner.setMouseTransparent(true);
            }
        }

        private void attachBannerIfNeeded() {
            var children = getChildren();
            if (!bannerAttached || !children.contains(groupBanner)) {
                children.add(groupBanner);
                bannerAttached = true;
            } else if (children.get(children.size() - 1) != groupBanner) {
                groupBanner.toFront();
            }
        }

        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            if (groupBanner == null) {
                return;
            }
            DisplayRow item = getItem();
            boolean showBanner = !isEmpty() && item != null && item.isGroupHeader() && needsBannerText();
            if (showBanner) {
                attachBannerIfNeeded();
                if (!groupBanner.isVisible()) {
                    groupBanner.setVisible(true);
                }
                groupBanner.setMouseTransparent(false);
                groupBanner.resizeRelocate(0, 0, getWidth(), getHeight());
                double tx = Math.max(0.0, (isFrozenSide ? frozenHScrollOffset : mainHScrollOffset).get());
                if (Math.abs(bannerContent.getTranslateX() - tx) > 0.5) {
                    bannerContent.setTranslateX(tx);
                }
            } else if (groupBanner.isVisible()) {
                groupBanner.setVisible(false);
                groupBanner.setMouseTransparent(true);
            }
        }
    }

    private static String valueOrDash(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }

    private void toggleGroup(String groupKey) {
        if (groupKey == null) {
            return;
        }
        if (!collapsedGroups.remove(groupKey)) {
            collapsedGroups.add(groupKey);
        }
        rebuildDisplayRows(null);
    }

    private TableColumn<DisplayRow, ?> buildDotGroup(
            String title,
            TableColumn<DisplayRow, String> ngayCol,
            TableColumn<DisplayRow, BigDecimal> slCol
    ) {
        TableColumn<DisplayRow, ?> group = new TableColumn<>();
        group.getStyleClass().add("hdr-blue");
        Label grpHdr = headerLabel(title, HDR_BLUE, TXT_DARK, 190, 28);
        grpHdr.prefWidthProperty().bind(ngayCol.widthProperty().add(slCol.widthProperty()));
        group.setGraphic(grpHdr);
        group.getColumns().addAll(List.of(ngayCol, slCol));
        return group;
    }

    private Label headerLabel(String text, String bgHex, String textHex, double width, double height) {
        String cleanTitle = text.replace("\n", " ").replaceAll("\\s+", " ").trim();

        Label lbl = new Label(text);
        lbl.setWrapText(true);
        lbl.setAlignment(Pos.CENTER);
        lbl.setPrefWidth(width);
        lbl.setMinHeight(height);
        lbl.setPrefHeight(height);
        lbl.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        lbl.setStyle("-fx-background-color: " + bgHex + ";"
                + "-fx-text-fill: " + textHex + ";"
                + "-fx-font-weight: bold;"
                + "-fx-font-size: 11px;"
                + "-fx-padding: 4 3 4 3;");

        lbl.setOnMouseEntered(ev -> {
            if (lbl.getTooltip() == null) {
                Tooltip tip = new Tooltip(cleanTitle);
                tip.setWrapText(true);
                tip.setMaxWidth(420);
                tip.setShowDelay(Duration.millis(200));
                tip.setShowDuration(Duration.seconds(15));
                lbl.setTooltip(tip);
            }
        });
        return lbl;
    }

    private static void installLazyTooltip(TableCell<?, ?> cell, String text) {
        if (text == null || text.isBlank()) {
            if (cell.getTooltip() != null) {
                cell.setTooltip(null);
            }
            return;
        }
        Tooltip tip = cell.getTooltip();
        if (tip == null) {
            tip = new Tooltip(text);
            tip.setWrapText(true);
            tip.setMaxWidth(480);
            tip.setShowDelay(Duration.millis(200));
            tip.setShowDuration(Duration.seconds(15));
            cell.setTooltip(tip);
        } else if (!text.equals(tip.getText())) {
            tip.setText(text);
        }
    }

    private static String headerStyleClass(String headerBg) {
        if (HDR_BLUE.equalsIgnoreCase(headerBg)) return "hdr-blue";
        if (HDR_YELLOW.equalsIgnoreCase(headerBg)) return "hdr-yellow";
        if (HDR_GREEN.equalsIgnoreCase(headerBg)) return "hdr-green";
        if (HDR_MINT.equalsIgnoreCase(headerBg)) return "hdr-mint";
        return "hdr-white";
    }

    private TableColumn<DisplayRow, String> textCol(
            String title, double width, Function<TheoDoiBaoBiFull, String> getter,
            String headerBg, String headerText, boolean isGroupKeyColumn, boolean isPinnedColumn
    ) {
        TableColumn<DisplayRow, String> col = new TableColumn<>();
        col.setPrefWidth(width);
        col.setSortable(false);
        col.getStyleClass().add(headerStyleClass(headerBg));
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        if (isPinnedColumn) {
            pinnedHeaderLabels.add(hdr);
        }
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> {
            DisplayRow dr = c.getValue();
            if (dr == null || dr.isGroupHeader() || dr.getData() == null) {
                return new ConstValue<>(null);
            }
            return new ConstValue<>(getter.apply(dr.getData()));
        });
        col.setCellFactory(c -> new TableCell<>() {
            {
                if (isGroupKeyColumn) {
                    getStyleClass().add("group-key-cell");
                }
                setOnMouseEntered(ev -> {
                    String val = getItem();
                    installLazyTooltip(this, (isEmpty() || val == null || val.isBlank()) ? null : val);
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                String next = (empty || item == null) ? "" : item;
                if (!next.equals(getText())) {
                    setText(next);
                }
                if (next.isEmpty() && getTooltip() != null) {
                    setTooltip(null);
                }
            }
        });
        return col;
    }

    private TableColumn<DisplayRow, BigDecimal> numCol(
            String title, double width, Function<TheoDoiBaoBiFull, BigDecimal> getter,
            String headerBg, String headerText, boolean isPinnedColumn
    ) {
        TableColumn<DisplayRow, BigDecimal> col = new TableColumn<>();
        col.setPrefWidth(width);
        col.setSortable(false);
        col.getStyleClass().add(headerStyleClass(headerBg));
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        if (isPinnedColumn) {
            pinnedHeaderLabels.add(hdr);
        }
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> {
            DisplayRow dr = c.getValue();
            if (dr == null || dr.isGroupHeader() || dr.getData() == null) {
                return new ConstValue<>(null);
            }
            return new ConstValue<>(getter.apply(dr.getData()));
        });
        col.setCellFactory(c -> new TableCell<>() {
            {
                getStyleClass().add("num-cell");
                setOnMouseEntered(ev -> {
                    BigDecimal val = getItem();
                    if (isEmpty() || val == null) {
                        installLazyTooltip(this, null);
                    } else {
                        String txt = getText();
                        installLazyTooltip(this, txt + "  (raw: " + val.toPlainString() + ")");
                    }
                });
            }

            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                String next = (empty || item == null) ? "" : NUM_FMT.format(item);
                if (!next.equals(getText())) {
                    setText(next);
                }
                if (next.isEmpty() && getTooltip() != null) {
                    setTooltip(null);
                }
            }
        });
        return col;
    }

    @SuppressWarnings("unused")
    private TableColumn<DisplayRow, LocalDate> dateCol(
            String title, double width, Function<TheoDoiBaoBiFull, LocalDate> getter,
            String headerBg, String headerText
    ) {
        TableColumn<DisplayRow, LocalDate> col = new TableColumn<>();
        col.setPrefWidth(width);
        col.setSortable(false);
        col.getStyleClass().add(headerStyleClass(headerBg));
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> {
            DisplayRow dr = c.getValue();
            if (dr == null || dr.isGroupHeader() || dr.getData() == null) {
                return new ConstValue<>(null);
            }
            return new ConstValue<>(getter.apply(dr.getData()));
        });
        col.setCellFactory(c -> new TableCell<>() {
            {
                getStyleClass().add("date-cell");
                setOnMouseEntered(ev -> {
                    LocalDate val = getItem();
                    installLazyTooltip(this, (isEmpty() || val == null) ? null : getText());
                });
            }

            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                String next = (empty || item == null) ? "" : DATE_FMT.format(item);
                if (!next.equals(getText())) {
                    setText(next);
                }
                if (next.isEmpty() && getTooltip() != null) {
                    setTooltip(null);
                }
            }
        });
        return col;
    }

    private record ConstValue<T>(T value) implements ObservableValue<T> {
        @Override
        public void addListener(ChangeListener<? super T> listener) {
        }

        @Override
        public void removeListener(ChangeListener<? super T> listener) {
        }

        @Override
        public void addListener(InvalidationListener listener) {
        }

        @Override
        public void removeListener(InvalidationListener listener) {
        }

        @Override
        public T getValue() {
            return value;
        }
    }

    public void setOnRowDoubleClick(BiConsumer<Integer, TheoDoiBaoBiFull> handler) {
        this.onRowDoubleClick = handler;
    }

    public void setOnKeywordSuggestionChosen(Runnable handler) {
        this.onKeywordSuggestionChosen = handler;
    }

    public void updateSearchSuggestions(List<TheoDoiBaoBiFull> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Map<String, Set<String>> brandsByHd = new LinkedHashMap<>();
        for (TheoDoiBaoBiFull r : rows) {
            String hd = trimSafe(r.getHopDong());
            if (hd.isEmpty()) continue;
            brandsByHd.computeIfAbsent(hd.toUpperCase(Locale.ROOT), k -> new java.util.LinkedHashSet<>())
                    .add(trimSafe(r.getHieuBaoBi()).toUpperCase(Locale.ROOT));
        }

        Map<String, SearchSuggestion> contracts = new LinkedHashMap<>();
        Map<String, SearchSuggestion> materials = new LinkedHashMap<>();

        for (TheoDoiBaoBiFull r : rows) {
            String hd = trimSafe(r.getHopDong());
            if (!hd.isEmpty()) {
                String hieu = trimSafe(r.getHieuBaoBi());
                String key = hd.toUpperCase(Locale.ROOT) + "|" + hieu.toUpperCase(Locale.ROOT);
                boolean multiBrand = brandsByHd.getOrDefault(hd.toUpperCase(Locale.ROOT), Set.of()).size() > 1;
                String kwVal = (multiBrand && !hieu.isEmpty()) ? (hd + " " + hieu) : hd;
                contracts.computeIfAbsent(key, k -> {
                    StringBuilder sub = new StringBuilder();
                    appendPart(sub, r.getTenHang());
                    appendPart(sub, r.getSize());
                    appendPart(sub, r.getQuiCach());
                    appendPart(sub, r.getKhachHang());
                    String blob = (hd + " " + hieu + " " + sub).toLowerCase(Locale.ROOT);
                    return new SearchSuggestion("HĐ", kwVal, hd, hieu, sub.toString(), blob);
                });
            }

            String maVt = trimSafe(r.getMaVatTu());
            if (!maVt.isEmpty()) {
                String key = maVt.toUpperCase(Locale.ROOT);
                materials.computeIfAbsent(key, k -> {
                    String tenVt = trimSafe(r.getTenVatTu());
                    String kind = isVatTuThung(r) ? "THÙNG" : "VT";
                    String blob = (maVt + " " + tenVt).toLowerCase(Locale.ROOT);
                    return new SearchSuggestion(kind, maVt, maVt, "", tenVt, blob);
                });
            }
        }

        suggestionCatalog.clear();
        suggestionCatalog.addAll(contracts.values());
        suggestionCatalog.addAll(materials.values());
    }

    private void setupKeywordSuggestions() {
        lvKeywordSuggest.setPrefWidth(640);
        lvKeywordSuggest.setPrefHeight(270);
        lvKeywordSuggest.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(SearchSuggestion item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(item.kind());
                badge.setMinWidth(Region.USE_PREF_SIZE);
                if ("HĐ".equals(item.kind())) {
                    badge.setStyle("-fx-background-color: #dbeafe; -fx-text-fill: #1d4ed8; -fx-font-size: 10px; "
                            + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4;");
                } else if ("THÙNG".equals(item.kind())) {
                    badge.setStyle("-fx-background-color: #fdba74; -fx-text-fill: #7c2d12; -fx-font-size: 10px; "
                            + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4;");
                } else {
                    badge.setStyle("-fx-background-color: #e2e8f0; -fx-text-fill: #334155; -fx-font-size: 10px; "
                            + "-fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4;");
                }

                Label lblPrimary = new Label(item.primary());
                lblPrimary.setMinWidth(Region.USE_PREF_SIZE);
                lblPrimary.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a; -fx-font-size: 12.5px;");

                Label lblSecondary = new Label(item.secondary());
                lblSecondary.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
                HBox.setHgrow(lblSecondary, Priority.ALWAYS);

                HBox row = new HBox(8, badge, lblPrimary);
                if (item.brandTag() != null && !item.brandTag().isEmpty()) {
                    Label lblBrand = new Label("Nhãn: " + item.brandTag());
                    lblBrand.setMinWidth(Region.USE_PREF_SIZE);
                    lblBrand.setStyle("-fx-background-color: #f3e8ff; -fx-text-fill: #6b21a8; -fx-font-size: 10.5px; "
                            + "-fx-font-weight: bold; -fx-padding: 2 7; -fx-background-radius: 10;");
                    row.getChildren().add(lblBrand);
                }
                row.getChildren().add(lblSecondary);
                row.setAlignment(Pos.CENTER_LEFT);
                setText(null);
                setGraphic(row);
                setStyle("-fx-padding: 5 8;");
            }
        });

        VBox popupBox = new VBox(lvKeywordSuggest);
        popupBox.setStyle("-fx-background-color: #ffffff; -fx-border-color: #0284c7; -fx-border-width: 1; "
                + "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.18), 10, 0, 0, 3);");
        keywordPopup.setAutoHide(true);
        keywordPopup.getContent().add(popupBox);

        txtKeyword.textProperty().addListener((obs, oldV, newV) -> {
            if (!suppressKeywordPopup && txtKeyword.isFocused()) {
                showKeywordSuggestions(newV);
            }
        });
        txtKeyword.setOnMouseClicked(e -> {
            if (!suggestionCatalog.isEmpty() && !keywordPopup.isShowing()) {
                showKeywordSuggestions(txtKeyword.getText());
            }
        });
        txtKeyword.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode() == KeyCode.DOWN) {
                if (!keywordPopup.isShowing()) {
                    showKeywordSuggestions(txtKeyword.getText());
                }
                moveSuggestionSelection(1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.UP && keywordPopup.isShowing()) {
                moveSuggestionSelection(-1);
                ev.consume();
            } else if (ev.getCode() == KeyCode.ESCAPE && keywordPopup.isShowing()) {
                keywordPopup.hide();
                ev.consume();
            } else if (ev.getCode() == KeyCode.ENTER && keywordPopup.isShowing()) {
                SearchSuggestion sel = lvKeywordSuggest.getSelectionModel().getSelectedItem();
                if (sel != null) {
                    applyKeywordSuggestion(sel);
                    ev.consume();
                } else {
                    keywordPopup.hide();
                }
            }
        });
        lvKeywordSuggest.setOnMouseClicked(e -> {
            SearchSuggestion sel = lvKeywordSuggest.getSelectionModel().getSelectedItem();
            if (sel != null) {
                applyKeywordSuggestion(sel);
            }
        });
    }

    private void showKeywordSuggestions(String rawQuery) {
        if (suggestionCatalog.isEmpty()) {
            keywordPopup.hide();
            return;
        }
        String q = trimSafe(rawQuery).toLowerCase(Locale.ROOT);
        List<SearchSuggestion> matches = new ArrayList<>();
        if (q.isEmpty()) {
            for (SearchSuggestion s : suggestionCatalog) {
                if ("HĐ".equals(s.kind())) {
                    matches.add(s);
                    if (matches.size() >= 18) break;
                }
            }
        } else {
            String[] tokens = q.split("\\s+");
            record Scored(SearchSuggestion item, int score) {}
            List<Scored> scored = new ArrayList<>();
            for (SearchSuggestion s : suggestionCatalog) {
                boolean allMatch = true;
                for (String tk : tokens) {
                    if (!s.searchBlob().contains(tk)) {
                        allMatch = false;
                        break;
                    }
                }
                if (!allMatch) continue;
                String pLower = s.primary().toLowerCase(Locale.ROOT);
                int score = pLower.equals(q) ? 0
                        : pLower.startsWith(q) ? 1
                        : pLower.contains(q) ? 2 : 3;
                if (!"HĐ".equals(s.kind())) score += 2;
                scored.add(new Scored(s, score));
            }
            scored.sort(Comparator.comparingInt(Scored::score));
            int limit = Math.min(20, scored.size());
            for (int i = 0; i < limit; i++) {
                matches.add(scored.get(i).item());
            }
        }

        if (matches.isEmpty()) {
            keywordPopup.hide();
            return;
        }

        lvKeywordSuggest.getItems().setAll(matches);
        lvKeywordSuggest.getSelectionModel().clearSelection();
        lvKeywordSuggest.setPrefWidth(Math.max(540, txtKeyword.getWidth()));

        Window owner = txtKeyword.getScene() != null ? txtKeyword.getScene().getWindow() : null;
        if (owner == null) return;
        Bounds b = txtKeyword.localToScreen(txtKeyword.getBoundsInLocal());
        if (b == null) return;
        if (!keywordPopup.isShowing()) {
            keywordPopup.show(owner, b.getMinX(), b.getMaxY() + 2);
        } else {
            keywordPopup.setX(b.getMinX());
            keywordPopup.setY(b.getMaxY() + 2);
        }
    }

    private void moveSuggestionSelection(int delta) {
        int size = lvKeywordSuggest.getItems().size();
        if (size == 0) return;
        int cur = lvKeywordSuggest.getSelectionModel().getSelectedIndex();
        int next = (cur < 0) ? 0 : Math.max(0, Math.min(size - 1, cur + delta));
        lvKeywordSuggest.getSelectionModel().select(next);
        lvKeywordSuggest.scrollTo(next);
    }

    private void applyKeywordSuggestion(SearchSuggestion sel) {
        keywordPopup.hide();
        suppressKeywordPopup = true;
        try {
            txtKeyword.setText(sel.keywordValue());
            txtKeyword.positionCaret(sel.keywordValue().length());
        } finally {
            suppressKeywordPopup = false;
        }
        if (onKeywordSuggestionChosen != null) {
            onKeywordSuggestionChosen.run();
        }
    }

    private static void appendPart(StringBuilder sb, String val) {
        String s = trimSafe(val);
        if (!s.isEmpty()) {
            if (!sb.isEmpty()) sb.append(" • ");
            sb.append(s);
        }
    }

    private static String trimSafe(String s) {
        return s == null ? "" : s.trim();
    }

    public void setTlsxVisible(boolean visible) {
        if (colTlsx != null) {
            colTlsx.setVisible(visible);
        }
    }

    public void setRows(List<TheoDoiBaoBiFull> rows) {
        allDataRows.clear();
        if (rows != null) {
            allDataRows.addAll(rows);
        }
        Set<String> activeKeys = new HashSet<>();
        for (TheoDoiBaoBiFull r : allDataRows) {
            activeKeys.add(buildGroupKey(r));
        }
        collapsedGroups.retainAll(activeKeys);

        rebuildDisplayRows(null, true);
        Platform.runLater(this::tryBindTableSynchronization);
    }

    public void replaceDataRow(TheoDoiBaoBiFull original, TheoDoiBaoBiFull fresh) {
        if (fresh == null) {
            return;
        }
        int idx = -1;
        for (int i = 0; i < allDataRows.size(); i++) {
            TheoDoiBaoBiFull candidate = allDataRows.get(i);
            if (candidate == original || sameRowKey(candidate, fresh)) {
                idx = i;
                break;
            }
        }
        if (idx >= 0) {
            allDataRows.set(idx, fresh);
            rebuildDisplayRows(fresh);
        }
    }

    private void rebuildDisplayRows(TheoDoiBaoBiFull selectRow) {
        rebuildDisplayRows(selectRow, false);
    }

    private void rebuildDisplayRows(TheoDoiBaoBiFull selectRow, boolean resetScrollToTop) {
        boolean anchorWasAtTop = resetScrollToTop;
        boolean anchorWasGroupHeader = false;
        String anchorGroupKey = null;
        TheoDoiBaoBiFull anchorData = null;

        if (!resetScrollToTop && !displayItems.isEmpty()) {
            VirtualFlow<?> mainFlow = boundMainFlow != null ? boundMainFlow : findVirtualFlow(mainTable);
            if (mainFlow != null) {
                IndexedCell<?> firstCell = mainFlow.getFirstVisibleCell();
                if (firstCell != null && firstCell.getIndex() >= 0 && firstCell.getIndex() < displayItems.size()) {
                    if (firstCell.getIndex() == 0 && firstCell.getLayoutY() >= -0.5) {
                        anchorWasAtTop = true;
                    } else {
                        DisplayRow firstRow = displayItems.get(firstCell.getIndex());
                        anchorWasGroupHeader = firstRow.isGroupHeader();
                        anchorGroupKey = firstRow.getGroupKey();
                        anchorData = firstRow.getData();
                    }
                }
            }
        }

        List<DisplayRow> built = new ArrayList<>();
        if (chkGroupByContract.isSelected()) {
            Map<String, List<TheoDoiBaoBiFull>> groups = groupRowsByContractSpec(allDataRows);
            currentGroupCount = groups.size();
            for (Map.Entry<String, List<TheoDoiBaoBiFull>> entry : groups.entrySet()) {
                String gKey = entry.getKey();
                List<TheoDoiBaoBiFull> members = entry.getValue();
                int actualMaterialCount = (int) members.stream().filter(TheoDoiBaoBiFullView::hasMaterial).count();
                boolean expanded = !collapsedGroups.contains(gKey);
                built.add(DisplayRow.groupHeader(gKey, members.get(0), actualMaterialCount, expanded));
                if (expanded) {
                    for (int i = 0; i < members.size(); i++) {
                        built.add(DisplayRow.dataRow(gKey, members.get(i), i == 0));
                    }
                }
            }
        } else {
            currentGroupCount = 0;
            for (TheoDoiBaoBiFull row : allDataRows) {
                built.add(DisplayRow.dataRow(buildGroupKey(row), row, true));
            }
        }

        int anchorIdx = -1;
        if (!built.isEmpty()) {
            if (anchorWasAtTop) {
                anchorIdx = 0;
            } else if (anchorData != null || anchorGroupKey != null) {
                if (chkGroupByContract.isSelected() && anchorWasGroupHeader && anchorGroupKey != null) {
                    for (int i = 0; i < built.size(); i++) {
                        DisplayRow dr = built.get(i);
                        if (dr.isGroupHeader() && Objects.equals(dr.getGroupKey(), anchorGroupKey)) {
                            anchorIdx = i;
                            break;
                        }
                    }
                }
                if (anchorIdx < 0 && anchorData != null) {
                    for (int i = 0; i < built.size(); i++) {
                        DisplayRow dr = built.get(i);
                        if (!dr.isGroupHeader() && sameRowKey(dr.getData(), anchorData)) {
                            anchorIdx = i;
                            break;
                        }
                    }
                }
                if (anchorIdx < 0 && anchorGroupKey != null) {
                    for (int i = 0; i < built.size(); i++) {
                        if (Objects.equals(built.get(i).getGroupKey(), anchorGroupKey)) {
                            anchorIdx = i;
                            break;
                        }
                    }
                }
            }
        }

        suppressVScrollSync = true;
        final long gen = ++vScrollSyncGen;
        displayItems.setAll(built);
        updateSummaryLabel();

        if (selectRow != null) {
            for (int i = 0; i < displayItems.size(); i++) {
                DisplayRow dr = displayItems.get(i);
                if (!dr.isGroupHeader() && sameRowKey(dr.getData(), selectRow)) {
                    mainTable.getSelectionModel().select(i);
                    break;
                }
            }
        }

        final int finalAnchorIdx = anchorIdx;
        Platform.runLater(() -> {
            if (gen != vScrollSyncGen) {
                return;
            }
            try {
                tryBindTableSynchronization();
                mainTable.applyCss();
                mainTable.layout();
                if (chkPinColumns.isSelected()) {
                    frozenTable.applyCss();
                    frozenTable.layout();
                }
                if (finalAnchorIdx >= 0 && finalAnchorIdx < displayItems.size()) {
                    scrollBothTablesToTop(finalAnchorIdx);
                } else if (chkPinColumns.isSelected()) {
                    forceSyncFrozenToMainExact();
                }
            } finally {
                suppressVScrollSync = false;
            }
            Platform.runLater(() -> {
                if (gen == vScrollSyncGen && chkPinColumns.isSelected()) {
                    forceSyncFrozenToMainExact();
                }
            });
        });
    }

    private void updateSummaryLabel() {
        long actualMaterials = allDataRows.stream().filter(TheoDoiBaoBiFullView::hasMaterial).count();
        if (chkGroupByContract.isSelected()) {
            lblSummary.setText(NUM_FMT.format(currentGroupCount) + " nhóm • " + NUM_FMT.format(actualMaterials) + " vật tư");
        } else {
            lblSummary.setText(NUM_FMT.format(allDataRows.size()) + " dòng");
        }
    }

    private static boolean sameRowKey(TheoDoiBaoBiFull a, TheoDoiBaoBiFull b) {
        if (a == null || b == null) return false;
        if (a.getIdDonHang() > 0 && b.getIdDonHang() > 0 && a.getIdVatTu() > 0 && b.getIdVatTu() > 0) {
            return a.getIdDonHang() == b.getIdDonHang() && a.getIdVatTu() == b.getIdVatTu();
        }
        return Objects.equals(a.getHopDong(), b.getHopDong())
                && Objects.equals(a.getTenHang(), b.getTenHang())
                && Objects.equals(a.getSize(), b.getSize())
                && Objects.equals(a.getMaVatTu(), b.getMaVatTu());
    }

    public TheoDoiBaoBiFull getSelectedDataRow() {
        DisplayRow sel = mainTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            sel = frozenTable.getSelectionModel().getSelectedItem();
        }
        return sel != null ? sel.getData() : null;
    }

    public List<TheoDoiBaoBiFull> getDataRows() {
        return Collections.unmodifiableList(allDataRows);
    }

    public void setFilterOptions(List<String> khachHangList, List<String> trangThaiList) {
        String curKh = cbKhachHang.getValue();
        cbKhachHang.getItems().setAll("Tất cả");
        cbKhachHang.getItems().addAll(khachHangList);
        cbKhachHang.setValue(cbKhachHang.getItems().contains(curKh) ? curKh : "Tất cả");

        String curTt = cbTrangThai.getValue();
        String defaultTt = TheoDoiBaoBiFullDao.FILTER_CHUA_HOAN_THANH;
        cbTrangThai.getItems().setAll(defaultTt, "Tất cả");
        cbTrangThai.getItems().addAll(trangThaiList);
        cbTrangThai.setValue(cbTrangThai.getItems().contains(curTt) ? curTt : defaultTt);
    }

    public void setLoading(boolean loading) {
        setLoading(loading, "Đang tải dữ liệu...");
    }

    public void setLoading(boolean loading, String loadingText) {
        btnSearch.setDisable(loading);
        btnRefresh.setDisable(loading);
        btnNhapVatTu.setDisable(loading);
        btnDoiMaVatTu.setDisable(loading);
        btnChuyenHd.setDisable(loading);
        btnExportCsv.setDisable(loading);
        if (loading) {
            lblSummary.setText(loadingText != null ? loadingText : "Đang tải dữ liệu...");
        } else {
            updateSummaryLabel();
        }
    }

    public TextField getTxtKeyword() { return txtKeyword; }
    public ComboBox<String> getCbKhachHang() { return cbKhachHang; }
    public ComboBox<String> getCbTrangThai() { return cbTrangThai; }
    public ComboBox<Integer> getCbLimit() { return cbLimit; }
    public Button getBtnSearch() { return btnSearch; }
    public Button getBtnRefresh() { return btnRefresh; }
    public Button getBtnNhapVatTu() { return btnNhapVatTu; }
    public Button getBtnDoiMaVatTu() { return btnDoiMaVatTu; }
    public Button getBtnChuyenHd() { return btnChuyenHd; }
    public Button getBtnExportCsv() { return btnExportCsv; }
    public ObservableList<DisplayRow> getDisplayItems() { return displayItems; }
    public TableView<DisplayRow> getTable() { return mainTable; }
}
