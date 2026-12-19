package com.stapimex.baobi;

import atlantafx.base.theme.PrimerLight;
import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.controller.DonHangController;
import com.stapimex.baobi.controller.LoginController;
import com.stapimex.baobi.controller.MainShellController;
import com.stapimex.baobi.dao.DonHangDao;
import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.view.DonHangView;
import com.stapimex.baobi.view.LoginView;
import com.stapimex.baobi.view.MainShellView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {


    private MainShellController shellController;

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        LoginView loginView = new LoginView();
        Scene loginScene = new Scene(loginView, 920, 560);

        stage.setTitle("STAPIMEX - Đăng Nhập Hệ Thống");
        stage.setResizable(false);
        stage.setScene(loginScene);
        stage.show();

        new LoginController(loginView, () -> openMainShell(stage));
    }

    private void openMainShell(Stage stage) {
        MainShellView shellView = new MainShellView();
        DonHangDao donHangDao = new DonHangDao();
        TheoDoiBaoBiFullDao theoDoiBaoBiFullDao = new TheoDoiBaoBiFullDao();
        shellController = new MainShellController(shellView, donHangDao, theoDoiBaoBiFullDao);

        Scene mainScene = new Scene(shellView, 1400, 800);
        stage.setResizable(true);
        stage.setMinWidth(1140);
        stage.setMinHeight(680);
        stage.setTitle("HỆ THỐNG QUẢN LÝ BAO BÌ - TÂN LONG");
        stage.setScene(mainScene);
        stage.centerOnScreen();
    }

    @Override
    public void stop() {
        if (shellController != null) {
            shellController.shutdown();
        }
        DatabaseConnection.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
