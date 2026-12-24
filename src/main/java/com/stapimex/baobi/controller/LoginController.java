package com.stapimex.baobi.controller;

import com.stapimex.baobi.App;
import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.config.DbConfigStore;
import com.stapimex.baobi.dao.NguoiDungDao;
import com.stapimex.baobi.model.NguoiDung;
import com.stapimex.baobi.model.UserSession;
import com.stapimex.baobi.update.UpdateDialog;
import com.stapimex.baobi.view.LoginView;
import com.stapimex.baobi.view.ui.Notification;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import java.util.prefs.Preferences;

public class LoginController {

    private static final String PREF_KEY_USER = "stapimex.baobi.last_user";

    private final LoginView view;
    private final NguoiDungDao nguoiDungDao;
    private final Runnable onLoginSuccess;
    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);

    public LoginController(LoginView view, Runnable onLoginSuccess) {
        this(view, new NguoiDungDao(), onLoginSuccess);
    }

    public LoginController(LoginView view, NguoiDungDao nguoiDungDao, Runnable onLoginSuccess) {
        this.view = view;
        this.nguoiDungDao = nguoiDungDao;
        this.onLoginSuccess = onLoginSuccess;

        DbConfigStore.applyToSystemProperties();
        view.setUsername(prefs.get(PREF_KEY_USER, "bao_bi"));
        view.setOnLoginSubmit(this::handleLogin);
        view.setOnServerConfig(this::openServerConfigDialog);
        view.setOnCheckUpdate(this::openUpdateDialog);
        view.setOnExit(Platform::exit);
    }

    private void openUpdateDialog() {
        javafx.stage.Window owner = view.getScene() != null ? view.getScene().getWindow() : null;
        UpdateDialog.openConfigDialog(owner, App::shutdownResources);
    }

    private void handleLogin(LoginView.LoginCredentials creds) {
        String username = creds.username() == null ? "" : creds.username().trim();
        String password = creds.password() == null ? "" : creds.password();

        if (username.isEmpty()) {
            view.setError("Vui lòng nhập tên tài khoản hoặc mã nhân viên.");
            return;
        }
        if (password.isEmpty()) {
            view.setError("Vui lòng nhập mật khẩu.");
            return;
        }

        view.setError(null);
        view.setBusy(true);

        Task<AuthResult> task = new Task<>() {
            @Override
            protected AuthResult call() throws Exception {
                try (Connection conn = DatabaseConnection.getConnection()) {
                    if (conn == null || conn.isClosed()) {
                        return AuthResult.fail("Không thể kết nối máy chủ CSDL.");
                    }
                }

                if (!nguoiDungDao.existsNguoiDungTable()) {
                    return AuthResult.okFallback(username);
                }

                Optional<NguoiDung> found = nguoiDungDao.findByLoginOrMaNv(username);
                if (found.isEmpty()) {
                    nguoiDungDao.logAuditLogin(username, "", "FAILED", "Không tìm thấy tài khoản");
                    return AuthResult.fail("Tài khoản hoặc mã nhân viên không tồn tại.");
                }

                NguoiDung user = found.get();
                if (user.isDaXoa()) {
                    nguoiDungDao.logAuditLogin(user.getTenDangNhap(), user.getMaNhanVien(),
                            "BLOCKED", "Tài khoản đã bị xóa mềm");
                    return AuthResult.fail("Tài khoản này đã bị xóa khỏi hệ thống.");
                }
                if (!user.isHoatDong()) {
                    nguoiDungDao.logAuditLogin(user.getTenDangNhap(), user.getMaNhanVien(),
                            "BLOCKED", "Tài khoản đang bị tắt khả năng đăng nhập");
                    return AuthResult.fail("Tài khoản đã bị tắt khả năng đăng nhập (tạm khóa).");
                }

                String inputHash = NguoiDungDao.sha256(password);
                if (user.getMatKhauHash() == null || !inputHash.equalsIgnoreCase(user.getMatKhauHash())) {
                    nguoiDungDao.logAuditLogin(user.getTenDangNhap(), user.getMaNhanVien(),
                            "FAILED", "Sai mật khẩu");
                    return AuthResult.fail("Mật khẩu không chính xác.");
                }

                Map<String, UserSession.Permission> perms =
                        nguoiDungDao.findPermissionsByVaiTro(user.getIdVaiTro());

                int userId = user.getIdNguoiDung() == null ? 0 : user.getIdNguoiDung();
                UserSession.set(
                        userId,
                        user.getMaNhanVien(),
                        user.getHoTen(),
                        user.getTenDangNhap(),
                        user.getMaVaiTro(),
                        user.getTenVaiTro(),
                        perms
                );

                if (user.getIdNguoiDung() != null) {
                    nguoiDungDao.updateLastLogin(user.getIdNguoiDung());
                }
                nguoiDungDao.logAuditLogin(user.getTenDangNhap(), user.getMaNhanVien(),
                        "SUCCESS", "Đăng nhập thành công (" + user.getDisplayLabel() + ")");

                return AuthResult.ok(user);
            }
        };

        task.setOnSucceeded(e -> {
            view.setBusy(false);
            AuthResult res = task.getValue();
            if (res == null || !res.success()) {
                view.setError(res != null ? res.message() : "Đăng nhập thất bại.");
                return;
            }

            String rememberKey = (res.user() != null && res.user().getTenDangNhap() != null)
                    ? res.user().getTenDangNhap()
                    : username;
            prefs.put(PREF_KEY_USER, rememberKey);
            System.setProperty("stapimex.user", UserSession.displayLabel());

            if (onLoginSuccess != null) {
                onLoginSuccess.run();
            }
        });

        task.setOnFailed(e -> {
            view.setBusy(false);
            Throwable ex = task.getException();
            String msg = (ex != null && ex.getMessage() != null)
                    ? ex.getMessage()
                    : "Lỗi kết nối máy chủ CSDL.";
            view.setError("Đăng nhập thất bại: " + msg);
        });

        Thread worker = new Thread(task, "baobi-login-auth");
        worker.setDaemon(true);
        worker.start();
    }

    private void openServerConfigDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Cấu hình máy chủ CSDL");
        dialog.setHeaderText("Kết nối MariaDB (HikariCP) — Lưu tại " + DbConfigStore.getConfigPath());

        TextField txtHost = new TextField(DatabaseConnection.getHost());
        TextField txtPort = new TextField(DatabaseConnection.getPort());
        TextField txtDb = new TextField(DatabaseConnection.getDatabaseName());
        TextField txtUser = new TextField(DatabaseConnection.getUsername());
        PasswordField pfPass = new PasswordField();
        pfPass.setText(DatabaseConnection.getPassword());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, new Label("Host:"), txtHost);
        grid.addRow(1, new Label("Port:"), txtPort);
        grid.addRow(2, new Label("Database:"), txtDb);
        grid.addRow(3, new Label("DB User:"), txtUser);
        grid.addRow(4, new Label("DB Password:"), pfPass);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            event.consume();
            String host = txtHost.getText().trim();
            String port = txtPort.getText().trim();
            String db = txtDb.getText().trim();
            String dbUser = txtUser.getText().trim();
            String dbPass = pfPass.getText();

            okBtn.setDisable(true);
            Task<Boolean> testTask = new Task<>() {
                @Override
                protected Boolean call() throws Exception {
                    return DatabaseConnection.testConnection(host, port, db, dbUser, dbPass);
                }
            };
            testTask.setOnSucceeded(ev -> {
                okBtn.setDisable(false);
                if (!Boolean.TRUE.equals(testTask.getValue())) {
                    Platform.runLater(() -> Notification.showError(null, "Kết nối thất bại", "Không thể kết nối tới CSDL " + db + " tại " + host + ":" + port, null));
                    return;
                }
                try {
                    DbConfigStore.save(host, port, db, dbUser, dbPass);
                    DatabaseConnection.applyServerConfig(host, port, db, dbUser, dbPass);
                    NguoiDungDao.resetSchemaCache();
                    view.setError(null);

                    dialog.setResult(ButtonType.OK);
                    dialog.hide();

                    String msg = "Đã lưu cấu hình tại:\n" + DbConfigStore.getConfigPath();
                    Platform.runLater(() -> Notification.showInfo(null, "Cấu hình thành công", msg, null));
                } catch (IOException ex) {
                    Platform.runLater(() -> Notification.showError(null, "Lỗi cấu hình", "Không thể ghi file cấu hình: " + ex.getMessage(), null));
                } catch (RuntimeException ex) {
                    Platform.runLater(() -> Notification.showError(null, "Lỗi cấu hình", "Lỗi cấu hình máy chủ: " + ex.getMessage(), null));
                }


            });
            testTask.setOnFailed(ev -> {
                okBtn.setDisable(false);
                Throwable ex = testTask.getException();
                Platform.runLater(() -> Notification.showError(null, "Lỗi cấu hình", "Lỗi cấu hình máy chủ: " + (ex != null ? ex.getMessage() : "Không xác định"), null));
            });
            Thread t = new Thread(testTask, "baobi-db-test");
            t.setDaemon(true);
            t.start();
        });

        dialog.showAndWait();
    }

    private record AuthResult(boolean success, String message, NguoiDung user) {
        static AuthResult ok(NguoiDung user) {
            return new AuthResult(true, null, user);
        }

        static AuthResult okFallback(String username) {
            UserSession.set(0, "", username, username, "BAO_BI", "Nhân viên Bao bì", Map.of());
            return new AuthResult(true, null, null);
        }

        static AuthResult fail(String msg) {
            return new AuthResult(false, msg, null);
        }
    }
}
