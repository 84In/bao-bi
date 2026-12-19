package com.stapimex.baobi.view;

import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.function.Function;

public class TheoDoiBaoBiFullView extends VBox {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.##");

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
                    ".table-view .column-header > .label {" +
                    "    -fx-padding: 0;" +
                    "}" +
                    ".table-view .show-hide-columns-button {" +
                    "    -fx-background-color: #e2e8f0;" +
                    "}"
    ).getBytes(StandardCharsets.UTF_8));

    private final TextField txtKeyword = new TextField();
    private final ComboBox<String> cbKhachHang = new ComboBox<>();
    private final ComboBox<String> cbTrangThai = new ComboBox<>();
    private final ComboBox<Integer> cbLimit = new ComboBox<>();
    private final Button btnSearch = new Button("Tìm kiếm");
    private final Button btnRefresh = new Button("Làm mới");
    private final Button btnExportCsv = new Button("Xuất CSV");
    private final Label lblSummary = new Label("0 dòng");

    private final TableView<TheoDoiBaoBiFull> table = new TableView<>();
    private final ObservableList<TheoDoiBaoBiFull> items = FXCollections.observableArrayList();
    private TableColumn<TheoDoiBaoBiFull, BigDecimal> colTlsx;

    public TheoDoiBaoBiFullView() {
        setSpacing(12);
        setPadding(new Insets(4));
        getChildren().addAll(buildFilterBar(), buildTableContainer());
    }

    private HBox buildFilterBar() {
        txtKeyword.setPromptText("Tìm hợp đồng, tên hàng, hiệu bao bì, mã/tên vật tư...");
        txtKeyword.setPrefWidth(280);

        cbKhachHang.getItems().add("Tất cả");
        cbKhachHang.setValue("Tất cả");
        cbKhachHang.setPrefWidth(180);

        cbTrangThai.getItems().add("Tất cả");
        cbTrangThai.setValue("Tất cả");
        cbTrangThai.setPrefWidth(160);

        cbLimit.getItems().addAll(200, 500, 1000, 0);
        cbLimit.setValue(500);
        cbLimit.setPrefWidth(100);

        btnSearch.setStyle("-fx-background-color: #0284c7; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-cursor: hand;");
        btnRefresh.setStyle("-fx-cursor: hand;");
        btnExportCsv.setStyle("-fx-cursor: hand;");
        lblSummary.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(
                8,
                txtKeyword,
                new Label("Khách:"), cbKhachHang,
                new Label("Trạng thái:"), cbTrangThai,
                new Label("Giới hạn:"), cbLimit,
                btnSearch, btnRefresh, btnExportCsv,
                spacer, lblSummary
        );
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12));
        bar.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 10; "
                + "-fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        return bar;
    }

    private VBox buildTableContainer() {
        table.setItems(items);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setFixedCellSize(28);
        table.setPlaceholder(new Label("Chưa có dữ liệu theo dõi."));
        table.setStyle("-fx-border-color: #64748b; -fx-border-width: 1;");
        table.getStylesheets().add("data:text/css;base64," + TABLE_CSS);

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
        groupNgayHd.setStyle("-fx-background-color: " + HDR_BLUE + ";");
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

        table.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                Platform.runLater(this::applyHeaderStyles);
            }
        });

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
        group.setStyle("-fx-background-color: " + HDR_BLUE + ";");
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

        Tooltip tip = new Tooltip(cleanTitle);
        tip.setWrapText(true);
        tip.setMaxWidth(420);
        tip.setShowDelay(Duration.millis(200));
        tip.setShowDuration(Duration.seconds(15));
        lbl.setTooltip(tip);
        return lbl;
    }

    private void attachCellTooltip(TableCell<?, ?> cell, String text) {
        if (text == null || text.isBlank()) {
            cell.setTooltip(null);
            return;
        }
        Tooltip tip = cell.getTooltip();
        if (tip == null) {
            tip = new Tooltip();
            tip.setWrapText(true);
            tip.setMaxWidth(480);
            tip.setShowDelay(Duration.millis(200));
            tip.setShowDuration(Duration.seconds(15));
            cell.setTooltip(tip);
        }
        tip.setText(text);
    }

    private void applyHeaderStyles() {
        for (Node n : table.lookupAll(".column-header")) {
            Object userData = n.getProperties().get("hdrBg");
            if (userData instanceof String bgHex) {
                n.setStyle("-fx-background-color: " + bgHex + ";"
                        + "-fx-border-color: #64748b;"
                        + "-fx-border-width: 0 0.5 0.5 0;"
                        + "-fx-padding: 0;");
            }
        }
    }

    private void bindColumnHeaderColor(TableColumn<?, ?> col, String headerBg) {
        col.setStyle("-fx-background-color: " + headerBg + ";");
        col.getProperties().put("hdrBg", headerBg);
    }

    private TableColumn<TheoDoiBaoBiFull, String> textCol(
            String title, double width, Function<TheoDoiBaoBiFull, String> getter,
            String headerBg, String headerText
    ) {
        TableColumn<TheoDoiBaoBiFull, String> col = new TableColumn<>();
        col.setPrefWidth(width);
        bindColumnHeaderColor(col, headerBg);
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> new SimpleStringProperty(getter.apply(c.getValue())));
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("");
                    setStyle("");
                    setTooltip(null);
                } else {
                    setText(item);
                    setStyle("-fx-border-color: #cbd5e1; -fx-border-width: 0 0.5 0.5 0;");
                    attachCellTooltip(this, item);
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
        bindColumnHeaderColor(col, headerBg);
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> new SimpleObjectProperty<>(getter.apply(c.getValue())));
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("");
                    setStyle("");
                    setTooltip(null);
                } else {
                    String formatted = NUM_FMT.format(item);
                    setText(formatted);
                    setStyle("-fx-alignment: CENTER-RIGHT; -fx-border-color: #cbd5e1; -fx-border-width: 0 0.5 0.5 0;");
                    attachCellTooltip(this, formatted + "  (raw: " + item.toPlainString() + ")");
                }
            }
        });
        return col;
    }

    private TableColumn<TheoDoiBaoBiFull, LocalDate> dateCol(
            String title, double width, Function<TheoDoiBaoBiFull, LocalDate> getter,
            String headerBg, String headerText
    ) {
        TableColumn<TheoDoiBaoBiFull, LocalDate> col = new TableColumn<>();
        col.setPrefWidth(width);
        bindColumnHeaderColor(col, headerBg);
        Label hdr = headerLabel(title, headerBg, headerText, width, 56);
        hdr.prefWidthProperty().bind(col.widthProperty());
        col.setGraphic(hdr);
        col.setCellValueFactory(c -> new SimpleObjectProperty<>(getter.apply(c.getValue())));
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("");
                    setStyle("");
                    setTooltip(null);
                } else {
                    String formatted = DATE_FMT.format(item);
                    setText(formatted);
                    setStyle("-fx-alignment: CENTER; -fx-border-color: #cbd5e1; -fx-border-width: 0 0.5 0.5 0;");
                    attachCellTooltip(this, formatted);
                }
            }
        });
        return col;
    }

    public void setTlsxVisible(boolean visible) {
        if (colTlsx != null) {
            colTlsx.setVisible(visible);
        }
    }

    public void setRows(List<TheoDoiBaoBiFull> rows) {
        items.setAll(rows);
        lblSummary.setText(rows.size() + " dòng");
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
        btnSearch.setDisable(loading);
        btnRefresh.setDisable(loading);
        btnExportCsv.setDisable(loading);
        if (loading) {
            lblSummary.setText("Đang tải dữ liệu...");
        }
    }

    public TextField getTxtKeyword() { return txtKeyword; }
    public ComboBox<String> getCbKhachHang() { return cbKhachHang; }
    public ComboBox<String> getCbTrangThai() { return cbTrangThai; }
    public ComboBox<Integer> getCbLimit() { return cbLimit; }
    public Button getBtnSearch() { return btnSearch; }
    public Button getBtnRefresh() { return btnRefresh; }
    public Button getBtnExportCsv() { return btnExportCsv; }
    public ObservableList<TheoDoiBaoBiFull> getItems() { return items; }
    public TableView<TheoDoiBaoBiFull> getTable() {
        return table;
    }


}
