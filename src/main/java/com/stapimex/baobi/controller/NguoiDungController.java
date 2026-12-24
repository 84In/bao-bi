package com.stapimex.baobi.controller;

import com.stapimex.baobi.dao.NguoiDungDao;
import com.stapimex.baobi.model.NguoiDung;
import com.stapimex.baobi.model.UserSession;
import com.stapimex.baobi.model.VaiTro;
import com.stapimex.baobi.view.NguoiDungView;
import com.stapimex.baobi.view.ui.Notification;
import javafx.concurrent.Task;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NguoiDungController {

    private final NguoiDungView view;
    private final NguoiDungDao dao;
    private final ExecutorService executor;

    private List<NguoiDung> allUsersCache = new ArrayList<>();
    private NguoiDung selectedUser = null;

    public NguoiDungController(NguoiDungView view, NguoiDungDao dao) {
        this.view = view;
        this.dao = dao;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "baobi-user-mgmt");
            t.setDaemon(true);
            return t;
        });

        bindEvents();
        loadRolesAndUsers(null);
    }

    private void bindEvents() {
        view.getBtnLamMoi().setOnAction(e -> loadRolesAndUsers(selectedUser != null ? selectedUser.getIdNguoiDung() : null));

        view.getBtnThemHeader().setOnAction(e -> startCreateMode());
        view.getBtnLamTrong().setOnAction(e -> startCreateMode());

        view.getTxtTimKiem().textProperty().addListener((obs, o, n) -> applyFilters());
        view.getCboFilterVaiTro().valueProperty().addListener((obs, o, n) -> applyFilters());
        view.getCboFilterTrangThai().valueProperty().addListener((obs, o, n) -> {
            if (NguoiDungView.FILTER_DELETED.equals(n) && !view.getChkHienThiDaXoa().isSelected()) {
                view.getChkHienThiDaXoa().setSelected(true);
            }
            applyFilters();
        });
        view.getChkHienThiDaXoa().selectedProperty().addListener((obs, o, n) -> applyFilters());

        view.getBtnXoaLoc().setOnAction(e -> {
            view.getTxtTimKiem().clear();
            view.getCboFilterVaiTro().setValue(null);
            view.getCboFilterTrangThai().setValue(NguoiDungView.FILTER_ALL_STATUS);
            view.getChkHienThiDaXoa().setSelected(false);
            applyFilters();
        });

        view.getTable().getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            selectedUser = newSel;
            if (newSel == null) {
                view.setFormCreateMode();
            } else {
                view.setFormEditMode(newSel);
            }
        });

        view.getBtnLuu().setOnAction(e -> handleSave());
        view.getBtnToggleDangNhap().setOnAction(e -> handleToggleLogin());
        view.getBtnXoaMem().setOnAction(e -> handleSoftDeleteOrRestore());
    }

    private void startCreateMode() {
        selectedUser = null;
        view.getTable().getSelectionModel().clearSelection();
        view.setFormCreateMode();
        view.getTxtMaNhanVien().requestFocus();
    }

    public void loadRolesAndUsers(Integer selectUserId) {
        view.setStatus("Đang tải danh sách người dùng...");
        Task<LoadPayload> task = new Task<>() {
            @Override
            protected LoadPayload call() {
                boolean softDeleteReady = dao.ensureSoftDeleteSchema();
                List<VaiTro> roles = dao.findAllVaiTro();
                List<NguoiDung> users = dao.findAll(true);
                return new LoadPayload(roles, users, softDeleteReady);
            }
        };

        task.setOnSucceeded(e -> {
            LoadPayload data = task.getValue();
            view.setRoles(data.roles());
            allUsersCache = data.users();
            updateKpis();
            applyFilters();

            if (selectUserId != null) {
                view.getTable().getItems().stream()
                        .filter(u -> selectUserId.equals(u.getIdNguoiDung()))
                        .findFirst()
                        .ifPresent(u -> view.getTable().getSelectionModel().select(u));
            }

            if (!data.softDeleteReady()) {
                view.setStatus("Lưu ý: DB chưa có cột xóa mềm (da_xoa). Vui lòng chạy sql/01_add_user_soft_delete.sql.");
            } else {
                view.setStatus("Đã tải " + allUsersCache.size() + " bản ghi người dùng.");
            }
        });

        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            String msg = ex != null ? ex.getMessage() : "Không rõ nguyên nhân";
            view.setStatus("Lỗi tải người dùng: " + msg);
            Notification.showError(ownerWindow(), "Lỗi tải dữ liệu", "Không thể tải danh sách người dùng:\n" + msg, null);
        });

        executor.submit(task);
    }

    private void updateKpis() {
        long active = allUsersCache.stream().filter(NguoiDung::isHoatDong).count();
        long locked = allUsersCache.stream().filter(NguoiDung::isTamKhoa).count();
        long deleted = allUsersCache.stream().filter(NguoiDung::isDaXoa).count();
        long nonDeleted = active + locked;
        view.updateKpi(nonDeleted, active, locked, deleted);
    }

    private void applyFilters() {
        String kw = view.getTxtTimKiem().getText() == null
                ? ""
                : view.getTxtTimKiem().getText().trim().toLowerCase(Locale.ROOT);
        VaiTro roleFilter = view.getCboFilterVaiTro().getValue();
        String statusFilter = view.getCboFilterTrangThai().getValue();
        boolean showDeleted = view.getChkHienThiDaXoa().isSelected();

        List<NguoiDung> filtered = allUsersCache.stream()
                .filter(u -> {
                    if (u.isDaXoa() && !showDeleted && !NguoiDungView.FILTER_DELETED.equals(statusFilter)) {
                        return false;
                    }
                    if (roleFilter != null && roleFilter.getIdVaiTro() != null
                            && !roleFilter.getIdVaiTro().equals(u.getIdVaiTro())) {
                        return false;
                    }
                    if (NguoiDungView.FILTER_ACTIVE.equals(statusFilter) && !u.isHoatDong()) {
                        return false;
                    }
                    if (NguoiDungView.FILTER_LOCKED.equals(statusFilter) && !u.isTamKhoa()) {
                        return false;
                    }
                    if (NguoiDungView.FILTER_DELETED.equals(statusFilter) && !u.isDaXoa()) {
                        return false;
                    }
                    if (!kw.isEmpty()) {
                        String haystack = (safe(u.getMaNhanVien()) + " " + safe(u.getHoTen()) + " "
                                + safe(u.getTenDangNhap()) + " " + safe(u.getBoPhan()) + " "
                                + safe(u.getTenVaiTro())).toLowerCase(Locale.ROOT);
                        return haystack.contains(kw);
                    }
                    return true;
                })
                .toList();

        view.setTableData(filtered);
    }

    // ==================== SAVE (CREATE / UPDATE) ====================

    private void handleSave() {
        String maNv = view.getTxtMaNhanVien().getText().trim();
        String hoTen = view.getTxtHoTen().getText().trim();
        String tenDn = view.getTxtTenDangNhap().getText().trim();
        String boPhan = view.getTxtBoPhan().getText().trim();
        VaiTro vaiTro = view.getCboVaiTro().getValue();
        String matKhau = view.getPfMatKhau().getText();
        String xacNhan = view.getPfXacNhanMatKhau().getText();
        boolean allowLogin = view.getChkChoPhepDangNhap().isSelected();

        if (maNv.isEmpty()) {
            Notification.showWarning(ownerWindow(), "Thiếu thông tin", "Vui lòng nhập Mã nhân viên.", null);
            view.getTxtMaNhanVien().requestFocus();
            return;
        }
        if (hoTen.isEmpty()) {
            Notification.showWarning(ownerWindow(), "Thiếu thông tin", "Vui lòng nhập Họ và tên.", null);
            view.getTxtHoTen().requestFocus();
            return;
        }
        if (tenDn.isEmpty()) {
            Notification.showWarning(ownerWindow(), "Thiếu thông tin", "Vui lòng nhập Tên đăng nhập.", null);
            view.getTxtTenDangNhap().requestFocus();
            return;
        }
        if (tenDn.contains(" ")) {
            Notification.showWarning(ownerWindow(), "Tên đăng nhập không hợp lệ", "Tên đăng nhập không được chứa khoảng trắng.", null);
            view.getTxtTenDangNhap().requestFocus();
            return;
        }
        if (vaiTro == null || vaiTro.getIdVaiTro() == null) {
            Notification.showWarning(ownerWindow(), "Thiếu thông tin", "Vui lòng chọn Vai trò cho người dùng.", null);
            return;
        }

        boolean isCreate = (selectedUser == null);
        if (isCreate) {
            if (matKhau.isEmpty() || matKhau.length() < 4) {
                Notification.showWarning(ownerWindow(), "Mật khẩu không hợp lệ",
                        "Vui lòng nhập mật khẩu (tối thiểu 4 ký tự) cho tài khoản mới.", null);
                view.getPfMatKhau().requestFocus();
                return;
            }
            if (!matKhau.equals(xacNhan)) {
                Notification.showWarning(ownerWindow(), "Mật khẩu không khớp",
                        "Mật khẩu xác nhận không trùng khớp.", null);
                view.getPfXacNhanMatKhau().requestFocus();
                return;
            }
        } else {
            if (!matKhau.isEmpty()) {
                if (matKhau.length() < 4) {
                    Notification.showWarning(ownerWindow(), "Mật khẩu không hợp lệ",
                            "Mật khẩu mới phải có tối thiểu 4 ký tự.", null);
                    view.getPfMatKhau().requestFocus();
                    return;
                }
                if (!matKhau.equals(xacNhan)) {
                    Notification.showWarning(ownerWindow(), "Mật khẩu không khớp",
                            "Mật khẩu xác nhận không trùng khớp.", null);
                    view.getPfXacNhanMatKhau().requestFocus();
                    return;
                }
            }

            if (isSelf(selectedUser)) {
                if (!allowLogin) {
                    Notification.showWarning(ownerWindow(), "Không thể thực hiện",
                            "Bạn không thể tắt quyền đăng nhập của chính tài khoản đang sử dụng.", null);
                    return;
                }
                if (!vaiTro.isAdminRole()) {
                    Notification.showWarning(ownerWindow(), "Không thể thực hiện",
                            "Bạn không thể tự hạ quyền Admin của chính mình.", null);
                    return;
                }
            }
        }

        String actor = currentActor();
        Integer editingId = isCreate ? null : selectedUser.getIdNguoiDung();
        boolean wasAdminAndActive = !isCreate && selectedUser.isAdmin() && selectedUser.isHoatDong();
        boolean losingActiveAdmin = wasAdminAndActive && (!allowLogin || !vaiTro.isAdminRole());

        view.getBtnLuu().setDisable(true);
        view.setStatus(isCreate ? "Đang thêm người dùng mới..." : "Đang cập nhật thông tin người dùng...");

        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() {
                if (dao.existsByMaNhanVien(maNv, editingId)) {
                    throw new IllegalArgumentException("Mã nhân viên '" + maNv + "' đã tồn tại trong hệ thống.");
                }
                if (isCreate && dao.existsByTenDangNhap(tenDn, null)) {
                    throw new IllegalArgumentException("Tên đăng nhập '" + tenDn + "' đã tồn tại trong hệ thống.");
                }
                if (losingActiveAdmin && dao.countActiveAdmins(editingId) == 0) {
                    throw new IllegalArgumentException("Hệ thống phải còn ít nhất 1 tài khoản Quản trị (ADMIN) đang hoạt động.");
                }

                String trangThai = allowLogin ? "hoat_dong" : "tam_khoa";
                if (isCreate) {
                    NguoiDung u = new NguoiDung();
                    u.setMaNhanVien(maNv);
                    u.setHoTen(hoTen);
                    u.setTenDangNhap(tenDn);
                    u.setBoPhan(boPhan.isEmpty() ? "Bao bì Tân Long" : boPhan);
                    u.setIdVaiTro(vaiTro.getIdVaiTro());
                    u.setTrangThai(trangThai);
                    u.setNguoiCapNhat(actor);
                    long newId = dao.insert(u, matKhau);
                    dao.logAuditAction(actor, "INSERT", maNv,
                            "Thêm người dùng mới: " + tenDn + " (" + hoTen + ", vai trò " + vaiTro.getMaVaiTro() + ")",
                            "SUCCESS");
                    return (int) newId;
                } else {
                    NguoiDung u = new NguoiDung();
                    u.setIdNguoiDung(editingId);
                    u.setMaNhanVien(maNv);
                    u.setHoTen(hoTen);
                    u.setTenDangNhap(selectedUser.getTenDangNhap());
                    u.setBoPhan(boPhan.isEmpty() ? "Bao bì Tân Long" : boPhan);
                    u.setIdVaiTro(vaiTro.getIdVaiTro());
                    u.setTrangThai(trangThai);
                    u.setNguoiCapNhat(actor);
                    dao.updateProfile(u);
                    if (!matKhau.isEmpty()) {
                        dao.updatePassword(editingId, matKhau, actor);
                    }
                    dao.logAuditAction(actor, "UPDATE", maNv,
                            "Cập nhật tài khoản " + selectedUser.getTenDangNhap()
                                    + (matKhau.isEmpty() ? "" : " (kèm đổi mật khẩu)"),
                            "SUCCESS");
                    return editingId;
                }
            }
        };

        task.setOnSucceeded(e -> {
            view.getBtnLuu().setDisable(false);
            Integer savedId = task.getValue();
            Notification.showSuccess(ownerWindow(),
                    isCreate ? "Thêm người dùng thành công" : "Cập nhật thành công",
                    isCreate
                            ? "Đã tạo tài khoản '" + tenDn + "' (" + hoTen + ")."
                            : "Đã lưu thay đổi cho tài khoản '" + tenDn + "'.",
                    null);
            loadRolesAndUsers(savedId);
        });

        task.setOnFailed(e -> {
            view.getBtnLuu().setDisable(false);
            Throwable ex = task.getException();
            String msg = ex != null ? ex.getMessage() : "Không rõ nguyên nhân";
            view.setStatus("Lưu thất bại: " + msg);
            Notification.showError(ownerWindow(), "Không thể lưu người dùng", msg, null);
        });

        executor.submit(task);
    }

    // ==================== TOGGLE LOGIN ====================

    private void handleToggleLogin() {
        NguoiDung target = selectedUser;
        if (target == null || target.isDaXoa()) {
            return;
        }
        boolean enableLogin = !target.isHoatDong();

        if (!enableLogin && isSelf(target)) {
            Notification.showWarning(ownerWindow(), "Không thể thực hiện",
                    "Bạn không thể tắt khả năng đăng nhập của chính tài khoản đang đăng nhập.", null);
            return;
        }

        String actionTitle = enableLogin ? "Xác nhận bật lại đăng nhập" : "Xác nhận tắt khả năng đăng nhập";
        String actionMsg = enableLogin
                ? "Cho phép tài khoản '" + target.getTenDangNhap() + "' (" + target.getHoTen() + ") đăng nhập lại hệ thống?"
                : "Tắt khả năng đăng nhập của tài khoản '" + target.getTenDangNhap() + "' (" + target.getHoTen() + ")?\n"
                + "Người dùng này sẽ không thể đăng nhập cho đến khi Admin bật lại.";

        boolean confirmed = Notification.confirm(
                ownerWindow(),
                actionTitle,
                actionMsg,
                enableLogin ? Notification.DialogKind.INFO : Notification.DialogKind.WARNING
        ).orElse(false);
        if (!confirmed) {
            return;
        }

        String actor = currentActor();
        view.getBtnToggleDangNhap().setDisable(true);
        view.setStatus(enableLogin ? "Đang bật lại đăng nhập..." : "Đang tắt khả năng đăng nhập...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                if (!enableLogin && target.isAdmin() && dao.countActiveAdmins(target.getIdNguoiDung()) == 0) {
                    throw new IllegalArgumentException("Không thể tắt đăng nhập của tài khoản ADMIN hoạt động cuối cùng.");
                }
                dao.setLoginEnabled(target.getIdNguoiDung(), enableLogin, actor);
                dao.logAuditAction(actor, "UPDATE", target.getMaNhanVien(),
                        (enableLogin ? "Bật lại đăng nhập: " : "Tắt khả năng đăng nhập: ") + target.getTenDangNhap(),
                        "SUCCESS");
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            Notification.showSuccess(ownerWindow(),
                    enableLogin ? "Đã bật đăng nhập" : "Đã tắt đăng nhập",
                    enableLogin
                            ? "Tài khoản '" + target.getTenDangNhap() + "' đã được phép đăng nhập trở lại."
                            : "Tài khoản '" + target.getTenDangNhap() + "' đã bị tắt khả năng đăng nhập.",
                    null);
            loadRolesAndUsers(target.getIdNguoiDung());
        });

        task.setOnFailed(e -> {
            view.getBtnToggleDangNhap().setDisable(false);
            Throwable ex = task.getException();
            String msg = ex != null ? ex.getMessage() : "Không rõ nguyên nhân";
            view.setStatus("Thao tác thất bại: " + msg);
            Notification.showError(ownerWindow(), "Lỗi cập nhật trạng thái", msg, null);
        });

        executor.submit(task);
    }

    // ==================== SOFT DELETE / RESTORE ====================

    private void handleSoftDeleteOrRestore() {
        NguoiDung target = selectedUser;
        if (target == null) {
            return;
        }

        if (target.isDaXoa()) {
            handleRestore(target);
        } else {
            handleSoftDelete(target);
        }
    }

    private void handleSoftDelete(NguoiDung target) {
        if (isSelf(target)) {
            Notification.showWarning(ownerWindow(), "Không thể xóa",
                    "Bạn không thể xóa chính tài khoản đang đăng nhập.", null);
            return;
        }

        boolean confirmed = Notification.confirm(
                ownerWindow(),
                "Xác nhận xóa mềm người dùng",
                "Xóa mềm tài khoản '" + target.getTenDangNhap() + "' (" + target.getHoTen() + ")?\n"
                        + "Tài khoản sẽ bị ẩn khỏi danh sách hoạt động, tắt hoàn toàn quyền đăng nhập nhưng vẫn giữ lịch sử dữ liệu trong CSDL.",
                Notification.DialogKind.WARNING
        ).orElse(false);
        if (!confirmed) {
            return;
        }

        String actor = currentActor();
        view.getBtnXoaMem().setDisable(true);
        view.setStatus("Đang xóa mềm người dùng...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                if (target.isAdmin() && dao.countActiveAdmins(target.getIdNguoiDung()) == 0) {
                    throw new IllegalArgumentException("Không thể xóa mềm tài khoản ADMIN hoạt động cuối cùng.");
                }
                dao.softDelete(target.getIdNguoiDung(), actor);
                dao.logAuditAction(actor, "DELETE", target.getMaNhanVien(),
                        "Xóa mềm tài khoản: " + target.getTenDangNhap(),
                        "SUCCESS");
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            selectedUser = null;
            view.setFormCreateMode();
            Notification.showSuccess(ownerWindow(), "Đã xóa mềm người dùng",
                    "Tài khoản '" + target.getTenDangNhap() + "' đã được xóa mềm và khóa đăng nhập.", null);
            loadRolesAndUsers(null);
        });

        task.setOnFailed(e -> {
            view.getBtnXoaMem().setDisable(false);
            Throwable ex = task.getException();
            String msg = ex != null ? ex.getMessage() : "Không rõ nguyên nhân";
            view.setStatus("Xóa mềm thất bại: " + msg);
            Notification.showError(ownerWindow(), "Lỗi xóa mềm người dùng", msg, null);
        });

        executor.submit(task);
    }

    private void handleRestore(NguoiDung target) {
        boolean confirmed = Notification.confirm(
                ownerWindow(),
                "Xác nhận khôi phục tài khoản",
                "Khôi phục tài khoản '" + target.getTenDangNhap() + "' (" + target.getHoTen() + ") và cho phép đăng nhập trở lại?",
                Notification.DialogKind.INFO
        ).orElse(false);
        if (!confirmed) {
            return;
        }

        String actor = currentActor();
        view.getBtnXoaMem().setDisable(true);
        view.setStatus("Đang khôi phục tài khoản...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                dao.restore(target.getIdNguoiDung(), actor);
                dao.logAuditAction(actor, "UPDATE", target.getMaNhanVien(),
                        "Khôi phục tài khoản đã xóa mềm: " + target.getTenDangNhap(),
                        "SUCCESS");
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            Notification.showSuccess(ownerWindow(), "Khôi phục thành công",
                    "Tài khoản '" + target.getTenDangNhap() + "' đã được khôi phục và kích hoạt lại.", null);
            loadRolesAndUsers(target.getIdNguoiDung());
        });

        task.setOnFailed(e -> {
            view.getBtnXoaMem().setDisable(false);
            Throwable ex = task.getException();
            String msg = ex != null ? ex.getMessage() : "Không rõ nguyên nhân";
            view.setStatus("Khôi phục thất bại: " + msg);
            Notification.showError(ownerWindow(), "Lỗi khôi phục", msg, null);
        });

        executor.submit(task);
    }

    // ==================== HELPERS ====================

    private boolean isSelf(NguoiDung target) {
        if (target == null) return false;
        if (target.getIdNguoiDung() != null && UserSession.getUserId() > 0
                && target.getIdNguoiDung() == UserSession.getUserId()) {
            return true;
        }
        return target.getTenDangNhap() != null
                && !UserSession.getTenDangNhap().isBlank()
                && target.getTenDangNhap().equalsIgnoreCase(UserSession.getTenDangNhap());
    }

    private String currentActor() {
        String label = UserSession.displayLabel();
        if (label != null && !label.isBlank()) {
            return label;
        }
        return System.getProperty("stapimex.user", "admin");
    }

    private Window ownerWindow() {
        return view.getScene() != null ? view.getScene().getWindow() : null;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private record LoadPayload(List<VaiTro> roles, List<NguoiDung> users, boolean softDeleteReady) {
    }
}
