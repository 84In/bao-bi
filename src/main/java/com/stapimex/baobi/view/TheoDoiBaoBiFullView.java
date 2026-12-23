package com.stapimex.baobi.view;

import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import javafx.beans.InvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class TheoDoiBaoBiFullView extends VBox {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.##");
    private static final PseudoClass THUNG_ROW_PSEUDO_CLASS = PseudoClass.getPseudoClass("thung-row");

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
                    ".table-view .column-header > .label {" +
                    "    -fx-padding: 0;" +
                    "}" +
                    ".table-view .show-hide-columns-button {" +
                    "    -fx-background-color: #e2e8f0;" +
                    "}" +
                    ".table-view .table-cell {" +
                    "    -fx-background-color: transparent;" +
                    "    -fx-border-color: #cbd5e1;" +
                    "    -fx-border-width: 0 0.5 0.5 0;" +
                    "}" +
                    ".table-view .table-cell:empty {" +
                    "    -fx-border-color: transparent;" +
                    "}" +
                    ".table-view .table-cell.num-cell {" +
                    "    -fx-alignment: CENTER-RIGHT;" +
                    "}" +
                    ".table-view .table-cell.date-cell {" +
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
    private final Label lblSummary = new Label("0 dòng");

    private final TableView<TheoDoiBaoBiFull> table = new TableView<>();
    private final ObservableList<TheoDoiBaoBiFull> items = FXCollections.observableArrayList();
    private TableColumn<TheoDoiBaoBiFull, BigDecimal> colTlsx;
    private BiConsumer<Integer, TheoDoiBaoBiFull> onRowDoubleClick;

    private final Popup keywordPopup = new Popup();
    private final ListView<SearchSuggestion> lvKeywordSuggest = new ListView<>();
    private final List<SearchSuggestion> suggestionCatalog = new ArrayList<>();
    private boolean suppressKeywordPopup = false;
    private Runnable onKeywordSuggestionChosen;

    private record SearchSuggestion(String kind, String keywordValue, String primary, String brandTag, String secondary, String searchBlob) {}

    public TheoDoiBaoBiFullView() {
        setSpacing(12);
        setPadding(new Insets(4));
        getChildren().addAll(buildFilterBar(), buildTableContainer());
        setupKeywordSuggestions();
    }

    /**
     * Xác định dòng theo dõi bao bì có vật tư là Thùng (tô màu nổi bật).
     * Khớp theo tên vật tư bắt đầu bằng "Thùng"/"Thung"/"Thïng" hoặc mã vật tư bắt đầu bằng "VBBTH" / bằng "THÙNG".
     * Loại trừ các vật tư phụ như Decal dán thùng, Nhãn thùng, Dây đánh thùng, Keo dán thùng, Trụ thùng...
     */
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
        txtKeyword.setMinWidth(220);
        HBox.setHgrow(txtKeyword, Priority.ALWAYS);

        cbKhachHang.getItems().add("Tất cả");
        cbKhachHang.setValue("Tất cả");
        cbKhachHang.setMinWidth(150);
        cbKhachHang.setPrefWidth(190);

        cbTrangThai.getItems().add("Tất cả");
        cbTrangThai.setValue("Tất cả");
        cbTrangThai.setMinWidth(135);
        cbTrangThai.setPrefWidth(155);

        cbLimit.getItems().addAll(0, 500, 1000, 200);
        cbLimit.setValue(0);
        cbLimit.setMinWidth(105);
        cbLimit.setPrefWidth(115);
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

        lblSummary.setMinWidth(Region.USE_PREF_SIZE);
        lblSummary.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a; "
                + "-fx-background-color: #f1f5f9; -fx-padding: 5 12; -fx-background-radius: 14; "
                + "-fx-border-color: #cbd5e1; -fx-border-radius: 14;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actionRow = new HBox(
                8,
                btnSearch,
                btnRefresh,
                btnNhapVatTu,
                btnDoiMaVatTu,
                btnChuyenHd,
                btnExportCsv,
                spacer,
                lblSummary
        );
        actionRow.setAlignment(Pos.CENTER_LEFT);

        VBox bar = new VBox(8, filterRow, actionRow);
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
        table.setItems(items);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setFixedCellSize(28);
        table.setPlaceholder(new Label("Chưa có dữ liệu theo dõi."));
        table.setStyle("-fx-border-color: #64748b; -fx-border-width: 1;");
        table.getStylesheets().add("data:text/css;base64," + TABLE_CSS);

        table.setRowFactory(tv -> {
            TableRow<TheoDoiBaoBiFull> row = new TableRow<>() {
                @Override
                protected void updateItem(TheoDoiBaoBiFull item, boolean empty) {
                    super.updateItem(item, empty);
                    pseudoClassStateChanged(THUNG_ROW_PSEUDO_CLASS, !empty && isVatTuThung(item));
                }
            };
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty() && onRowDoubleClick != null) {
                    onRowDoubleClick.accept(row.getIndex(), row.getItem());
                }
            });
            return row;
        });

        TableColumn<TheoDoiBaoBiFull, ?> groupDot1 = buildDotGroup("Đợt 1",
                textCol("NGÀY", 95, TheoDoiBaoBiFull::getDot1Ngay, HDR_BLUE, TXT_DARK),
                numCol("SỐ LƯỢNG", 95, TheoDoiBaoBiFull::getDot1SoLuong, HDR_BLUE, TXT_DARK));

        TableColumn<TheoDoiBaoBiFull, ?> groupDot2 = buildDotGroup("Đợt 2",
                textCol("NGÀY", 95, TheoDoiBaoBiFull::getDot2Ngay, HDR_BLUE, TXT_DARK),
                numCol("SỐ LƯỢNG", 95, TheoDoiBaoBiFull::getDot2SoLuong, HDR_BLUE, TXT_DARK));

        TableColumn<TheoDoiBaoBiFull, ?> groupDot3 = buildDotGroup("Đợt 3",
                textCol("NGÀY", 95, TheoDoiBaoBiFull::getDot3Ngay, HDR_BLUE, TXT_DARK),
                numCol("SỐ LƯỢNG", 95, TheoDoiBaoBiFull::getDot3SoLuong, HDR_BLUE, TXT_DARK));

        TableColumn<TheoDoiBaoBiFull, ?> groupNgayHd = new TableColumn<>();
        groupNgayHd.getStyleClass().add("hdr-blue");
        Label grpNgayHdr = headerLabel("NGÀY CÓ BAO BÌ THEO THÔNG TIN HỢP ĐỒNG\n(13)", HDR_BLUE, TXT_DARK, 570, 32);
        grpNgayHdr.prefWidthProperty().bind(
                groupDot1.widthProperty().add(groupDot2.widthProperty()).add(groupDot3.widthProperty())
        );
        groupNgayHd.setGraphic(grpNgayHdr);
        groupNgayHd.getColumns().addAll(List.of(groupDot1, groupDot2, groupDot3));

        colTlsx = numCol("TLSX\n(ẩn)", 100, TheoDoiBaoBiFull::getTlsx, HDR_BLUE, TXT_DARK);
        colTlsx.setVisible(false);

        table.getColumns().addAll(
                textCol("TÊN HÀNG\n(1)", 100, TheoDoiBaoBiFull::getTenHang, HDR_BLUE, TXT_DARK),
                textCol("N.HIỆU BAO BÌ\n(2)", 130, TheoDoiBaoBiFull::getHieuBaoBi, HDR_BLUE, TXT_DARK),
                textCol("MÃ VẬT TƯ\n(3)", 135, TheoDoiBaoBiFull::getMaVatTu, HDR_YELLOW, TXT_DARK),
                textCol("TÊN VẬT TƯ\n(4)", 240, TheoDoiBaoBiFull::getTenVatTu, HDR_YELLOW, TXT_DARK),
                textCol("ĐVT\n(5)", 55, TheoDoiBaoBiFull::getDvt, HDR_YELLOW, TXT_DARK),
                numCol("SL ĐỊNH MỨC", 80, TheoDoiBaoBiFull::getSoLuongTheoDinhMuc, HDR_YELLOW, TXT_DARK),
                textCol("KHÁCH HÀNG\n(6)", 130, TheoDoiBaoBiFull::getKhachHang, HDR_BLUE, TXT_DARK),
                textCol("HỢP ĐỒNG\n(7)", 125, TheoDoiBaoBiFull::getHopDong, HDR_BLUE, TXT_DARK),
                textCol("QUI CÁCH\n(8)", 115, TheoDoiBaoBiFull::getQuiCach, HDR_BLUE, TXT_DARK),
                textCol("SIZE\n(9)", 90, TheoDoiBaoBiFull::getSize, HDR_BLUE, TXT_DARK),
                numCol("APSX\n(10)", 95, TheoDoiBaoBiFull::getApsx, HDR_BLUE, TXT_DARK),
                numCol("SỐ LƯỢNG\nLÃNH THEO HĐ\n(12)", 120, TheoDoiBaoBiFull::getSoLuongLanhTheoHd, HDR_YELLOW, TXT_DARK),
                groupNgayHd,
                numCol("TỒN/ RÀ\nKIỂM\n(14)", 105, TheoDoiBaoBiFull::getTonRaKiem, HDR_GREEN, TXT_RED),
                numCol("NHẬP\n(15)", 95, TheoDoiBaoBiFull::getNhap, HDR_GREEN, TXT_RED),
                numCol("XUẤT\n(16)", 95, TheoDoiBaoBiFull::getXuat, HDR_GREEN, TXT_RED),
                numCol("SL Chuyển\nAn Phú\n(17)", 115, TheoDoiBaoBiFull::getSlChuyenAnPhu, HDR_WHITE, TXT_DARK),
                numCol("SL cần bao\ngói thêm\n(18)=(12)-(16)", 135, TheoDoiBaoBiFull::getSlThungCanBaoGoiThem, HDR_YELLOW, TXT_RED),
                numCol("SL cần nhận\nthêm\n(19)=(12)-(14)-(15)-(17)", 150, TheoDoiBaoBiFull::getSlThungCanNhanThem, HDR_WHITE, TXT_RED),
                numCol("SL Tồn kho\nXNTL", 115, TheoDoiBaoBiFull::getTonKhoVatTu, HDR_BLUE, TXT_RED),
                textCol("Chứng nhận\n(20)", 115, TheoDoiBaoBiFull::getChungNhan, HDR_WHITE, TXT_DARK),
                textCol("THỜI GIAN HOÀN\nTHÀNH\n(21)", 130, TheoDoiBaoBiFull::getThoiGianHoanThanh, HDR_BLUE, TXT_DARK),
                textCol("Chưa thay\nbao bì\n(22)", 105, TheoDoiBaoBiFull::getChuaThayBaoBi, HDR_WHITE, TXT_DARK),
                numCol("TỒN\nNGẬM\n(23)", 95, TheoDoiBaoBiFull::getTonNgam, HDR_MINT, TXT_RED),
                numCol("SL PHÂN BỔ\nMỚI\n(24)", 105, TheoDoiBaoBiFull::getSlPhanBoMoi, HDR_MINT, TXT_RED),
                numCol("SL PHÂN BỔ\n(25)", 105, TheoDoiBaoBiFull::getSlPhanBo, HDR_MINT, TXT_RED),
                numCol("LXH\n(26)", 85, TheoDoiBaoBiFull::getLxh, HDR_MINT, TXT_RED),
                numCol("TBB\n(27)", 85, TheoDoiBaoBiFull::getTbb, HDR_MINT, TXT_RED),
                numCol("KH\nPHÂN BỔ\n(28)", 95, TheoDoiBaoBiFull::getKhPhanBo, HDR_MINT, TXT_RED),
                numCol("TỔNG SL GỢI Ý\nLÃNH BB\n(29)", 130, TheoDoiBaoBiFull::getTongSlGoiYLanhBb, HDR_YELLOW, TXT_RED),
                numCol("SỐ LƯỢNG\nCẦN LẤY\n(30)", 105, TheoDoiBaoBiFull::getSoLuongCanLay, HDR_WHITE, TXT_DARK),
                textCol("LOẠI\nPHIẾU\n(31)", 95, TheoDoiBaoBiFull::getLoaiPhieu, HDR_WHITE, TXT_DARK),
                textCol("GHI CHÚ\n(32)", 220, TheoDoiBaoBiFull::getGhiChu, HDR_WHITE, TXT_DARK),
                numCol("SL Tồn kho Tổng", 125, TheoDoiBaoBiFull::getTonKhoTong, HDR_BLUE, TXT_RED),
                colTlsx
        );

        VBox box = new VBox(table);
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(box, Priority.ALWAYS);
        box.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 10; "
                + "-fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-padding: 6;");
        return box;
    }

    private TableColumn<TheoDoiBaoBiFull, ?> buildDotGroup(
            String title,
            TableColumn<TheoDoiBaoBiFull, String> ngayCol,
            TableColumn<TheoDoiBaoBiFull, BigDecimal> slCol
    ) {
        TableColumn<TheoDoiBaoBiFull, ?> group = new TableColumn<>();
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

    private TableColumn<TheoDoiBaoBiFull, String> textCol(
            String title, double width, Function<TheoDoiBaoBiFull, String> getter,
            String headerBg, String headerText
    ) {
        TableColumn<TheoDoiBaoBiFull, String> col = new TableColumn<>();
        col.setPrefWidth(width);
        col.getStyleClass().add(headerStyleClass(headerBg));
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> new ConstValue<>(getter.apply(c.getValue())));
        col.setCellFactory(c -> new TableCell<>() {
            {
                setOnMouseEntered(ev -> {
                    String val = getItem();
                    installLazyTooltip(this, isEmpty() ? null : val);
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("");
                    if (getTooltip() != null) {
                        setTooltip(null);
                    }
                } else {
                    setText(item);
                }
            }
        });
        return col;
    }

    private TableColumn<TheoDoiBaoBiFull, BigDecimal> numCol(
            String title, double width, Function<TheoDoiBaoBiFull, BigDecimal> getter,
            String headerBg, String headerText
    ) {
        TableColumn<TheoDoiBaoBiFull, BigDecimal> col = new TableColumn<>();
        col.setPrefWidth(width);
        col.getStyleClass().add(headerStyleClass(headerBg));
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> new ConstValue<>(getter.apply(c.getValue())));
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
                if (empty || item == null) {
                    setText("");
                    if (getTooltip() != null) {
                        setTooltip(null);
                    }
                } else {
                    setText(NUM_FMT.format(item));
                }
            }
        });
        return col;
    }

    @SuppressWarnings("unused")
    private TableColumn<TheoDoiBaoBiFull, LocalDate> dateCol(
            String title, double width, Function<TheoDoiBaoBiFull, LocalDate> getter,
            String headerBg, String headerText
    ) {
        TableColumn<TheoDoiBaoBiFull, LocalDate> col = new TableColumn<>();
        col.setPrefWidth(width);
        col.getStyleClass().add(headerStyleClass(headerBg));
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> new ConstValue<>(getter.apply(c.getValue())));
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
                if (empty || item == null) {
                    setText("");
                    if (getTooltip() != null) {
                        setTooltip(null);
                    }
                } else {
                    setText(DATE_FMT.format(item));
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

    /**
     * Nạp danh sách gợi ý tìm nhanh (Hợp đồng & Vật tư) từ tập dữ liệu đầy đủ để gõ là hiện gợi ý ngay.
     */
    public void updateSearchSuggestions(List<TheoDoiBaoBiFull> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        // Đếm số nhãn hiệu bao bì khác nhau theo từng số hợp đồng để nhận diện HĐ có nhiều nhãn
        Map<String, java.util.Set<String>> brandsByHd = new LinkedHashMap<>();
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
                boolean multiBrand = brandsByHd.getOrDefault(hd.toUpperCase(Locale.ROOT), java.util.Set.of()).size() > 1;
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
            // Khi ô trống: gợi ý ngay các hợp đồng gần nhất để không bị trống trải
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
        items.setAll(rows);
        lblSummary.setText(NUM_FMT.format(rows.size()) + " dòng");
    }

    public void setFilterOptions(List<String> khachHangList, List<String> trangThaiList) {
        String curKh = cbKhachHang.getValue();
        cbKhachHang.getItems().setAll("Tất cả");
        cbKhachHang.getItems().addAll(khachHangList);
        cbKhachHang.setValue(cbKhachHang.getItems().contains(curKh) ? curKh : "Tất cả");

        String curTt = cbTrangThai.getValue();
        cbTrangThai.getItems().setAll("Tất cả");
        cbTrangThai.getItems().addAll(trangThaiList);
        cbTrangThai.setValue(cbTrangThai.getItems().contains(curTt) ? curTt : "Tất cả");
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
            lblSummary.setText(NUM_FMT.format(items.size()) + " dòng");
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
    public ObservableList<TheoDoiBaoBiFull> getItems() { return items; }
    public TableView<TheoDoiBaoBiFull> getTable() { return table; }
}
