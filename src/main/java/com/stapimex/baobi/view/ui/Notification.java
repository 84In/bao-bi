package com.stapimex.baobi.view.ui;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
public final class Notification {

    public enum DialogKind {
        INFO("#0284C7", "i", "Thông báo"),
        SUCCESS("#16A34A", "✓", "Thành công"),
        WARNING("#D97706", "!", "Cảnh báo"),
        ERROR("#DC2626", "×", "Lỗi");

        private final String accentHex;
        private final String badgeText;
        private final String defaultTitle;

        DialogKind(String accentHex, String badgeText, String defaultTitle) {
            this.accentHex = accentHex;
            this.badgeText = badgeText;
            this.defaultTitle = defaultTitle;
        }
    }

    private Notification() {
    }

    public static void showInfo(Window owner, String title, String message, String detailPath) {
        show(owner, title, message, detailPath, DialogKind.INFO, false);
    }

    public static void showSuccess(Window owner, String title, String message, String detailPath) {
        show(owner, title, message, detailPath, DialogKind.SUCCESS, false);
    }

    public static void showWarning(Window owner, String title, String message, String detailPath) {
        show(owner, title, message, detailPath, DialogKind.WARNING, false);
    }

    public static void showError(Window owner, String title, String message, String detailPath) {
        show(owner, title, message, detailPath, DialogKind.ERROR, false);
    }
    // Thêm vào trong class Notification
    public static Optional<Boolean> confirm(String message, DialogKind kind) {
        return confirm(null, "Xác nhận", message, kind);
    }

    public static Optional<Boolean> confirm(Window owner, String title, String message, DialogKind kind) {
        return Optional.of(show(owner, title, message, null, kind, true));
    }


    private static boolean show(
            Window owner,
            String title,
            String message,
            String detailPath,
            DialogKind kind,
            boolean showCancel
    ) {
        final boolean[] confirmed = {false};

        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initStyle(StageStyle.UTILITY);
        stage.setResizable(false);

        String resolvedTitle = (title == null || title.isBlank()) ? kind.defaultTitle : title;
        stage.setTitle(resolvedTitle);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #FFFFFF;");

        Region topBar = new Region();
        topBar.setPrefHeight(4);
        topBar.setStyle("-fx-background-color: " + kind.accentHex + ";");
        root.setTop(topBar);

        Label badge = new Label(kind.badgeText);
        badge.setAlignment(Pos.CENTER);
        badge.setMinSize(42, 42);
        badge.setPrefSize(42, 42);
        badge.setStyle(
                "-fx-background-color: " + kind.accentHex + ";"
                        + "-fx-text-fill: #FFFFFF;"
                        + "-fx-font-size: 18px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 21;"
        );

        Label lblTitle = new Label(resolvedTitle);
        lblTitle.setStyle("-fx-text-fill: #182230; -fx-font-size: 16px; -fx-font-weight: bold;");

        Label lblMessage = new Label(message != null ? message : "");
        lblMessage.setWrapText(true);
        lblMessage.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");

        VBox textColumn = new VBox(4, lblTitle, lblMessage);
        HBox.setHgrow(textColumn, Priority.ALWAYS);

        HBox header = new HBox(14, badge, textColumn);
        header.setAlignment(Pos.TOP_LEFT);

        VBox body = new VBox(14, header);
        body.setPadding(new Insets(20, 22, 12, 22));

        boolean hasPath = detailPath != null && !detailPath.isBlank();
        if (hasPath) {
            Label lblPath = new Label(compactPath(detailPath, 54));
            lblPath.setStyle("-fx-text-fill: #0F172A; -fx-font-family: 'Consolas', monospace; -fx-font-size: 12px;");
            lblPath.setTooltip(new Tooltip(detailPath));

            StackPane pathBox = new StackPane(lblPath);
            pathBox.setAlignment(Pos.CENTER_LEFT);
            pathBox.setPadding(new Insets(10, 12, 10, 12));
            pathBox.setStyle(
                    "-fx-background-color: #F1F5F9;"
                            + "-fx-border-color: #E2E8F0;"
                            + "-fx-border-radius: 6;"
                            + "-fx-background-radius: 6;"
            );
            VBox.setMargin(pathBox, new Insets(0, 0, 0, 56));
            body.getChildren().add(pathBox);
        }

        root.setCenter(body);

        HBox footer = new HBox(8);
        footer.setPadding(new Insets(8, 22, 18, 22));
        footer.setAlignment(Pos.CENTER_RIGHT);

        if (hasPath) {
            Button btnCopy = new Button("Copy đường dẫn");
            btnCopy.setStyle(
                    "-fx-background-color: #F1F5F9;"
                            + "-fx-text-fill: #1E293B;"
                            + "-fx-border-color: #CBD5E1;"
                            + "-fx-border-radius: 6;"
                            + "-fx-background-radius: 6;"
                            + "-fx-padding: 7 12;"
                            + "-fx-cursor: hand;"
            );
            btnCopy.setOnAction(e -> {
                ClipboardContent content = new ClipboardContent();
                content.putString(detailPath);
                Clipboard.getSystemClipboard().setContent(content);
                btnCopy.setText("Đã copy");
            });

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            footer.getChildren().addAll(btnCopy, spacer);
        }

        Button btnOk = new Button("OK");
        btnOk.setDefaultButton(true);
        btnOk.setPrefWidth(92);
        btnOk.setStyle(
                "-fx-background-color: #0284C7;"
                        + "-fx-text-fill: #FFFFFF;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 6;"
                        + "-fx-padding: 7 14;"
                        + "-fx-cursor: hand;"
        );
        btnOk.setOnAction(e -> {
            confirmed[0] = true;
            stage.close();
        });
        footer.getChildren().add(btnOk);

        if (showCancel) {
            Button btnCancel = new Button("Hủy");
            btnCancel.setCancelButton(true);
            btnCancel.setPrefWidth(92);
            btnCancel.setStyle(
                    "-fx-background-color: #FFFFFF;"
                            + "-fx-text-fill: #334155;"
                            + "-fx-border-color: #CBD5E1;"
                            + "-fx-border-radius: 6;"
                            + "-fx-background-radius: 6;"
                            + "-fx-padding: 7 14;"
                            + "-fx-cursor: hand;"
            );
            btnCancel.setOnAction(e -> {
                confirmed[0] = false;
                stage.close();
            });
            footer.getChildren().add(btnCancel);
        }

        root.setBottom(footer);

        Scene scene = new Scene(root, 470, hasPath ? 235 : 180);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                confirmed[0] = false;
                stage.close();
            }
        });

        stage.setScene(scene);
        stage.showAndWait();
        return confirmed[0];
    }

    private static String compactPath(String rawPath, int maxLength) {
        if (rawPath.length() <= maxLength) {
            return rawPath;
        }
        Path p = Paths.get(rawPath);
        String fileName = p.getFileName() != null ? p.getFileName().toString() : rawPath;
        if (fileName.length() >= maxLength - 4) {
            return "..." + fileName.substring(fileName.length() - (maxLength - 3));
        }
        int keep = maxLength - fileName.length() - 4;
        int head = Math.max(6, keep / 2);
        return rawPath.substring(0, head) + "...\\" + fileName;
    }
}
