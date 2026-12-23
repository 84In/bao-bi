package com.stapimex.baobi.controller;

import com.stapimex.baobi.dao.DonHangDao;
import com.stapimex.baobi.model.DonHang;
import com.stapimex.baobi.model.TrangThaiDonHang;
import com.stapimex.baobi.view.ChuyenHopDongDialog;
import com.stapimex.baobi.view.DoiMaVatTuDialog;
import com.stapimex.baobi.view.DonHangView;
import com.stapimex.baobi.view.NhapVatTuHopDongDialog;
import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.util.Duration;

import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class DonHangController {

    private static final DecimalFormat KPI_FMT = new DecimalFormat("#,##0");

    private final DonHangView view;
    private final DonHangDao dao;
    private final ExecutorService dbExecutor;
    private final PauseTransition searchDebounce = new PauseTransition(Duration.millis(250));
    private final AtomicLong loadSequence = new AtomicLong(0);

    private DonHang selectedDonHang = null;
    private boolean updatingFilters = false;
    private boolean syncingSelection = false;
    private Runnable onMaterialsChanged;

    private record LoadSnapshot(
            List<DonHang> orders,
            List<String> customers,
            long tongDon,
            long dangXuLy,
            long tamNgung,
            long daHoanThanh
    ) {
    }

    public DonHangController(DonHangView view, DonHangDao dao) {
        this.view = view;
        this.dao = dao;
        this.dbExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread t = new Thread(runnable, "baobi-donhang-db");
            t.setDaemon(true);
            return t;
        });

        bindEvents();
        bindEnterNavigation();
        loadData(null, true);
    }

    // ==================== GẮN SỰ KIỆN ====================
    private void bindEvents() {
        searchDebounce.setOnFinished(e -> loadData(getSelectedId(), false));


        view.getTxtTimKiem().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingFilters) {
                searchDebounce.playFromStart();
            }
        });
        view.getTxtTimKiem().setOnAction(e -> {
            searchDebounce.stop();
            loadData(getSelectedId(), false);
        });

        view.getCboFilterTrangThai().valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingFilters) {
                loadData(getSelectedId(), false);
            }
        });

        view.getCboFilterKhachHang().valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingFilters) {
                loadData(getSelectedId(), false);
            }
        });

        view.getBtnXoaLoc().setOnAction(e -> resetFilters());

        view.getTable().getSelectionModel().selectedItemProperty().addListener((obs, oldRow, newRow) -> {
            if (syncingSelection) {
                return;
            }
            if (newRow != null) {
                populateForm(newRow);
            }
        });

        view.getBtnLamMoi().setOnAction(e -> loadData(getSelectedId(), true));
        view.getBtnNhapVatTu().setOnAction(e -> openNhapVatTuDialog());
        view.getBtnDoiMaVatTu().setOnAction(e -> openDoiMaVatTuDialog());
        view.getBtnChuyenHd().setOnAction(e -> openChuyenHopDongDialog());
        view.getBtnThemHeader().setOnAction(e -> clearForm());
        view.getBtnTaoMoi().setOnAction(e -> clearForm());
        view.getBtnLuu().setOnAction(e -> handleSave());
        view.getBtnTamNgung().setOnAction(e -> handleTogglePause());
        view.getBtnHoanThanh().setOnAction(e -> handleMarkComplete());
        view.getBtnXoa().setOnAction(e -> handleDelete());
        view.getBtnXuatExcel().setOnAction(e -> showAlert(
                Alert.AlertType.INFORMATION,
                "Xuất Excel",
                "Chức năng xuất Excel sẽ nối Apache POI ở tầng Service sau khi hoàn tất CRUD."
        ));
    }

    // ==================== NẠP & LỌC DỮ LIỆU ====================
    public void loadData(Long reselectId, boolean reloadCustomers) {
        long requestId = loadSequence.incrementAndGet();
        String keyword = safeTrim(view.getTxtTimKiem().getText());
        TrangThaiDonHang statusFilter = view.getCboFilterTrangThai().getValue();
        String customerRaw = view.getCboFilterKhachHang().getValue();
        String customerFilter = (customerRaw == null || DonHangView.ALL_CUSTOMERS.equals(customerRaw))
                ? null : customerRaw;

        view.setStatus("Đang tải dữ liệu từ bao_bi_tan_long...", false);

        Task<LoadSnapshot> task = new Task<>() {
            @Override
            protected LoadSnapshot call() {
                if (requestId != loadSequence.get()) {
                    return null;
                }
                List<DonHang> orders = dao.search(keyword, customerFilter, statusFilter);
                List<String> customers = reloadCustomers ? dao.findAllKhachHang() : null;
                long tong = dao.countAll();
                long dang = dao.countByTrangThai(TrangThaiDonHang.DANG_XU_LY);
                long ngung = dao.countByTrangThai(TrangThaiDonHang.TAM_NGUNG);
                long xong = dao.countByTrangThai(TrangThaiDonHang.DA_HOAN_THANH);
                return new LoadSnapshot(orders, customers, tong, dang, ngung, xong);
            }
        };

        task.setOnSucceeded(e -> {
            LoadSnapshot snap = task.getValue();
            if (snap == null || requestId != loadSequence.get()) {
                return;
            }

            if (snap.customers() != null) {
                refreshCustomerFilter(snap.customers());
            }

            syncingSelection = true;
            try {
                view.getMasterData().setAll(snap.orders());
                reselectOrder(reselectId);
            } finally {
                syncingSelection = false;
            }

            view.getLblTongDon().setText(KPI_FMT.format(snap.tongDon()));
            view.getLblDangXuLy().setText(KPI_FMT.format(snap.dangXuLy()));
            view.getLblTamNgung().setText(KPI_FMT.format(snap.tamNgung()));
            view.getLblHoanThanh().setText(KPI_FMT.format(snap.daHoanThanh()));
            view.getLblDemDong().setText("Hiển thị " + snap.orders().size() + " / " + snap.tongDon() + " dòng");
            view.setStatus("Sẵn sàng · Đã nạp " + snap.orders().size() + " hợp đồng.", false);
        });

        task.setOnFailed(e -> {
            if (requestId != loadSequence.get()) {
                return;
            }
            String msg = extractMessage(task.getException());
            view.setStatus("Lỗi tải dữ liệu: " + msg, true);
            showAlert(Alert.AlertType.ERROR, "Lỗi kết nối CSDL", "Không thể tải danh sách đơn hàng:\n" + msg);
        });

        dbExecutor.submit(task);
    }

    private void refreshCustomerFilter(List<String> customers) {
        String current = view.getCboFilterKhachHang().getValue();
        updatingFilters = true;
        try {
            view.getCboFilterKhachHang().getItems().clear();
            view.getCboFilterKhachHang().getItems().add(DonHangView.ALL_CUSTOMERS);
            view.getCboFilterKhachHang().getItems().addAll(customers);
            if (current != null && view.getCboFilterKhachHang().getItems().contains(current)) {
                view.getCboFilterKhachHang().setValue(current);
            } else {
                view.getCboFilterKhachHang().setValue(DonHangView.ALL_CUSTOMERS);
            }
        } finally {
            updatingFilters = false;
        }
    }

    private void reselectOrder(Long targetId) {
        if (targetId == null) {
            view.getTable().getSelectionModel().clearSelection();
            return;
        }
        for (DonHang dh : view.getMasterData()) {
            if (targetId.equals(dh.getIdDonHang())) {
                view.getTable().getSelectionModel().select(dh);
                view.getTable().scrollTo(dh);
                populateForm(dh);
                return;
            }
        }
        clearFormStateOnly();
    }

    private void resetFilters() {
        searchDebounce.stop();
        updatingFilters = true;
        try {
            view.getTxtTimKiem().clear();
            view.getCboFilterTrangThai().setValue(null);
            view.getCboFilterKhachHang().setValue(DonHangView.ALL_CUSTOMERS);
        } finally {
            updatingFilters = false;
        }
        loadData(getSelectedId(), false);
    }

    // ==================== FORM & THAO TÁC CRUD ====================
    private void populateForm(DonHang dh) {
        selectedDonHang = dh;
        TrangThaiDonHang tt = dh.getTrangThai() == null ? TrangThaiDonHang.DANG_XU_LY : dh.getTrangThai();

        view.getTxtHopDong().setText(safe(dh.getHopDong()));
        view.getTxtTenHang().setText(safe(dh.getTenHang()));
        view.getTxtSize().setText(safe(dh.getSize()));
        view.getTxtHieuBaoBi().setText(safe(dh.getHieuBB()));
        view.getTxtKhachHang().setText(safe(dh.getKhachHang()));
        view.getTxtQuiTrinh().setText(safe(dh.getQuiTrinh()));
        view.getTxtQuiCach().setText(safe(dh.getQuiCach()));
        view.getTxtNgayHaccp().setText(safe(dh.getNgayHACCP()));
        view.getTxtTruyXuat().setText(safe(dh.getTruyXuat()));
        view.getTxtApsx().setText(safe(dh.getApsx()));
        view.getTxtTlsx().setText(dh.getTlsx() == null ? "0" : String.valueOf(dh.getTlsx()));
        view.getTxtChungNhan().setText(safe(dh.getChungNhan()));
        view.getDpHanHoanThanh().setValue(dh.getThoiGianHoanThanh());
        view.getCboTrangThai().setValue(tt);
        view.getTxtGhiChu().setText(safe(dh.getGhiChu()));

        view.setFormEditMode(dh.getIdDonHang(), tt);
    }

    private void clearForm() {
        syncingSelection = true;
        try {
            view.getTable().getSelectionModel().clearSelection();
        } finally {
            syncingSelection = false;
        }
        clearFormStateOnly();
        view.getTxtHopDong().requestFocus();
    }

    private void clearFormStateOnly() {
        selectedDonHang = null;
        view.getTxtHopDong().clear();
        view.getTxtTenHang().clear();
        view.getTxtSize().clear();
        view.getTxtHieuBaoBi().clear();
        view.getTxtKhachHang().clear();
        view.getTxtQuiTrinh().clear();
        view.getTxtQuiCach().clear();
        view.getTxtNgayHaccp().clear();
        view.getTxtTruyXuat().clear();
        view.getTxtApsx().clear();
        view.getTxtTlsx().setText("0");
        view.getTxtChungNhan().clear();
        view.getDpHanHoanThanh().setValue(null);
        view.getDpHanHoanThanh().getEditor().clear();
        view.getCboTrangThai().setValue(TrangThaiDonHang.DANG_XU_LY);
        view.getTxtGhiChu().clear();
        view.setFormEditMode(null, null);
    }

    private void handleSave() {
        DonHang payload;
        try {
            payload = buildValidatedPayload();
        } catch (IllegalArgumentException ex) {
            showAlert(Alert.AlertType.WARNING, "Dữ liệu chưa hợp lệ", ex.getMessage());
            return;
        }

        boolean isInsert = payload.getIdDonHang() == null;
        view.setBusy(true);
        view.setStatus(isInsert ? "Đang thêm hợp đồng mới..." : "Đang lưu thay đổi...", false);

        Task<Long> task = new Task<>() {
            @Override
            protected Long call() {
                if (dao.existsByKey(payload.getHopDong(), payload.getTenHang(), payload.getSize(), payload.getIdDonHang())) {
                    throw new IllegalStateException("Đã tồn tại hợp đồng có cùng bộ (Số HĐ, Tên hàng, Size): "
                            + payload.getHopDong() + " | " + payload.getTenHang() + " | " + payload.getSize());
                }
                if (isInsert) {
                    return dao.insert(payload);
                } else {
                    dao.update(payload);
                    return payload.getIdDonHang();
                }
            }
        };

        task.setOnSucceeded(e -> {
            view.setBusy(false);
            Long savedId = task.getValue();
            view.setStatus((isInsert ? "Đã thêm hợp đồng #" : "Đã cập nhật hợp đồng #") + savedId, false);
            loadData(savedId, true);
        });

        task.setOnFailed(e -> {
            view.setBusy(false);
            restoreActionButtonState();
            Throwable ex = task.getException();
            String msg = isDuplicateKeyError(ex)
                    ? "Đã tồn tại hợp đồng có cùng (Số HĐ, Tên hàng, Size) trên hệ thống."
                    : extractMessage(ex);
            view.setStatus("Không thể lưu: " + msg, true);
            showAlert(Alert.AlertType.WARNING, "Không thể lưu hợp đồng", msg);
        });

        dbExecutor.submit(task);
    }

    private void handleTogglePause() {
        if (selectedDonHang == null || selectedDonHang.getIdDonHang() == null) {
            return;
        }
        Long id = selectedDonHang.getIdDonHang();
        String hd = safe(selectedDonHang.getHopDong());
        TrangThaiDonHang current = selectedDonHang.getTrangThai();
        TrangThaiDonHang target = (current == TrangThaiDonHang.TAM_NGUNG)
                ? TrangThaiDonHang.DANG_XU_LY
                : TrangThaiDonHang.TAM_NGUNG;

        if (current == TrangThaiDonHang.DA_HOAN_THANH) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Đơn [" + hd + "] đang ở trạng thái Đã hoàn thành. Chuyển sang Tạm ngưng?",
                    ButtonType.OK, ButtonType.CANCEL);
            confirm.setHeaderText("Xác nhận đổi trạng thái");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }

        updateStatusAsync(id, hd, target);
    }

    private void handleMarkComplete() {
        if (selectedDonHang == null || selectedDonHang.getIdDonHang() == null) {
            return;
        }
        Long id = selectedDonHang.getIdDonHang();
        String hd = safe(selectedDonHang.getHopDong());

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Chốt hoàn thành hợp đồng [" + hd + " | " + safe(selectedDonHang.getTenHang())
                        + " | " + safe(selectedDonHang.getSize()) + "]?",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Xác nhận hoàn thành");
        confirm.showAndWait().ifPresent(res -> {
            if (res == ButtonType.OK) {
                updateStatusAsync(id, hd, TrangThaiDonHang.DA_HOAN_THANH);
            }
        });
    }

    private void updateStatusAsync(long id, String hopDong, TrangThaiDonHang target) {
        view.setBusy(true);
        view.setStatus("Đang đổi trạng thái [" + hopDong + "] -> " + target.getLabel() + "...", false);

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                dao.updateTrangThai(id, target, currentUser());
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            view.setBusy(false);
            view.setStatus("Đã chuyển [" + hopDong + "] sang " + target.getLabel() + ".", false);
            loadData(id, false);
        });

        task.setOnFailed(e -> {
            view.setBusy(false);
            restoreActionButtonState();
            String msg = extractMessage(task.getException());
            view.setStatus("Lỗi đổi trạng thái: " + msg, true);
            showAlert(Alert.AlertType.ERROR, "Lỗi cập nhật trạng thái", msg);
        });

        dbExecutor.submit(task);
    }

    private void handleDelete() {
        if (selectedDonHang == null || selectedDonHang.getIdDonHang() == null) {
            return;
        }
        Long id = selectedDonHang.getIdDonHang();
        String desc = safe(selectedDonHang.getHopDong()) + " | "
                + safe(selectedDonHang.getTenHang()) + " | " + safe(selectedDonHang.getSize());

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Xóa vĩnh viễn hợp đồng [" + desc + "] (ID #" + id + ")?\n"
                        + "Lưu ý: các nhật ký/phân bổ vật tư liên quan sẽ không tự xóa.",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Xác nhận xóa hợp đồng");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        view.setBusy(true);
        view.setStatus("Đang xóa hợp đồng [" + desc + "]...", false);

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                dao.delete(id);
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            view.setBusy(false);
            clearForm();
            view.setStatus("Đã xóa hợp đồng [" + desc + "].", false);
            loadData(null, true);
        });

        task.setOnFailed(e -> {
            view.setBusy(false);
            restoreActionButtonState();
            String msg = extractMessage(task.getException());
            view.setStatus("Lỗi xóa hợp đồng: " + msg, true);
            showAlert(Alert.AlertType.ERROR, "Không thể xóa hợp đồng", msg);
        });

        dbExecutor.submit(task);
    }

    // ==================== VALIDATION & TIỆN ÍCH ====================
    private DonHang buildValidatedPayload() {
        String hopDong = requireNonBlank(view.getTxtHopDong().getText(), "Số hợp đồng", 100);
        String tenHang = requireNonBlank(view.getTxtTenHang().getText(), "Tên hàng", 255);
        String size = requireNonBlank(view.getTxtSize().getText(), "Size", 100);

        String hieuBB = checkMaxLength(view.getTxtHieuBaoBi().getText(), "Hiệu bao bì", 150);
        String khachHang = checkMaxLength(view.getTxtKhachHang().getText(), "Khách hàng", 255);
        String quiTrinh = checkMaxLength(view.getTxtQuiTrinh().getText(), "Qui trình", 100);
        String quiCach = checkMaxLength(view.getTxtQuiCach().getText(), "Qui cách", 255);
        String ngayHaccp = checkMaxLength(view.getTxtNgayHaccp().getText(), "Ngày HACCP", 50);
        String truyXuat = checkMaxLength(view.getTxtTruyXuat().getText(), "Truy xuất", 100);
        String apsx = checkMaxLength(view.getTxtApsx().getText(), "APSX", 100);
        String chungNhan = checkMaxLength(view.getTxtChungNhan().getText(), "Chứng nhận", 150);
        String ghiChu = safeTrim(view.getTxtGhiChu().getText());

        int tlsx = parseNonNegativeInt(view.getTxtTlsx().getText());
        LocalDate hanHoanThanh = parseDateStrict(view.getDpHanHoanThanh());
        TrangThaiDonHang trangThai = view.getCboTrangThai().getValue() == null
                ? TrangThaiDonHang.DANG_XU_LY
                : view.getCboTrangThai().getValue();

        DonHang dh = new DonHang();
        if (selectedDonHang != null) {
            dh.setIdDonHang(selectedDonHang.getIdDonHang());
        }
        dh.setHopDong(hopDong);
        dh.setTenHang(tenHang);
        dh.setSize(size);
        dh.setHieuBB(hieuBB);
        dh.setKhachHang(khachHang);
        dh.setQuiTrinh(quiTrinh);
        dh.setQuiCach(quiCach);
        dh.setNgayHACCP(ngayHaccp);
        dh.setTruyXuat(truyXuat);
        dh.setApsx(apsx);
        dh.setTlsx(tlsx);
        dh.setChungNhan(chungNhan);
        dh.setThoiGianHoanThanh(hanHoanThanh);
        dh.setTrangThai(trangThai);
        dh.setGhiChu(ghiChu);
        dh.setNguoiCapNhat(currentUser());
        return dh;
    }

    private String requireNonBlank(String raw, String fieldLabel, int maxLen) {
        String val = safeTrim(raw);
        if (val.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập " + fieldLabel + ".");
        }
        if (val.length() > maxLen) {
            throw new IllegalArgumentException(fieldLabel + " vượt quá " + maxLen + " ký tự.");
        }
        return val;
    }

    private String checkMaxLength(String raw, String fieldLabel, int maxLen) {
        String val = safeTrim(raw);
        if (val.length() > maxLen) {
            throw new IllegalArgumentException(fieldLabel + " vượt quá " + maxLen + " ký tự.");
        }
        return val;
    }

    private int parseNonNegativeInt(String raw) {
        String cleaned = safeTrim(raw).replace(",", "").replace(" ", "");
        if (cleaned.isEmpty()) {
            return 0;
        }
        try {
            int val = Integer.parseInt(cleaned);
            if (val < 0) {
                throw new IllegalArgumentException("TLSX không được nhỏ hơn 0.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("TLSX phải là số nguyên hợp lệ (VD: 505).");
        }
    }

    private LocalDate parseDateStrict(DatePicker picker) {
        String text = safeTrim(picker.getEditor().getText());
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text, DonHangView.DATE_FMT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Hạn hoàn thành phải theo định dạng dd/MM/yyyy (VD: 25/12/2026).");
        }
    }

    private void restoreActionButtonState() {
        if (selectedDonHang != null) {
            view.setFormEditMode(selectedDonHang.getIdDonHang(), selectedDonHang.getTrangThai());
        } else {
            view.setFormEditMode(null, null);
        }
    }

    private Long getSelectedId() {
        return selectedDonHang == null ? null : selectedDonHang.getIdDonHang();
    }

    private String currentUser() {
        return System.getProperty("user.name", "UNKNOWN");
    }

    private boolean isDuplicateKeyError(Throwable ex) {
        Throwable curr = ex;
        while (curr != null) {
            if (curr instanceof SQLException sqlEx && sqlEx.getErrorCode() == 1062) {
                return true;
            }
            curr = curr.getCause();
        }
        return false;
    }

    private String extractMessage(Throwable ex) {
        if (ex == null) {
            return "Lỗi không xác định.";
        }
        Throwable curr = ex;
        while (curr.getCause() != null && curr.getCause() != curr) {
            if (curr instanceof SQLException) {
                break;
            }
            curr = curr.getCause();
        }
        return (curr.getMessage() == null || curr.getMessage().isBlank())
                ? ex.getClass().getSimpleName()
                : curr.getMessage();
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type, content, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public void setOnMaterialsChanged(Runnable onMaterialsChanged) {
        this.onMaterialsChanged = onMaterialsChanged;
    }

    private void openNhapVatTuDialog() {
        Long idDh = selectedDonHang != null ? selectedDonHang.getIdDonHang() : null;
        NhapVatTuHopDongDialog dialog = new NhapVatTuHopDongDialog(idDh, currentUser());
        if (view.getScene() != null && view.getScene().getWindow() != null) {
            dialog.initOwner(view.getScene().getWindow());
        }
        dialog.showAndWait().ifPresent(saved -> {
            if (Boolean.TRUE.equals(saved)) {
                view.setStatus("Đã cập nhật danh sách vật tư cho hợp đồng.", false);
                if (onMaterialsChanged != null) {
                    onMaterialsChanged.run();
                }
            }
        });
    }

    private void openDoiMaVatTuDialog() {
        Long idDh = selectedDonHang != null ? selectedDonHang.getIdDonHang() : null;
        DoiMaVatTuDialog dialog = new DoiMaVatTuDialog(idDh, null, currentUser());
        if (view.getScene() != null && view.getScene().getWindow() != null) {
            dialog.initOwner(view.getScene().getWindow());
        }
        dialog.showAndWait().ifPresent(swapped -> {
            if (Boolean.TRUE.equals(swapped)) {
                view.setStatus("Đã đổi mã vật tư cho hợp đồng.", false);
                if (onMaterialsChanged != null) {
                    onMaterialsChanged.run();
                }
            }
        });
    }

    private void openChuyenHopDongDialog() {
        Long idDh = selectedDonHang != null ? selectedDonHang.getIdDonHang() : null;
        ChuyenHopDongDialog dialog = new ChuyenHopDongDialog(idDh, null, currentUser());
        if (view.getScene() != null && view.getScene().getWindow() != null) {
            dialog.initOwner(view.getScene().getWindow());
        }
        dialog.showAndWait().ifPresent(transferred -> {
            if (Boolean.TRUE.equals(transferred)) {
                view.setStatus("Đã thực hiện chuyển Hợp đồng.", false);
                if (onMaterialsChanged != null) {
                    onMaterialsChanged.run();
                }
            }
        });
    }

    public void shutdown() {
        searchDebounce.stop();
        dbExecutor.shutdownNow();
    }

    private void bindEnterNavigation() {
        List<Control> flow = List.of(
                view.getTxtHopDong(),
                view.getTxtTenHang(),
                view.getTxtSize(),
                view.getTxtHieuBaoBi(),
                view.getTxtKhachHang(),
                view.getTxtQuiTrinh(),
                view.getTxtQuiCach(),
                view.getTxtNgayHaccp(),
                view.getTxtTruyXuat(),
                view.getTxtApsx(),
                view.getTxtTlsx(),
                view.getTxtChungNhan(),
                view.getDpHanHoanThanh(),
                view.getCboTrangThai(),
                view.getTxtGhiChu()
        );

        for (int i = 0; i < flow.size(); i++) {
            Control curr = flow.get(i);
            Control next = (i + 1 < flow.size()) ? flow.get(i + 1) : null;

            curr.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() != KeyCode.ENTER) {
                    return;
                }
                // Ở ô Ghi chú: Shift+Enter xuống dòng, Enter lưu luôn
                if (curr == view.getTxtGhiChu() && event.isShiftDown()) {
                    return;
                }
                event.consume();
                if (next != null) {
                    focusControl(next);
                } else {
                    handleSave();
                }
            });
        }

        // Phím tắt lưu nhanh Ctrl+S trên toàn bộ View
        view.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN).match(event)) {
                event.consume();
                handleSave();
            }
        });
    }

    private void focusControl(Control control) {
        control.requestFocus();
        if (control instanceof TextField tf) {
            tf.selectAll();
        } else if (control instanceof DatePicker dp) {
            dp.getEditor().requestFocus();
            dp.getEditor().selectAll();
        }
    }
}