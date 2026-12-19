package com.stapimex.baobi.controller;

import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import com.stapimex.baobi.service.BaoBiFormulaService;
import com.stapimex.baobi.view.TheoDoiBaoBiEditDialog;
import com.stapimex.baobi.view.TheoDoiBaoBiFullView;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableRow;
import javafx.stage.FileChooser;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TheoDoiBaoBiFullController {

    private final TheoDoiBaoBiFullView view;
    private final TheoDoiBaoBiFullDao dao;
    private final ExecutorService executor;
    private final BaoBiFormulaService formulaService = new BaoBiFormulaService();

    public TheoDoiBaoBiFullController(TheoDoiBaoBiFullView view, TheoDoiBaoBiFullDao dao) {
        this.view = view;
        this.dao = dao;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "baobi-full-36-bg");
            t.setDaemon(true);
            return t;
        });

        bindEvents();
        loadFilters();
        loadData(true);
    }

    private void bindEvents() {
        view.getBtnSearch().setOnAction(e -> loadData(false));
        view.getTxtKeyword().setOnAction(e -> loadData(false));
        view.getBtnRefresh().setOnAction(e -> {
            loadFilters();
            loadData(true);
        });
        view.getBtnExportCsv().setOnAction(e -> exportCsv());
        view.getTable().setRowFactory(tv -> {
            TableRow<TheoDoiBaoBiFull> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    int rowIndex = row.getIndex();
                    TheoDoiBaoBiFull selected = row.getItem();

                    TheoDoiBaoBiEditDialog dialog = new TheoDoiBaoBiEditDialog(selected);
                    dialog.initOwner(view.getScene().getWindow());
                    dialog.showAndWait().ifPresent(updated -> {
                        // 1. Lưu xuống MariaDB (chỉ 1 bản ghi)
                        // dao.updateRow(updated);

                        // 2. Nếu DB có trigger/view tính lại cột công thức thì đọc lại ĐÚNG 1 dòng này
                        // TheoDoiBaoBiFull freshRow = dao.findOne(updated.getId()); // nếu không có thì dùng updated

                        // 3. Thay đúng index trong ObservableList -> chỉ repaint 1 dòng, giữ nguyên scroll/selection
                        ObservableList<TheoDoiBaoBiFull> items = view.getItems();
                        if (rowIndex >= 0 && rowIndex < items.size()) {
                            items.set(rowIndex, updated);
                            view.getTable().getSelectionModel().select(rowIndex);
                        }
                    });
                }
            });
            return row;
        });


    }

    private void loadFilters() {
        Task<FilterData> task = new Task<>() {
            @Override
            protected FilterData call() {
                return new FilterData(dao.findDistinctKhachHang(), dao.findDistinctTrangThai());
            }
        };
        task.setOnSucceeded(e -> {
            FilterData d = task.getValue();
            view.setFilterOptions(d.khachHang(), d.trangThai());
        });
        executor.submit(task);
    }

    public void loadData(boolean resetFilters) {
        if (resetFilters) {
            view.getTxtKeyword().clear();
            view.getCbKhachHang().setValue("Tất cả");
            view.getCbTrangThai().setValue("Tất cả");
        }

        String kw = view.getTxtKeyword().getText();
        String kh = view.getCbKhachHang().getValue();
        String tt = view.getCbTrangThai().getValue();
        int limit = view.getCbLimit().getValue() == null ? 500 : view.getCbLimit().getValue();

        view.setLoading(true);
        Task<List<TheoDoiBaoBiFull>> task = new Task<>() {
            @Override
            protected List<TheoDoiBaoBiFull> call() {
                List<TheoDoiBaoBiFull> rows = dao.search(kw, kh, tt, limit);
                Map<String, BigDecimal> quyDoiMap = dao.findQuyDoiBocPeMap();
                formulaService.applyFormulas(rows, quyDoiMap);
                return rows;
            }
        };

        task.setOnSucceeded(e -> {
            view.setLoading(false);
            view.setRows(task.getValue());
        });

        task.setOnFailed(e -> {
            view.setLoading(false);
            Throwable ex = task.getException();
            Alert err = new Alert(Alert.AlertType.ERROR,
                    "Không tải được bảng 36 cột:\n" + (ex != null ? ex.getMessage() : "Lỗi không xác định"),
                    ButtonType.OK);
            err.setHeaderText("Lỗi truy vấn CSDL");
            err.showAndWait();
        });

        executor.submit(task);
    }

    private void exportCsv() {
        if (view.getItems().isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION, "Không có dữ liệu để xuất.", ButtonType.OK);
            info.showAndWait();
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu file CSV theo dõi bao bì 36 cột");
        chooser.setInitialFileName("theo_doi_bao_bi_36_cot.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));

        File file = chooser.showSaveDialog(view.getScene() != null ? view.getScene().getWindow() : null);
        if (file == null) {
            return;
        }

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            // BOM để Excel mở tiếng Việt UTF-8 không lỗi font
            writer.write('\uFEFF');
            writer.write(String.join(",",
                    "1_ten_hang", "2_hieu_bao_bi", "3_khach_hang", "4_hop_dong", "5_qui_cach", "6_size",
                    "7_apsx", "8_tlsx", "9_dot_1_ngay", "9_dot_1_so_luong", "9_dot_2_ngay", "9_dot_2_so_luong",
                    "9_dot_3_ngay", "9_dot_3_so_luong", "10_ton_ra_kiem", "11_nhap", "12_xuat",
                    "13_sl_chuyen_an_phu", "14_sl_thung_can_bao_goi_them", "15_sl_thung_can_nhan_them",
                    "16_chung_nhan", "17_thoi_gian_hoan_thanh", "18_ma_vat_tu", "19_ten_vat_tu", "20_dvt",
                    "21_so_luong_theo_dinh_muc", "22_so_luong_lanh_theo_hd", "23_ton_ngam", "24_sl_phan_bo_moi",
                    "25_sl_phan_bo", "26_lxh", "27_tbb", "28_kh_phan_bo", "29_tong_sl_goi_y_lanh_bb",
                    "30_so_luong_can_lay", "31_loai_phieu", "32_chua_thay_bao_bi", "33_ghi_chu",
                    "34_trang_thai", "35_ton_kho_vat_tu", "36_ton_kho_tong"
            ));
            writer.newLine();

            for (TheoDoiBaoBiFull r : view.getItems()) {
                writer.write(String.join(",",
                        csv(r.getTenHang()), csv(r.getHieuBaoBi()), csv(r.getKhachHang()),
                        csv(r.getHopDong()), csv(r.getQuiCach()), csv(r.getSize()),
                        csv(r.getApsx()), csv(r.getTlsx()), csv(r.getDot1Ngay()), csv(r.getDot1SoLuong()),
                        csv(r.getDot2Ngay()), csv(r.getDot2SoLuong()), csv(r.getDot3Ngay()), csv(r.getDot3SoLuong()),
                        csv(r.getTonRaKiem()), csv(r.getNhap()), csv(r.getXuat()),
                        csv(r.getSlChuyenAnPhu()), csv(r.getSlThungCanBaoGoiThem()), csv(r.getSlThungCanNhanThem()),
                        csv(r.getChungNhan()), csv(r.getThoiGianHoanThanh()), csv(r.getMaVatTu()),
                        csv(r.getTenVatTu()), csv(r.getDvt()), csv(r.getSoLuongTheoDinhMuc()),
                        csv(r.getSoLuongLanhTheoHd()), csv(r.getTonNgam()), csv(r.getSlPhanBoMoi()),
                        csv(r.getSlPhanBo()), csv(r.getLxh()), csv(r.getTbb()), csv(r.getKhPhanBo()),
                        csv(r.getTongSlGoiYLanhBb()), csv(r.getSoLuongCanLay()), csv(r.getLoaiPhieu()),
                        csv(r.getChuaThayBaoBi()), csv(r.getGhiChu()), csv(r.getTrangThai()),
                        csv(r.getTonKhoVatTu()), csv(r.getTonKhoTong())
                ));
                writer.newLine();
            }

            Alert ok = new Alert(Alert.AlertType.INFORMATION, "Đã xuất CSV thành công:\n" + file.getAbsolutePath(), ButtonType.OK);
            ok.showAndWait();
        } catch (Exception ex) {
            Alert err = new Alert(Alert.AlertType.ERROR, "Lỗi xuất CSV:\n" + ex.getMessage(), ButtonType.OK);
            err.showAndWait();
        }
    }

    private String csv(Object val) {
        if (val == null) {
            return "";
        }
        String s = val.toString().replace("\"", "\"\"");
        return "\"" + s + "\"";
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private record FilterData(List<String> khachHang, List<String> trangThai) {
    }
}