package com.stapimex.baobi.view;

import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public class TheoDoiBaoBiFullView extends VBox {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,##0.##");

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
        table.setPlaceholder(new Label("Chưa có dữ liệu theo dõi 36 cột."));

        table.getColumns().addAll(
                textCol("1. Tên hàng", 180, TheoDoiBaoBiFull::getTenHang),
                textCol("2. Hiệu bao bì", 140, TheoDoiBaoBiFull::getHieuBaoBi),
                textCol("3. Khách hàng", 140, TheoDoiBaoBiFull::getKhachHang),
                textCol("4. Hợp đồng", 130, TheoDoiBaoBiFull::getHopDong),
                textCol("5. Qui cách", 120, TheoDoiBaoBiFull::getQuiCach),
                textCol("6. Size", 90, TheoDoiBaoBiFull::getSize),
                numCol("7. Áp SX", 100, TheoDoiBaoBiFull::getApsx),
                numCol("8. TL SX", 100, TheoDoiBaoBiFull::getTlsx),

                textCol("9. Đợt 1 ngày", 110, TheoDoiBaoBiFull::getDot1Ngay),
                numCol("9. Đợt 1 SL", 110, TheoDoiBaoBiFull::getDot1SoLuong),
                textCol("9. Đợt 2 ngày", 110, TheoDoiBaoBiFull::getDot2Ngay),
                numCol("9. Đợt 2 SL", 110, TheoDoiBaoBiFull::getDot2SoLuong),
                textCol("9. Đợt 3 ngày", 110, TheoDoiBaoBiFull::getDot3Ngay),
                numCol("9. Đợt 3 SL", 110, TheoDoiBaoBiFull::getDot3SoLuong),

                numCol("10. Tồn ra kiểm", 115, TheoDoiBaoBiFull::getTonRaKiem),
                numCol("11. Nhập", 100, TheoDoiBaoBiFull::getNhap),
                numCol("12. Xuất", 100, TheoDoiBaoBiFull::getXuat),
                numCol("13. SL chuyển ăn phủ", 140, TheoDoiBaoBiFull::getSlChuyenAnPhu),
                numCol("14. Thùng báo gói thêm", 150, TheoDoiBaoBiFull::getSlThungCanBaoGoiThem),
                numCol("15. Thùng cần nhận thêm", 150, TheoDoiBaoBiFull::getSlThungCanNhanThem),
                textCol("16. Chứng nhận", 120, TheoDoiBaoBiFull::getChungNhan),
                textCol("17. Thời gian HT", 130, TheoDoiBaoBiFull::getThoiGianHoanThanh),

                textCol("18. Mã vật tư", 120, TheoDoiBaoBiFull::getMaVatTu),
                textCol("19. Tên vật tư", 200, TheoDoiBaoBiFull::getTenVatTu),
                textCol("20. ĐVT", 80, TheoDoiBaoBiFull::getDvt),
                numCol("21. SL định mức", 120, TheoDoiBaoBiFull::getSoLuongTheoDinhMuc),
                numCol("22. SL lãnh theo HĐ", 130, TheoDoiBaoBiFull::getSoLuongLanhTheoHd),
                numCol("23. Tồn ngậm", 110, TheoDoiBaoBiFull::getTonNgam),
                numCol("24. SL phân bổ mới", 130, TheoDoiBaoBiFull::getSlPhanBoMoi),
                numCol("25. SL phân bổ", 115, TheoDoiBaoBiFull::getSlPhanBo),
                numCol("26. LXH", 100, TheoDoiBaoBiFull::getLxh),
                numCol("27. TBB", 100, TheoDoiBaoBiFull::getTbb),
                numCol("28. KH phân bổ", 115, TheoDoiBaoBiFull::getKhPhanBo),
                numCol("29. Tổng gợi ý lãnh BB", 150, TheoDoiBaoBiFull::getTongSlGoiYLanhBb),
                numCol("30. SL cần lấy", 115, TheoDoiBaoBiFull::getSoLuongCanLay),
                textCol("31. Loại phiếu", 110, TheoDoiBaoBiFull::getLoaiPhieu),
                textCol("32. Chưa thay BB", 120, TheoDoiBaoBiFull::getChuaThayBaoBi),
                textCol("33. Ghi chú", 180, TheoDoiBaoBiFull::getGhiChu),
                textCol("34. Trạng thái", 120, TheoDoiBaoBiFull::getTrangThai),
                numCol("35. Tồn kho VT", 120, TheoDoiBaoBiFull::getTonKhoVatTu),
                numCol("36. Tồn kho tổng", 125, TheoDoiBaoBiFull::getTonKhoTong)
        );

        VBox box = new VBox(table);
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(box, Priority.ALWAYS);
        box.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 10; "
                + "-fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-padding: 6;");
        return box;
    }

    private TableColumn<TheoDoiBaoBiFull, String> textCol(
            String title, double width, Function<TheoDoiBaoBiFull, String> getter
    ) {
        TableColumn<TheoDoiBaoBiFull, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new SimpleStringProperty(getter.apply(c.getValue())));
        return col;
    }

    private TableColumn<TheoDoiBaoBiFull, LocalDate> dateCol(
            String title, double width, Function<TheoDoiBaoBiFull, LocalDate> getter
    ) {
        TableColumn<TheoDoiBaoBiFull, LocalDate> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new SimpleObjectProperty<>(getter.apply(c.getValue())));
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? "" : DATE_FMT.format(item));
            }
        });
        return col;
    }


    private TableColumn<TheoDoiBaoBiFull, BigDecimal> numCol(
            String title, double width, Function<TheoDoiBaoBiFull, BigDecimal> getter
    ) {
        TableColumn<TheoDoiBaoBiFull, BigDecimal> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new SimpleObjectProperty<>(getter.apply(c.getValue())));
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setStyle(empty ? "" : "-fx-alignment: CENTER-RIGHT;");
                setText((empty || item == null) ? "" : NUM_FMT.format(item));
            }
        });
        return col;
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
}