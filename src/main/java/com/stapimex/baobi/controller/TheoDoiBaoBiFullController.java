package com.stapimex.baobi.controller;

import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import com.stapimex.baobi.service.BaoBiFormulaService;
import com.stapimex.baobi.service.TheoDoiBaoBiSaveService;
import com.stapimex.baobi.view.ChuyenHopDongDialog;
import com.stapimex.baobi.view.DoiMaVatTuDialog;
import com.stapimex.baobi.view.NhapVatTuHopDongDialog;
import com.stapimex.baobi.view.TheoDoiBaoBiEditDialog;
import com.stapimex.baobi.view.TheoDoiBaoBiFullView;
import com.stapimex.baobi.view.ui.Notification;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.FileChooser;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

public class TheoDoiBaoBiFullController {

    private static final long QUY_DOI_CACHE_TTL_MS = 5 * 60 * 1000L;

    private final TheoDoiBaoBiFullView view;
    private final TheoDoiBaoBiFullDao dao;
    private final TheoDoiBaoBiSaveService saveService;
    private final Supplier<String> currentActorSupplier;
    private final ExecutorService executor;
    private final BaoBiFormulaService formulaService = new BaoBiFormulaService();
    private final AtomicLong loadSequence = new AtomicLong(0);

    private volatile Map<String, BigDecimal> cachedQuyDoiMap;
    private volatile long quyDoiLoadedAtMs = 0L;
    private boolean loadingForEdit = false;
    private boolean updatingFilterOptions = false;

    public TheoDoiBaoBiFullController(TheoDoiBaoBiFullView view, TheoDoiBaoBiFullDao dao) {
        this(view, dao, new TheoDoiBaoBiSaveService(), () -> System.getProperty("user.name"));
    }

    public TheoDoiBaoBiFullController(
            TheoDoiBaoBiFullView view,
            TheoDoiBaoBiFullDao dao,
            TheoDoiBaoBiSaveService saveService,
            Supplier<String> currentActorSupplier
    ) {
        this.view = view;
        this.dao = dao;
        this.saveService = saveService;
        this.currentActorSupplier = currentActorSupplier != null ? currentActorSupplier : () -> "system";
        AtomicInteger threadIdx = new AtomicInteger(1);
        this.executor = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "baobi-full-36-bg-" + threadIdx.getAndIncrement());
            t.setDaemon(true);
            return t;
        });

        bindEvents();
        loadFilters();
        loadData(true, false);
    }

    private void bindEvents() {
        view.getBtnSearch().setOnAction(e -> loadData(false, false));
        view.getTxtKeyword().setOnAction(e -> loadData(false, false));
        view.setOnKeywordSuggestionChosen(() -> loadData(false, false));
        view.getCbLimit().setOnAction(e -> {
            if (!updatingFilterOptions) {
                loadData(false, false);
            }
        });
        view.getCbKhachHang().setOnAction(e -> {
            if (!updatingFilterOptions) {
                loadData(false, false);
            }
        });
        view.getCbTrangThai().setOnAction(e -> {
            if (!updatingFilterOptions) {
                loadData(false, false);
            }
        });
        view.getBtnRefresh().setOnAction(e -> {
            loadFilters();
            loadData(true, true);
        });
        view.getBtnNhapVatTu().setOnAction(e -> openNhapVatTuDialog());
        view.getBtnDoiMaVatTu().setOnAction(e -> openDoiMaVatTuDialog());
        view.getBtnChuyenHd().setOnAction(e -> openChuyenHopDongDialog());
        view.getBtnExportCsv().setOnAction(e -> exportCsv());
        view.setOnRowDoubleClick(this::openEditDialogWithFreshData);
    }

    private void openNhapVatTuDialog() {
        TheoDoiBaoBiFull selected = view.getTable().getSelectionModel().getSelectedItem();
        Long initialIdDonHang = (selected != null && selected.getIdDonHang() > 0)
                ? selected.getIdDonHang()
                : null;
        NhapVatTuHopDongDialog dialog = new NhapVatTuHopDongDialog(initialIdDonHang, currentActorSupplier.get());
        if (view.getScene() != null && view.getScene().getWindow() != null) {
            dialog.initOwner(view.getScene().getWindow());
        }
        dialog.showAndWait().ifPresent(saved -> {
            if (Boolean.TRUE.equals(saved)) {
                loadData(false, false);
            }
        });
    }

    private void openDoiMaVatTuDialog() {
        TheoDoiBaoBiFull selected = view.getTable().getSelectionModel().getSelectedItem();
        Long initialIdDonHang = (selected != null && selected.getIdDonHang() > 0) ? selected.getIdDonHang() : null;
        Long initialIdVatTu = (selected != null && selected.getIdVatTu() > 0) ? selected.getIdVatTu() : null;

        DoiMaVatTuDialog dialog = new DoiMaVatTuDialog(initialIdDonHang, initialIdVatTu, currentActorSupplier.get());
        if (view.getScene() != null && view.getScene().getWindow() != null) {
            dialog.initOwner(view.getScene().getWindow());
        }
        dialog.showAndWait().ifPresent(swapped -> {
            if (Boolean.TRUE.equals(swapped)) {
                loadData(false, false);
            }
        });
    }

    private void openChuyenHopDongDialog() {
        TheoDoiBaoBiFull selected = view.getTable().getSelectionModel().getSelectedItem();
        Long initialIdDonHang = (selected != null && selected.getIdDonHang() > 0) ? selected.getIdDonHang() : null;
        Long initialIdVatTu = (selected != null && selected.getIdVatTu() > 0) ? selected.getIdVatTu() : null;

        ChuyenHopDongDialog dialog = new ChuyenHopDongDialog(initialIdDonHang, initialIdVatTu, currentActorSupplier.get());
        if (view.getScene() != null && view.getScene().getWindow() != null) {
            dialog.initOwner(view.getScene().getWindow());
        }
        dialog.showAndWait().ifPresent(transferred -> {
            if (Boolean.TRUE.equals(transferred)) {
                loadData(false, false);
            }
        });
    }

    /**
     * Gọi về CSDL lấy dữ liệu mới nhất của dòng được chọn trước khi mở hộp thoại chỉnh sửa.
     */
    private void openEditDialogWithFreshData(int rowIndex, TheoDoiBaoBiFull selected) {
        if (selected == null || loadingForEdit) {
            return;
        }
        loadingForEdit = true;
        view.setLoading(true, "Đang tải dữ liệu mới từ CSDL...");

        Task<Optional<TheoDoiBaoBiFull>> task = new Task<>() {
            @Override
            protected Optional<TheoDoiBaoBiFull> call() {
                Optional<TheoDoiBaoBiFull> freshOpt = dao.findFreshRow(selected);
                if (freshOpt.isPresent()) {
                    Map<String, BigDecimal> quyDoiMap = getQuyDoiMap(false);
                    formulaService.applyFormulas(List.of(freshOpt.get()), quyDoiMap);
                }
                return freshOpt;
            }
        };

        task.setOnSucceeded(e -> {
            loadingForEdit = false;
            view.setLoading(false);

            Optional<TheoDoiBaoBiFull> freshOpt = task.getValue();
            if (freshOpt == null || freshOpt.isEmpty()) {
                showErrorSafe("Không tìm thấy", "Dòng dữ liệu không còn trên CSDL. Đang tải lại bảng.");
                loadData(false, false);
                return;
            }

            TheoDoiBaoBiFull fresh = freshOpt.get();
            ObservableList<TheoDoiBaoBiFull> items = view.getItems();
            int targetIdx = findRowIndex(items, rowIndex, selected, fresh);
            if (targetIdx >= 0 && targetIdx < items.size()) {
                items.set(targetIdx, fresh);
                view.getTable().getSelectionModel().select(targetIdx);
            }

            TheoDoiBaoBiEditDialog dialog = new TheoDoiBaoBiEditDialog(fresh);
            if (view.getScene() != null && view.getScene().getWindow() != null) {
                dialog.initOwner(view.getScene().getWindow());
            }

            dialog.showAndWait().ifPresent(editResult -> {
                String actor = currentActorSupplier.get();
                submitSaveWithConflictCheck(
                        targetIdx,
                        editResult.baseSnapshot(),
                        editResult.editedRow(),
                        actor,
                        false
                );
            });
        });

        task.setOnFailed(e -> {
            loadingForEdit = false;
            view.setLoading(false);
            Throwable ex = task.getException();
            if (ex != null) {
                ex.printStackTrace();
            }
            showErrorSafe(
                    "Lỗi tải dữ liệu",
                    "Không thể lấy dữ liệu mới nhất từ CSDL trước khi chỉnh sửa:\n"
                            + (ex != null ? ex.getMessage() : "Lỗi không xác định")
            );
        });

        executor.submit(task);
    }

    private int findRowIndex(
            ObservableList<TheoDoiBaoBiFull> items,
            int preferredIndex,
            TheoDoiBaoBiFull original,
            TheoDoiBaoBiFull fresh
    ) {
        if (preferredIndex >= 0 && preferredIndex < items.size()) {
            TheoDoiBaoBiFull atIdx = items.get(preferredIndex);
            if (atIdx == original || sameRowKey(atIdx, fresh)) {
                return preferredIndex;
            }
        }
        for (int i = 0; i < items.size(); i++) {
            TheoDoiBaoBiFull candidate = items.get(i);
            if (candidate == original || sameRowKey(candidate, fresh)) {
                return i;
            }
        }
        return preferredIndex;
    }

    private boolean sameRowKey(TheoDoiBaoBiFull a, TheoDoiBaoBiFull b) {
        if (a == null || b == null) {
            return false;
        }
        if (a.getIdDonHang() > 0 && b.getIdDonHang() > 0 && a.getIdVatTu() > 0 && b.getIdVatTu() > 0) {
            return a.getIdDonHang() == b.getIdDonHang() && a.getIdVatTu() == b.getIdVatTu();
        }
        return Objects.equals(a.getHopDong(), b.getHopDong())
                && Objects.equals(a.getTenHang(), b.getTenHang())
                && Objects.equals(a.getSize(), b.getSize())
                && Objects.equals(a.getMaVatTu(), b.getMaVatTu());
    }

    private Map<String, BigDecimal> getQuyDoiMap(boolean forceRefresh) {
        long now = System.currentTimeMillis();
        Map<String, BigDecimal> current = cachedQuyDoiMap;
        if (!forceRefresh && current != null && (now - quyDoiLoadedAtMs) < QUY_DOI_CACHE_TTL_MS) {
            return current;
        }
        Map<String, BigDecimal> loaded = dao.findQuyDoiBocPeMap();
        cachedQuyDoiMap = loaded;
        quyDoiLoadedAtMs = System.currentTimeMillis();
        return loaded;
    }

    private void submitSaveWithConflictCheck(
            int rowIndex,
            TheoDoiBaoBiFull base,
            TheoDoiBaoBiFull mine,
            String actor,
            boolean forceOverride
    ) {
        view.setLoading(true, "Đang lưu thay đổi...");
        Task<TheoDoiBaoBiSaveService.SaveOutcome> task = new Task<>() {
            @Override
            protected TheoDoiBaoBiSaveService.SaveOutcome call() throws Exception {
                try (Connection conn = DatabaseConnection.getConnection()) {
                    TheoDoiBaoBiSaveService.SaveOutcome outcome = forceOverride
                            ? saveService.saveForceOverride(conn, mine, actor)
                            : saveService.saveWithConflictCheck(conn, base, mine, actor);
                    if (outcome.dbRow() != null
                            && (outcome.status() == TheoDoiBaoBiSaveService.SaveStatus.SAVED
                            || outcome.status() == TheoDoiBaoBiSaveService.SaveStatus.CONFLICT)) {
                        Map<String, BigDecimal> quyDoiMap = getQuyDoiMap(false);
                        formulaService.applyFormulas(List.of(outcome.dbRow()), quyDoiMap);
                    }
                    return outcome;
                }
            }
        };

        task.setOnSucceeded(e -> {
            view.setLoading(false);
            TheoDoiBaoBiSaveService.SaveOutcome outcome = task.getValue();
            ObservableList<TheoDoiBaoBiFull> items = view.getItems();

            switch (outcome.status()) {
                case SAVED -> {
                    TheoDoiBaoBiFull fresh = outcome.dbRow() != null ? outcome.dbRow() : mine;
                    int targetIdx = findRowIndex(items, rowIndex, null, fresh);
                    if (targetIdx >= 0 && targetIdx < items.size()) {
                        items.set(targetIdx, fresh);
                        view.getTable().getSelectionModel().select(targetIdx);
                    }
                    showInfoSafe("Đã lưu", "Cập nhật đầy đủ dòng theo dõi bao bì thành công.");
                }
                case CONFLICT -> handleConflict(rowIndex, mine, outcome, actor);
                case NOT_FOUND -> {
                    showErrorSafe("Không tìm thấy", "Dòng dữ liệu không còn trên CSDL. Đang tải lại bảng.");
                    loadData(false, false);
                }
            }
        });

        task.setOnFailed(e -> {
            view.setLoading(false);
            Throwable ex = task.getException();
            if (ex != null) {
                ex.printStackTrace();
            }
            showErrorSafe(
                    "Lỗi lưu CSDL",
                    "Không lưu được thay đổi:\n" + (ex != null ? ex.getMessage() : "Lỗi không xác định")
            );
        });

        executor.submit(task);
    }

    private void handleConflict(
            int rowIndex,
            TheoDoiBaoBiFull mine,
            TheoDoiBaoBiSaveService.SaveOutcome outcome,
            String actor
    ) {
        TheoDoiBaoBiFull dbRow = outcome.dbRow();
        String lastEditor = dbRow != null
                ? firstNonBlank(dbRow.getPbUpdatedBy(), dbRow.getClUpdatedBy(), "người dùng khác")
                : "người dùng khác";

        StringBuilder details = new StringBuilder();
        details.append("Bản ghi đã được ").append(lastEditor).append(" cập nhật trước đó.\n\n");
        for (TheoDoiBaoBiSaveService.FieldConflict c : outcome.conflicts()) {
            details.append("• ").append(c.label())
                    .append(" | Gốc: ").append(c.baseVal())
                    .append(" | Của bạn: ").append(c.mineVal())
                    .append(" | DB: ").append(c.dbVal())
                    .append("\n");
        }

        ButtonType btnKeepDb = new ButtonType("Lấy bản DB (tải lại)", ButtonBar.ButtonData.LEFT);
        ButtonType btnOverrideMine = new ButtonType("Sửa lại từ bản DB", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnForceOverride = new ButtonType("Ghi đè bản của tôi", ButtonBar.ButtonData.OTHER);
        ButtonType btnClose = new ButtonType("Bỏ qua / Giữ bảng", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert alert = new Alert(
                Alert.AlertType.WARNING,
                details.toString(),
                btnKeepDb,
                btnOverrideMine,
                btnForceOverride,
                btnClose
        );
        alert.setTitle("Xung đột dữ liệu khi lưu");
        alert.setHeaderText("Phát hiện 2 người chỉnh sửa trùng dữ liệu hợp đồng");
        if (view.getScene() != null && view.getScene().getWindow() != null) {
            alert.initOwner(view.getScene().getWindow());
        }

        alert.showAndWait().ifPresent(choice -> {
            if (choice == btnKeepDb) {
                loadData(false, false);
            } else if (choice == btnOverrideMine && dbRow != null) {
                TheoDoiBaoBiEditDialog retryDialog = new TheoDoiBaoBiEditDialog(dbRow);
                if (view.getScene() != null && view.getScene().getWindow() != null) {
                    retryDialog.initOwner(view.getScene().getWindow());
                }
                retryDialog.showAndWait().ifPresent(retryResult ->
                        submitSaveWithConflictCheck(
                                rowIndex,
                                retryResult.baseSnapshot(),
                                retryResult.editedRow(),
                                actor,
                                false
                        )
                );
            } else if (choice == btnForceOverride) {
                TheoDoiBaoBiFull forceRow = TheoDoiBaoBiSaveService.copyRow(mine);
                if (dbRow != null) {
                    if (forceRow.getIdDonHang() <= 0) forceRow.setIdDonHang(dbRow.getIdDonHang());
                    if (forceRow.getIdVatTu() <= 0) forceRow.setIdVatTu(dbRow.getIdVatTu());
                    if (forceRow.getMaVatTu() == null || forceRow.getMaVatTu().isBlank()) {
                        forceRow.setMaVatTu(dbRow.getMaVatTu());
                    }
                    if (forceRow.getHopDong() == null || forceRow.getHopDong().isBlank()) {
                        forceRow.setHopDong(dbRow.getHopDong());
                    }
                }
                submitSaveWithConflictCheck(rowIndex, null, forceRow, actor, true);
            }
        });
    }

    private String firstNonBlank(String a, String b, String fallback) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return fallback;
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
            updatingFilterOptions = true;
            try {
                view.setFilterOptions(d.khachHang(), d.trangThai());
            } finally {
                updatingFilterOptions = false;
            }
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            if (ex != null) ex.printStackTrace();
        });
        executor.submit(task);
    }

    public void loadData(boolean resetFilters) {
        loadData(resetFilters, false);
    }

    public void loadData(boolean resetFilters, boolean forceRefreshCache) {
        if (resetFilters) {
            updatingFilterOptions = true;
            try {
                view.getTxtKeyword().clear();
                view.getCbKhachHang().setValue("Tất cả");
                view.getCbTrangThai().setValue("Tất cả");
            } finally {
                updatingFilterOptions = false;
            }
        }

        long requestId = loadSequence.incrementAndGet();
        String kw = view.getTxtKeyword().getText();
        String kh = view.getCbKhachHang().getValue();
        String tt = view.getCbTrangThai().getValue();
        int limit = view.getCbLimit().getValue() == null ? 0 : view.getCbLimit().getValue();

        view.setLoading(true);
        Task<List<TheoDoiBaoBiFull>> task = new Task<>() {
            @Override
            protected List<TheoDoiBaoBiFull> call() {
                if (requestId != loadSequence.get()) {
                    return null;
                }
                CompletableFuture<Map<String, BigDecimal>> peFuture =
                        CompletableFuture.supplyAsync(() -> getQuyDoiMap(forceRefreshCache), executor);
                List<TheoDoiBaoBiFull> rows = dao.search(kw, kh, tt, limit);
                if (requestId != loadSequence.get()) {
                    return null;
                }
                Map<String, BigDecimal> quyDoiMap = peFuture.join();
                formulaService.applyFormulas(rows, quyDoiMap);
                return rows;
            }
        };

        boolean isUnfilteredLoad = (kw == null || kw.isBlank())
                && (kh == null || "Tất cả".equalsIgnoreCase(kh))
                && (tt == null || "Tất cả".equalsIgnoreCase(tt));

        task.setOnSucceeded(e -> {
            if (requestId != loadSequence.get()) {
                return;
            }
            List<TheoDoiBaoBiFull> rows = task.getValue();
            view.setLoading(false);
            if (rows != null) {
                view.setRows(rows);
                if (isUnfilteredLoad) {
                    view.updateSearchSuggestions(rows);
                }
            }
        });

        task.setOnFailed(e -> {
            if (requestId != loadSequence.get()) {
                return;
            }
            view.setLoading(false);
            Throwable ex = task.getException();
            if (ex != null) ex.printStackTrace();
            showErrorSafe("Lỗi truy vấn CSDL", "Không tải được bảng 36 cột:\n" + (ex != null ? ex.getMessage() : "Lỗi không xác định"));
        });

        executor.submit(task);
    }

    private void showInfoSafe(String title, String message) {
        if (view.getScene() != null) {
            Notification.showInfo(null, title, message, null);
        }
    }

    private void showErrorSafe(String title, String message) {
        if (view.getScene() != null) {
            Notification.showError(null, title, message, null);
        }
    }

    private void exportCsv() {
        if (view.getItems().isEmpty()) {
            showInfoSafe("Thông báo", "Không có dữ liệu để xuất.");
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

            showInfoSafe("Thông báo", "Đã xuất CSV thành công:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            ex.printStackTrace();
            showErrorSafe("Lỗi xuất CSV", "Lỗi xuất CSV:\n" + ex.getMessage());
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
