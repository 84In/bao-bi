package com.stapimex.baobi.update;

import com.stapimex.baobi.view.ui.Notification;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public final class UpdateDialog {

    private UpdateDialog() {
    }

    /**
     * Kiểm tra bản cập nhật trên luồng nền.
     * - silentWhenUpToDate = true: dùng khi tự động kiểm tra lúc khởi động (im lặng nếu đã mới nhất hoặc mất mạng).
     * - silentWhenUpToDate = false: hiển thị hộp thoại "Đang kiểm tra bản cập nhật..." có thanh tiến trình chạy để người dùng đỡ chờ.
     */
    public static void checkAndPrompt(Window owner, boolean silentWhenUpToDate, Runnable beforeExitForUpdate) {
        int timeoutSec = silentWhenUpToDate ? 5 : 12;
        AtomicBoolean cancelledByUser = new AtomicBoolean(false);
        Stage checkingStage = silentWhenUpToDate ? null : buildCheckingProgressStage(owner, cancelledByUser);

        Task<UpdateService.CheckResult> task = new Task<>() {
            @Override
            protected UpdateService.CheckResult call() {
                return UpdateService.checkForUpdate(null, timeoutSec);
            }
        };

        task.setOnSucceeded(e -> {
            if (checkingStage != null) {
                checkingStage.close();
            }
            if (cancelledByUser.get()) {
                return;
            }
            UpdateService.CheckResult res = task.getValue();
            if (res == null) {
                return;
            }
            if (res.hasUpdate()) {
                showUpdateAvailableDialog(owner, res, beforeExitForUpdate);
                return;
            }
            if (!silentWhenUpToDate) {
                if (res.status() == UpdateService.CheckStatus.UP_TO_DATE) {
                    Notification.showInfo(owner, "Đã là phiên bản mới nhất", res.message(), UpdateConfigStore.getUpdateSource());
                } else {
                    boolean openCfg = Notification.confirm(
                            owner,
                            "Không thể kiểm tra cập nhật",
                            res.message() + "\n\nBạn có muốn mở cửa sổ cấu hình đường dẫn cập nhật không?",
                            Notification.DialogKind.WARNING
                    ).orElse(false);
                    if (openCfg) {
                        openConfigDialog(owner, beforeExitForUpdate);
                    }
                }
            }
        });

        task.setOnFailed(e -> {
            if (checkingStage != null) {
                checkingStage.close();
            }
            if (cancelledByUser.get()) {
                return;
            }
            if (!silentWhenUpToDate) {
                Throwable ex = task.getException();
                Notification.showError(owner, "Lỗi kiểm tra cập nhật",
                        ex != null ? ex.getMessage() : "Không rõ lỗi.", null);
            }
        });

        Thread t = new Thread(task, "baobi-auto-update-check");
        t.setDaemon(true);
        t.start();

        if (checkingStage != null) {
            checkingStage.show();
        }
    }

    private static Stage buildCheckingProgressStage(Window owner, AtomicBoolean cancelledByUser) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initStyle(StageStyle.UTILITY);
        stage.setResizable(false);
        stage.setTitle("Kiểm tra cập nhật");

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #FFFFFF;");

        Region topBar = new Region();
        topBar.setPrefHeight(4);
        topBar.setStyle("-fx-background-color: #0284C7;");
        root.setTop(topBar);

        Label lblTitle = new Label("Đang kiểm tra phiên bản mới...");
        lblTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Label lblSource = new Label("Nguồn: " + UpdateConfigStore.getUpdateSource());
        lblSource.setWrapText(true);
        lblSource.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11.5px; -fx-text-fill: #64748B;");

        ProgressBar bar = new ProgressBar(ProgressIndicator.INDETERMINATE_PROGRESS);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefHeight(12);
        bar.setStyle("-fx-accent: #0284C7;");

        Button btnCancel = new Button("Hủy");
        btnCancel.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #334155; "
                + "-fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6; "
                + "-fx-padding: 6 14; -fx-cursor: hand;");
        btnCancel.setOnAction(e -> {
            cancelledByUser.set(true);
            stage.close();
        });
        stage.setOnCloseRequest(e -> cancelledByUser.set(true));

        HBox footer = new HBox(btnCancel);
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox body = new VBox(10, lblTitle, lblSource, bar, footer);
        body.setPadding(new Insets(18, 22, 16, 22));
        root.setCenter(body);

        stage.setScene(new Scene(root, 430, 155));
        return stage;
    }

    public static void showUpdateAvailableDialog(
            Window owner,
            UpdateService.CheckResult checkResult,
            Runnable beforeExitForUpdate
    ) {
        UpdateManifest manifest = checkResult.manifest();
        boolean mandatory = manifest.mandatory();

        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initStyle(StageStyle.UTILITY);
        stage.setResizable(false);
        stage.setTitle(mandatory ? "Cập nhật bắt buộc - Stapimex Bao Bì" : "Có phiên bản mới - Stapimex Bao Bì");

        String accent = mandatory ? "#D97706" : "#0284C7";

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #FFFFFF;");

        Region topBar = new Region();
        topBar.setPrefHeight(5);
        topBar.setStyle("-fx-background-color: " + accent + ";");
        root.setTop(topBar);

        Label badge = new Label(mandatory ? "!" : "↑");
        badge.setAlignment(Pos.CENTER);
        badge.setMinSize(44, 44);
        badge.setPrefSize(44, 44);
        badge.setStyle("-fx-background-color: " + accent + "; -fx-text-fill: #FFFFFF; "
                + "-fx-font-size: 20px; -fx-font-weight: bold; -fx-background-radius: 22;");

        Label lblTitle = new Label(mandatory
                ? "Phiên bản bắt buộc cập nhật: v" + manifest.version()
                : "Đã có phiên bản mới: v" + manifest.version());
        lblTitle.setStyle("-fx-text-fill: #0F172A; -fx-font-size: 16px; -fx-font-weight: bold;");

        String subText = "Phiên bản hiện tại: v" + checkResult.currentVersion()
                + "   →   Phiên bản mới: v" + manifest.version()
                + (manifest.releasedAt().isBlank() ? "" : "   (" + manifest.releasedAt() + ")");
        Label lblSub = new Label(subText);
        lblSub.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-font-weight: bold;");

        VBox headerText = new VBox(3, lblTitle, lblSub);
        HBox header = new HBox(14, badge, headerText);
        header.setAlignment(Pos.CENTER_LEFT);

        Label lblNotesCap = new Label("Nội dung thay đổi:");
        lblNotesCap.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        TextArea txtNotes = new TextArea(
                manifest.releaseNotes().isBlank()
                        ? "- Cải thiện hiệu năng và sửa lỗi hệ thống."
                        : manifest.releaseNotes()
        );
        txtNotes.setEditable(false);
        txtNotes.setWrapText(true);
        txtNotes.setPrefRowCount(4);
        txtNotes.setStyle("-fx-control-inner-background: #F8FAFC; -fx-border-color: #E2E8F0; "
                + "-fx-border-radius: 6; -fx-font-size: 12.5px;");

        Label lblSource = new Label("Nguồn tải: " + manifest.resolvedInstallerSource());
        lblSource.setWrapText(true);
        lblSource.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11px; -fx-text-fill: #64748B;");

        // --- Khung tiến trình 3 bước trực quan ---
        Label step1 = createStepChip("1. Tải gói cài đặt");
        Label step2 = createStepChip("2. Kiểm tra SHA-256");
        Label step3 = createStepChip("3. Cài đặt & mở lại");
        HBox stepsBar = new HBox(8, step1, step2, step3);
        stepsBar.setAlignment(Pos.CENTER_LEFT);

        Label lblStage = new Label("Đang chuẩn bị tải...");
        lblStage.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Label lblPercent = new Label("0%");
        lblPercent.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + accent + ";");

        Region stageSpacer = new Region();
        HBox.setHgrow(stageSpacer, Priority.ALWAYS);
        HBox stageHeader = new HBox(8, lblStage, stageSpacer, lblPercent);
        stageHeader.setAlignment(Pos.CENTER_LEFT);

        ProgressBar progressBar = new ProgressBar(0);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setPrefHeight(14);
        progressBar.setStyle("-fx-accent: " + accent + ";");

        Label lblSpeed = new Label("Đang kết nối máy chủ chia sẻ LAN...");
        lblSpeed.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");

        VBox progressCard = new VBox(8, stepsBar, stageHeader, progressBar, lblSpeed);
        progressCard.setPadding(new Insets(12));
        progressCard.setStyle("-fx-background-color: #F0F9FF; -fx-border-color: #BAE6FD; "
                + "-fx-border-radius: 8; -fx-background-radius: 8;");
        progressCard.setVisible(false);
        progressCard.setManaged(false);

        VBox body = new VBox(10, header, lblNotesCap, txtNotes, lblSource, progressCard);
        body.setPadding(new Insets(18, 22, 12, 22));
        root.setCenter(body);

        Button btnUpdateNow = new Button("Cập nhật ngay");
        btnUpdateNow.setDefaultButton(true);
        btnUpdateNow.setStyle("-fx-background-color: " + accent + "; -fx-text-fill: #FFFFFF; "
                + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 8 18; -fx-cursor: hand;");

        Button btnLater = new Button("Để sau");
        btnLater.setStyle("-fx-background-color: #FFFFFF; -fx-text-fill: #334155; "
                + "-fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6; "
                + "-fx-padding: 8 16; -fx-cursor: hand;");

        Button btnConfig = new Button("⚙ Nguồn cập nhật");
        btnConfig.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #334155; "
                + "-fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6; "
                + "-fx-padding: 8 12; -fx-cursor: hand;");

        AtomicBoolean downloading = new AtomicBoolean(false);
        AtomicBoolean cancelled = new AtomicBoolean(false);

        if (mandatory) {
            btnLater.setText("Thoát ứng dụng");
        }

        btnLater.setOnAction(e -> {
            if (downloading.get()) {
                cancelled.set(true);
                lblStage.setText("Đang hủy tải...");
                btnLater.setDisable(true);
            } else if (mandatory) {
                stage.close();
                Platform.exit();
            } else {
                stage.close();
            }
        });

        stage.setOnCloseRequest(ev -> {
            if (downloading.get()) {
                cancelled.set(true);
            } else if (mandatory) {
                Platform.exit();
            }
        });

        btnConfig.setOnAction(e -> openConfigDialog(stage, beforeExitForUpdate));

        btnUpdateNow.setOnAction(e -> {
            if (downloading.getAndSet(true)) {
                return;
            }
            cancelled.set(false);
            btnUpdateNow.setDisable(true);
            btnConfig.setDisable(true);
            btnLater.setText("Hủy tải");
            btnLater.setDisable(false);

            progressCard.setVisible(true);
            progressCard.setManaged(true);
            stage.setHeight(495);

            setStepState(step1, StepState.ACTIVE);
            setStepState(step2, StepState.PENDING);
            setStepState(step3, StepState.PENDING);

            progressBar.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
            lblStage.setText("Đang tải bản cập nhật v" + manifest.version() + "...");
            lblPercent.setText("...");
            lblSpeed.setText("Đang kết nối tới thư mục cập nhật...");

            AtomicLong startedAtMs = new AtomicLong(System.currentTimeMillis());

            Task<Path> downloadTask = new Task<>() {
                @Override
                protected Path call() throws Exception {
                    return UpdateService.downloadInstaller(
                            manifest,
                            (copied, total, stageText) -> Platform.runLater(() -> {
                                boolean verifying = stageText != null && stageText.contains("SHA-256");
                                if (verifying) {
                                    setStepState(step1, StepState.DONE);
                                    setStepState(step2, StepState.ACTIVE);
                                    lblStage.setText("Đang kiểm tra mã toàn vẹn SHA-256...");
                                    lblPercent.setText("100%");
                                    progressBar.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
                                    lblSpeed.setText("Đảm bảo file cài đặt không bị lỗi đường truyền...");
                                    return;
                                }

                                setStepState(step1, StepState.ACTIVE);
                                long elapsedMs = Math.max(1L, System.currentTimeMillis() - startedAtMs.get());
                                double speedBytesPerSec = (copied * 1000.0) / elapsedMs;
                                double speedMbPerSec = speedBytesPerSec / (1024.0 * 1024.0);

                                if (total > 0) {
                                    double ratio = Math.min(1.0, (double) copied / total);
                                    int pct = (int) Math.round(ratio * 100.0);
                                    progressBar.setProgress(ratio);
                                    lblPercent.setText(pct + "%");
                                    lblStage.setText(String.format("Đang tải: %.1f MB / %.1f MB",
                                            copied / (1024.0 * 1024.0), total / (1024.0 * 1024.0)));

                                    long remainingBytes = Math.max(0L, total - copied);
                                    String etaText = speedBytesPerSec > 1024
                                            ? formatEta((long) Math.ceil(remainingBytes / speedBytesPerSec))
                                            : "đang tính...";
                                    lblSpeed.setText(String.format("Tốc độ: %.1f MB/s   •   Còn lại: %s",
                                            speedMbPerSec, etaText));
                                } else {
                                    progressBar.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
                                    lblPercent.setText("...");
                                    lblStage.setText(String.format("Đang tải: %.1f MB...", copied / (1024.0 * 1024.0)));
                                    lblSpeed.setText(String.format("Tốc độ: %.1f MB/s", speedMbPerSec));
                                }
                            }),
                            cancelled::get
                    );
                }
            };

            downloadTask.setOnSucceeded(ev -> {
                Path installerPath = downloadTask.getValue();
                setStepState(step1, StepState.DONE);
                setStepState(step2, StepState.DONE);
                setStepState(step3, StepState.ACTIVE);
                progressBar.setProgress(1.0);
                lblPercent.setText("100%");
                lblStage.setText("Tải hoàn tất! Đang chuyển sang cài đặt tự động...");
                lblSpeed.setText("Ứng dụng sẽ tự đóng để cài bản mới và mở lại ngay sau vài giây.");

                try {
                    UpdateService.launchInstallerAndRestart(installerPath, manifest.version());
                    stage.close();
                    if (beforeExitForUpdate != null) {
                        beforeExitForUpdate.run();
                    }
                    Platform.exit();
                    System.exit(0);
                } catch (Exception ex) {
                    downloading.set(false);
                    btnUpdateNow.setDisable(false);
                    btnConfig.setDisable(false);
                    btnLater.setText(mandatory ? "Thoát ứng dụng" : "Để sau");
                    lblStage.setText("Lỗi khởi chạy trình cài đặt");
                    lblSpeed.setText(ex.getMessage());
                    Notification.showError(stage, "Lỗi cài đặt cập nhật",
                            "Không thể khởi chạy file cài đặt:\n" + ex.getMessage(),
                            installerPath.toAbsolutePath().toString());
                }
            });

            downloadTask.setOnFailed(ev -> {
                downloading.set(false);
                btnUpdateNow.setDisable(false);
                btnConfig.setDisable(false);
                btnLater.setText(mandatory ? "Thoát ứng dụng" : "Để sau");
                btnLater.setDisable(false);

                Throwable ex = downloadTask.getException();
                String msg = ex != null ? ex.getMessage() : "Lỗi tải bản cập nhật.";
                lblStage.setText(cancelled.get() ? "Đã hủy tải bản cập nhật." : "Tải bản cập nhật thất bại");
                lblSpeed.setText(msg);
                progressBar.setProgress(0);
                lblPercent.setText("0%");

                if (!cancelled.get()) {
                    Notification.showError(stage, "Tải bản cập nhật thất bại", msg, null);
                }
            });

            Thread worker = new Thread(downloadTask, "baobi-update-download");
            worker.setDaemon(true);
            worker.start();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox footer = new HBox(10, btnConfig, spacer, btnLater, btnUpdateNow);
        footer.setPadding(new Insets(10, 22, 18, 22));
        footer.setAlignment(Pos.CENTER_RIGHT);
        root.setBottom(footer);

        Scene scene = new Scene(root, 560, 385);
        stage.setScene(scene);
        stage.showAndWait();
    }

    private enum StepState { PENDING, ACTIVE, DONE }

    private static Label createStepChip(String text) {
        Label lbl = new Label(text);
        setStepState(lbl, StepState.PENDING);
        return lbl;
    }

    private static void setStepState(Label chip, StepState state) {
        String baseText = chip.getText().replace("✓ ", "");
        switch (state) {
            case DONE -> {
                chip.setText("✓ " + baseText);
                chip.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #166534; "
                        + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 3 9; -fx-background-radius: 12;");
            }
            case ACTIVE -> {
                chip.setText(baseText);
                chip.setStyle("-fx-background-color: #0284C7; -fx-text-fill: #FFFFFF; "
                        + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 3 9; -fx-background-radius: 12;");
            }
            case PENDING -> {
                chip.setText(baseText);
                chip.setStyle("-fx-background-color: #E2E8F0; -fx-text-fill: #475569; "
                        + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 3 9; -fx-background-radius: 12;");
            }
        }
    }

    private static String formatEta(long seconds) {
        if (seconds <= 1) {
            return "~1 giây";
        }
        if (seconds < 60) {
            return "~" + seconds + " giây";
        }
        long mins = seconds / 60;
        long rem = seconds % 60;
        return "~" + mins + " phút " + rem + " giây";
    }

    /**
     * Hộp thoại cấu hình đường dẫn thư mục chia sẻ mạng nội bộ (SMB/UNC) hoặc HTTP URL cho auto-update.
     */
    public static void openConfigDialog(Window owner, Runnable beforeExitForUpdate) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("Cấu hình cập nhật tự động (LAN / SMB)");
        dialog.setHeaderText("Phiên bản hiện tại: v" + AppVersion.getCurrentVersion()
                + " — Lưu cấu hình tại " + UpdateConfigStore.getConfigPath());

        TextField txtSource = new TextField(UpdateConfigStore.getUpdateSource());
        txtSource.setPrefWidth(360);
        txtSource.setPromptText("VD: \\\\10.1.0.77\\Share\\baobi-update");

        Button btnBrowse = new Button("Chọn thư mục...");
        btnBrowse.setOnAction(e -> {
            DirectoryChooser chooser = new DirectoryChooser();
            chooser.setTitle("Chọn thư mục chia sẻ chứa update.json");
            File selected = chooser.showDialog(dialog.getDialogPane().getScene().getWindow());
            if (selected != null) {
                txtSource.setText(selected.getAbsolutePath());
            }
        });

        HBox sourceRow = new HBox(8, txtSource, btnBrowse);
        HBox.setHgrow(txtSource, Priority.ALWAYS);

        CheckBox chkAutoCheck = new CheckBox("Tự động kiểm tra phiên bản mới mỗi khi mở ứng dụng");
        chkAutoCheck.setSelected(UpdateConfigStore.isAutoCheckEnabled());

        Label lblHint = new Label(
                "Hỗ trợ thư mục mạng nội bộ (\\\\IP\\Share) hoặc URL HTTP chứa file update.json và file .msi.\n"
                        + "Sau khi cài đặt 1 lần, máy trạm sẽ tự nhận bản mới và cài đè tự động."
        );
        lblHint.setWrapText(true);
        lblHint.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");

        ProgressBar testBar = new ProgressBar(ProgressIndicator.INDETERMINATE_PROGRESS);
        testBar.setMaxWidth(Double.MAX_VALUE);
        testBar.setPrefHeight(10);
        testBar.setStyle("-fx-accent: #0284C7;");
        testBar.setVisible(false);
        testBar.setManaged(false);

        Label lblTestResult = new Label("");
        lblTestResult.setWrapText(true);
        lblTestResult.setStyle("-fx-font-size: 12px;");

        Button btnTest = new Button("Kiểm tra kết nối & tìm bản mới");
        btnTest.getStyleClass().add("button-outlined");
        btnTest.setOnAction(e -> {
            String src = txtSource.getText().trim();
            btnTest.setDisable(true);
            testBar.setVisible(true);
            testBar.setManaged(true);
            lblTestResult.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
            lblTestResult.setText("Đang kiểm tra kết nối tới " + src + "...");

            Task<UpdateService.CheckResult> testTask = new Task<>() {
                @Override
                protected UpdateService.CheckResult call() {
                    return UpdateService.checkForUpdate(src, 10);
                }
            };
            testTask.setOnSucceeded(ev -> {
                btnTest.setDisable(false);
                testBar.setVisible(false);
                testBar.setManaged(false);
                UpdateService.CheckResult res = testTask.getValue();
                if (res.hasUpdate()) {
                    lblTestResult.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0284C7;");
                    lblTestResult.setText("✓ " + res.message());
                    try {
                        UpdateConfigStore.save(src, chkAutoCheck.isSelected());
                    } catch (IOException ignored) {
                    }
                    dialog.setResult(ButtonType.OK);
                    dialog.hide();
                    Platform.runLater(() -> showUpdateAvailableDialog(owner, res, beforeExitForUpdate));
                } else if (res.status() == UpdateService.CheckStatus.UP_TO_DATE) {
                    lblTestResult.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #16A34A;");
                    lblTestResult.setText("✓ Kết nối thành công! " + res.message());
                } else {
                    lblTestResult.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #DC2626;");
                    lblTestResult.setText("× " + res.message());
                }
            });
            testTask.setOnFailed(ev -> {
                btnTest.setDisable(false);
                testBar.setVisible(false);
                testBar.setManaged(false);
                lblTestResult.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #DC2626;");
                lblTestResult.setText("× Lỗi kiểm tra: " + testTask.getException().getMessage());
            });
            Thread t = new Thread(testTask, "baobi-update-test");
            t.setDaemon(true);
            t.start();
        });

        VBox box = new VBox(10,
                new Label("Đường dẫn thư mục cập nhật (UNC / LAN / URL):"),
                sourceRow,
                chkAutoCheck,
                lblHint,
                btnTest,
                testBar,
                lblTestResult
        );
        box.setPadding(new Insets(14));
        box.setPrefWidth(520);

        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setText("Lưu cấu hình");
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try {
                UpdateConfigStore.save(txtSource.getText().trim(), chkAutoCheck.isSelected());
                Notification.showSuccess(owner, "Đã lưu cấu hình cập nhật",
                        "Nguồn cập nhật: " + txtSource.getText().trim(), null);
            } catch (IOException ex) {
                event.consume();
                Notification.showError(owner, "Lỗi lưu cấu hình", ex.getMessage(), null);
            }
        });

        dialog.showAndWait();
    }
}
