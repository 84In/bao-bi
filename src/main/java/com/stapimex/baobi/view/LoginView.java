package com.stapimex.baobi.view;

import com.stapimex.baobi.update.AppVersion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;

import java.util.function.Consumer;

public class LoginView extends BorderPane {

    private final TextField txtUsername = new TextField();
    private final PasswordField pfPassword = new PasswordField();
    private final TextField txtPasswordVisible = new TextField();
    private final Button btnTogglePassword = new Button("👁");

    private final Button btnLogin = new Button("ĐĂNG NHẬP");
    private final Button btnExit = new Button("THOÁT");
    private final Hyperlink lnkCheckUpdate = new Hyperlink("🔄 Cập nhật");
    private final Hyperlink lnkServerConfig = new Hyperlink("⚙ Cấu hình máy chủ");

    private final Label lblError = new Label();
    private final Label lblVersion = new Label("Phiên bản: " + AppVersion.getCurrentVersion());
    private final ImageView imgLogo = new ImageView();

    private boolean passwordShown = false;
    private Consumer<LoginCredentials> onLoginSubmit;
    private Runnable onServerConfig;
    private Runnable onCheckUpdate;
    private Runnable onExit;

    public record LoginCredentials(String username, String password) {
    }

    public LoginView() {
        setPrefSize(920, 560);
        setStyle("-fx-background-color: #ffffff;");

        setLeft(buildLeftPanel());
        setCenter(buildRightPanel());
        bindPasswordToggle();
    }

    private StackPane buildLeftPanel() {
        StackPane left = new StackPane();
        left.setPrefWidth(340);
        left.setMinWidth(320);

        ImageView bgImage = new ImageView();
        bgImage.setFitWidth(340);
        bgImage.setFitHeight(560);
        bgImage.setPreserveRatio(false);

        try {
            var url = getClass().getResource("/images/login_shrimp_bg.jpg");
            if (url != null) {
                bgImage.setImage(new Image(url.toExternalForm(), false));
            }
        } catch (Exception ignored) {
            // Dùng nền gradient dự phòng nếu chưa có ảnh
        }

        Rectangle overlay = new Rectangle(340, 560);
        overlay.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(15, 23, 42, 0.25)),
                new Stop(0.52, Color.rgb(3, 105, 161, 0.78)),
                new Stop(1.0, Color.rgb(7, 89, 133, 0.98))
        ));

        Label lblBrand = new Label("STAPIMEX ENTERPRISE");
        lblBrand.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 18px; -fx-font-weight: bold;");

        Label lblDesc = new Label("Hệ thống quản lý sản xuất,\nkho vận & điều hành tập trung");
        lblDesc.setAlignment(Pos.CENTER);
        lblDesc.setStyle("-fx-text-fill: #e0f2fe; -fx-font-size: 13px; -fx-line-spacing: 3;");

        Separator sep = new Separator();
        sep.setMaxWidth(180);
        sep.setOpacity(0.25);

        Label lblCopyright = new Label("© Xí nghiệp Tân Long");
        lblCopyright.setStyle("-fx-text-fill: #bae6fd; -fx-font-size: 11px;");

        VBox caption = new VBox(8, lblBrand, lblDesc, sep, lblCopyright);
        caption.setAlignment(Pos.CENTER);
        caption.setPadding(new Insets(0, 24, 28, 24));
        StackPane.setAlignment(caption, Pos.BOTTOM_CENTER);

        left.getChildren().addAll(bgImage, overlay, caption);
        return left;
    }

    private VBox buildRightPanel() {
        VBox right = new VBox();
        right.setPadding(new Insets(36, 44, 24, 44));
        right.setStyle("-fx-background-color: #ffffff;");

        // Header logo + tiêu đề
        imgLogo.setFitWidth(54);
        imgLogo.setFitHeight(42);
        imgLogo.setPreserveRatio(true);
        try {
            var logoUrl = getClass().getResource("/images/stapimex_logo.png");
            if (logoUrl != null) {
                imgLogo.setImage(new Image(logoUrl.toExternalForm(), false));
            }
        } catch (Exception ignored) {
        }

        Label lblTitle = new Label("Đăng Nhập Hệ Thống");
        lblTitle.setStyle("-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Label lblSubtitle = new Label("Vui lòng nhập thông tin tài khoản để tiếp tục");
        lblSubtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        VBox titleBox = new VBox(2, lblTitle, lblSubtitle);
        HBox header = new HBox(14, imgLogo, titleBox);
        header.setAlignment(Pos.CENTER_LEFT);

        Separator topLine = new Separator();
        VBox.setMargin(topLine, new Insets(16, 0, 22, 0));

        // Tên tài khoản
        Label lblUser = new Label("Tên tài khoản");
        lblUser.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        txtUsername.setPromptText("Nhập mã nhân viên hoặc tên đăng nhập...");
        txtUsername.setPrefHeight(42);
        txtUsername.setStyle(inputStyle());

        // Mật khẩu (hỗ trợ ẩn/hiện)
        Label lblPass = new Label("Mật khẩu");
        lblPass.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        pfPassword.setPromptText("Nhập mật khẩu của bạn...");
        pfPassword.setPrefHeight(42);
        pfPassword.setStyle(inputStyle() + "-fx-padding: 0 42 0 12;");

        txtPasswordVisible.setPromptText("Nhập mật khẩu của bạn...");
        txtPasswordVisible.setPrefHeight(42);
        txtPasswordVisible.setStyle(inputStyle() + "-fx-padding: 0 42 0 12;");
        txtPasswordVisible.setVisible(false);
        txtPasswordVisible.setManaged(false);

        btnTogglePassword.setFocusTraversable(false);
        btnTogglePassword.setStyle("-fx-background-color: transparent; -fx-text-fill: #64748b; "
                + "-fx-cursor: hand; -fx-font-size: 14px; -fx-padding: 0 10 0 0;");
        StackPane.setAlignment(btnTogglePassword, Pos.CENTER_RIGHT);

        StackPane passwordBox = new StackPane(pfPassword, txtPasswordVisible, btnTogglePassword);

        // Thông báo lỗi
        lblError.setWrapText(true);
        lblError.setVisible(false);
        lblError.setManaged(false);
        lblError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px; -fx-font-weight: bold;");

        // Nút Đăng nhập & Thoát
        btnLogin.setPrefHeight(44);
        btnLogin.setMaxWidth(Double.MAX_VALUE);
        btnLogin.setStyle("-fx-background-color: #0284c7; -fx-text-fill: #ffffff; "
                + "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand;");
        HBox.setHgrow(btnLogin, Priority.ALWAYS);

        btnExit.setPrefHeight(44);
        btnExit.setPrefWidth(150);
        btnExit.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; "
                + "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand;");

        HBox actions = new HBox(12, btnLogin, btnExit);
        VBox.setMargin(actions, new Insets(10, 0, 0, 0));

        // Enter để đăng nhập nhanh
        txtUsername.setOnAction(e -> pfPassword.requestFocus());
        pfPassword.setOnAction(e -> triggerLogin());
        txtPasswordVisible.setOnAction(e -> triggerLogin());

        btnLogin.setOnAction(e -> triggerLogin());
        btnExit.setOnAction(e -> {
            if (onExit != null) {
                onExit.run();
            }
        });
        lnkCheckUpdate.setStyle("-fx-text-fill: #0f766e; -fx-font-size: 12px; -fx-font-weight: bold; -fx-underline: false;");
        lnkCheckUpdate.setOnAction(e -> {
            if (onCheckUpdate != null) {
                onCheckUpdate.run();
            }
        });

        lnkServerConfig.setStyle("-fx-text-fill: #0284c7; -fx-font-size: 12px; -fx-font-weight: bold; -fx-underline: false;");
        lnkServerConfig.setOnAction(e -> {
            if (onServerConfig != null) {
                onServerConfig.run();
            }
        });

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Separator bottomLine = new Separator();
        lblVersion.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);
        HBox footer = new HBox(8, lblVersion, footerSpacer, lnkCheckUpdate, lnkServerConfig);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(12, 0, 0, 0));

        VBox form = new VBox(8, lblUser, txtUsername, lblPass, passwordBox, lblError, actions);
        right.getChildren().addAll(header, topLine, form, spacer, bottomLine, footer);
        return right;
    }

    private void bindPasswordToggle() {
        txtPasswordVisible.textProperty().bindBidirectional(pfPassword.textProperty());
        btnTogglePassword.setOnAction(e -> {
            passwordShown = !passwordShown;
            txtPasswordVisible.setVisible(passwordShown);
            txtPasswordVisible.setManaged(passwordShown);
            pfPassword.setVisible(!passwordShown);
            pfPassword.setManaged(!passwordShown);
            if (passwordShown) {
                txtPasswordVisible.requestFocus();
                txtPasswordVisible.positionCaret(txtPasswordVisible.getText().length());
            } else {
                pfPassword.requestFocus();
                pfPassword.positionCaret(pfPassword.getText().length());
            }
        });
    }

    private void triggerLogin() {
        if (onLoginSubmit != null) {
            onLoginSubmit.accept(new LoginCredentials(txtUsername.getText().trim(), pfPassword.getText()));
        }
    }

    private String inputStyle() {
        return "-fx-background-color: #ffffff; -fx-border-color: #cbd5e1; "
                + "-fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 0 12 0 12; -fx-font-size: 13px;";
    }

    public void setError(String message) {
        if (message == null || message.isBlank()) {
            lblError.setText("");
            lblError.setVisible(false);
            lblError.setManaged(false);
        } else {
            lblError.setText(message);
            lblError.setVisible(true);
            lblError.setManaged(true);
        }
    }

    public void setBusy(boolean busy) {
        txtUsername.setDisable(busy);
        pfPassword.setDisable(busy);
        txtPasswordVisible.setDisable(busy);
        btnLogin.setDisable(busy);
        btnExit.setDisable(busy);
        btnLogin.setText(busy ? "ĐANG XÁC THỰC..." : "ĐĂNG NHẬP");
    }

    public void setUsername(String username) {
        txtUsername.setText(username == null ? "" : username);
    }

    public void setOnLoginSubmit(Consumer<LoginCredentials> onLoginSubmit) {
        this.onLoginSubmit = onLoginSubmit;
    }

    public void setOnServerConfig(Runnable onServerConfig) {
        this.onServerConfig = onServerConfig;
    }

    public void setOnCheckUpdate(Runnable onCheckUpdate) {
        this.onCheckUpdate = onCheckUpdate;
    }

    public void setOnExit(Runnable onExit) {
        this.onExit = onExit;
    }
}