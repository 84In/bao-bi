package com.stapimex.baobi;

import atlantafx.base.theme.PrimerLight;
import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.controller.LoginController;
import com.stapimex.baobi.controller.MainShellController;
import com.stapimex.baobi.dao.DonHangDao;
import com.stapimex.baobi.dao.NguoiDungDao;
import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.update.UpdateConfigStore;
import com.stapimex.baobi.update.UpdateDialog;
import com.stapimex.baobi.view.LoginView;
import com.stapimex.baobi.view.MainShellView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private static volatile MainShellController activeShellController;
    private static volatile boolean startupUpdateChecked = false;

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        showLoginScene(stage);

        if (!startupUpdateChecked && UpdateConfigStore.isAutoCheckEnabled()) {
            startupUpdateChecked = true;
            Platform.runLater(() -> UpdateDialog.checkAndPrompt(stage, true, App::shutdownResources));
        }
    }

    public static void showLoginScene(Stage stage) {
        LoginView loginView = new LoginView();
        Scene loginScene = new Scene(loginView, 920, 560);

        stage.setTitle("STAPIMEX - Đăng Nhập Hệ Thống");
        stage.setResizable(false);
        stage.setScene(loginScene);
        stage.centerOnScreen();
        stage.show();

        new LoginController(loginView, () -> openMainShell(stage));
    }

    public static void openMainShell(Stage stage) {
        MainShellView shellView = new MainShellView();
        DonHangDao donHangDao = new DonHangDao();
        TheoDoiBaoBiFullDao theoDoiBaoBiFullDao = new TheoDoiBaoBiFullDao();
        NguoiDungDao nguoiDungDao = new NguoiDungDao();
        activeShellController = new MainShellController(shellView, donHangDao, theoDoiBaoBiFullDao, nguoiDungDao);

        Scene mainScene = new Scene(shellView, 1400, 800);
        stage.setResizable(true);
        stage.setMinWidth(1140);
        stage.setMinHeight(680);
        stage.setTitle("HỆ THỐNG QUẢN LÝ BAO BÌ - TÂN LONG");
        stage.setScene(mainScene);
        stage.centerOnScreen();
    }

    public static void shutdownResources() {
        MainShellController ctrl = activeShellController;
        activeShellController = null;
        if (ctrl != null) {
            ctrl.shutdown();
        }
        DatabaseConnection.close();
    }

    @Override
    public void stop() {
        shutdownResources();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
