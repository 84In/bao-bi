package com.stapimex.baobi.helper;

import com.stapimex.baobi.App;
import javafx.stage.Stage;

public class AppNavigator {
    private AppNavigator() {
    }

    public static void openLogin(Stage currentStage) {
        Stage loginStage = new Stage();
        App.showLoginScene(loginStage);

        if (currentStage != null) {
            currentStage.close();
        }
    }
}
