package com.stapimex.baobi.helper;

import com.stapimex.baobi.view.LoginView;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class AppNavigator {
    private AppNavigator() {
    }

    public static void openLogin(Stage currentStage) {
        LoginView loginView = new LoginView(); // không truyền tham số

        Stage loginStage = new Stage();
        loginStage.setTitle("Đăng nhập hệ thống - Bao bì Tân Long");
        loginStage.setScene(new Scene(loginView)); // nếu LoginView kế thừa Parent/Pane
        loginStage.show();

        if (currentStage != null) {
            currentStage.close();
        }
    }
}
