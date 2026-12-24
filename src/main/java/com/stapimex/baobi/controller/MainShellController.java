package com.stapimex.baobi.controller;

import com.stapimex.baobi.App;
import com.stapimex.baobi.dao.AbstractDao;
import com.stapimex.baobi.dao.DonHangDao;
import com.stapimex.baobi.dao.NguoiDungDao;
import com.stapimex.baobi.dao.TheoDoiBaoBiFullDao;
import com.stapimex.baobi.helper.AppNavigator;
import com.stapimex.baobi.model.UserSession;
import com.stapimex.baobi.update.UpdateDialog;
import com.stapimex.baobi.view.DonHangView;
import com.stapimex.baobi.view.LoginView;
import com.stapimex.baobi.view.MainShellView;
import com.stapimex.baobi.view.MainShellView.Route;
import com.stapimex.baobi.view.NguoiDungView;
import com.stapimex.baobi.view.TheoDoiBaoBiFullView;
import com.stapimex.baobi.view.ui.Notification;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainShellController {

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy | HH:mm:ss");

    private final MainShellView shellView;
    private final DonHangDao donHangDao;
    private final TheoDoiBaoBiFullDao theoDoiBaoBiFullDao;
    private final NguoiDungDao nguoiDungDao;
    private final SummaryDao summaryDao = new SummaryDao();

    private final Map<Route, Region> viewCache = new EnumMap<>(Route.class);
    private DonHangController donHangController;
    private TheoDoiBaoBiFullController theoDoiFullController;
    private NguoiDungController nguoiDungController;
    private boolean theoDoiFullDirty = false;

    private final Label lblKpiHopDong = new Label("Đang tải...");
    private final Label lblKpiVatTu = new Label("Đang tải...");
    private final Label lblKpiDinhMuc = new Label("Đang tải...");
    private final Label lblKpiQuyDoiPe = new Label("Đang tải...");

    private final Timeline clockTimeline;
    private final ExecutorService bgExecutor;

    public MainShellController(MainShellView shellView, DonHangDao donHangDao, TheoDoiBaoBiFullDao theoDoiBaoBiFullDao) {
        this(shellView, donHangDao, theoDoiBaoBiFullDao, new NguoiDungDao());
    }

    public MainShellController(MainShellView shellView, DonHangDao donHangDao,
                               TheoDoiBaoBiFullDao theoDoiBaoBiFullDao, NguoiDungDao nguoiDungDao) {
        this.shellView = shellView;
        this.donHangDao = donHangDao;
        this.theoDoiBaoBiFullDao = theoDoiBaoBiFullDao;
        this.nguoiDungDao = nguoiDungDao;
        this.bgExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "baobi-shell-bg");
            t.setDaemon(true);
            return t;
        });

        this.clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateClock()));
        this.clockTimeline.setCycleCount(Timeline.INDEFINITE);

        bindEvents();
        updateClock();
        clockTimeline.play();

        navigate(Route.DASHBOARD);
        bindQuickOpenEvents();
        refreshDashboardCounts();
    }

    private void bindEvents() {
        shellView.getBtnToggleSidebar().setOnAction(e -> shellView.toggleSidebar());

        shellView.getNavButtons().forEach((route, btn) ->
                btn.setOnAction(e -> navigate(route)));

        shellView.getBtnCheckUpdate().setOnAction(e -> {
            Window owner = shellView.getScene() != null ? shellView.getScene().getWindow() : null;
            UpdateDialog.checkAndPrompt(owner, false, App::shutdownResources);
        });

        shellView.getBtnUpdateConfig().setOnAction(e -> {
            Window owner = shellView.getScene() != null ? shellView.getScene().getWindow() : null;
            UpdateDialog.openConfigDialog(owner, App::shutdownResources);
        });

        shellView.getBtnLogout().setOnAction(e -> {
            Window owner = shellView.getBtnLogout().getScene() != null
                    ? shellView.getBtnLogout().getScene().getWindow()
                    : null;

            Notification.confirm(
                    owner,
                    "Xác nhận đăng xuất",
                    "Thoát khỏi hệ thống Quản lý Bao bì Tân Long?",
                    Notification.DialogKind.WARNING
            ).ifPresent(confirmed -> {
                if (confirmed) {
                    shutdown();
                    UserSession.clear();
                    Stage mainStage = (owner instanceof Stage s) ? s : null;
                    AppNavigator.openLogin(mainStage);
                }
            });
        });

    }

    private void bindQuickOpenEvents() {
        shellView.getQuickOpenButtons().forEach((route, btn) -> {
            btn.setDisable(false);
            btn.setMouseTransparent(false);
            btn.setPickOnBounds(true);
            btn.setOnAction(e -> {
                e.consume();
                navigate(route);
            });
            btn.setOnMouseClicked(e -> {
                if (e.getClickCount() == 1 && !btn.isArmed()) {
                    e.consume();
                    navigate(route);
                }
            });
        });
    }

    public void navigate(Route route) {
        if (route == Route.NGUOI_DUNG && !UserSession.canManageUsers()) {
            Window owner = shellView.getScene() != null ? shellView.getScene().getWindow() : null;
            Notification.showWarning(owner, "Không có quyền truy cập",
                    "Chức năng Quản lý Người dùng chỉ dành cho tài khoản Quản trị hệ thống (ADMIN).", null);
            return;
        }

        boolean wasCached = viewCache.containsKey(route);
        Region target = viewCache.get(route);

        if (target == null) {
            try {
                target = createViewForRoute(route);
                viewCache.put(route, target);
            } catch (Exception ex) {
                ex.printStackTrace();
                Alert err = new Alert(Alert.AlertType.ERROR,
                        "Không thể mở phân hệ " + route.getTitle() + ":\n" + ex.getMessage(),
                        ButtonType.OK);
                err.setHeaderText("Lỗi khởi tạo màn hình");
                err.showAndWait();
                return;
            }
        }

        shellView.setActiveRoute(route);
        shellView.setContent(target);
        target.toFront();

        if (route == Route.DASHBOARD) {
            bindQuickOpenEvents();
            refreshDashboardCounts();
        } else if (route == Route.HOP_DONG && wasCached && donHangController != null) {
            donHangController.loadData(null, true);
        } else if (route == Route.THEO_DOI_FULL && wasCached && theoDoiFullDirty && theoDoiFullController != null) {
            theoDoiFullDirty = false;
            theoDoiFullController.loadData(false, false);
        } else if (route == Route.NGUOI_DUNG && wasCached && nguoiDungController != null) {
            nguoiDungController.loadRolesAndUsers(null);
        }
    }

    private Region createViewForRoute(Route route) {
        return switch (route) {
            case DASHBOARD -> shellView.buildDashboardView(
                    lblKpiHopDong, lblKpiVatTu, lblKpiDinhMuc, lblKpiQuyDoiPe
            );
            case HOP_DONG -> {
                DonHangView hdView = new DonHangView();
                this.donHangController = new DonHangController(hdView, donHangDao);
                this.donHangController.setOnMaterialsChanged(() -> this.theoDoiFullDirty = true);
                yield hdView;
            }
            case THEO_DOI_FULL -> {
                TheoDoiBaoBiFullView fullView = new TheoDoiBaoBiFullView();
                this.theoDoiFullController = new TheoDoiBaoBiFullController(fullView, theoDoiBaoBiFullDao);
                yield fullView;
            }
            case NGUOI_DUNG -> {
                NguoiDungView userView = new NguoiDungView();
                this.nguoiDungController = new NguoiDungController(userView, nguoiDungDao);
                yield userView;
            }
            default -> buildPlaceholder(route);
        };
    }

    private Region buildPlaceholder(Route route) {
        Label title = new Label(route.getTitle());
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");
        Label info = new Label("Phân hệ con đang chờ nối DAO/View tương ứng trong CSDL bao_bi_tan_long.");
        info.setStyle("-fx-text-fill: #64748b;");

        VBox box = new VBox(8, title, info);
        box.setPadding(new Insets(24));
        box.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 10; "
                + "-fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        return box;
    }

    private void refreshDashboardCounts() {
        Task<long[]> task = new Task<>() {
            @Override
            protected long[] call() {
                return new long[]{
                        summaryDao.count("don_hang_hop_dong"),
                        summaryDao.count("danh_muc_vat_tu"),
                        summaryDao.count("dinh_muc_dong_goi"),
                        summaryDao.count("danh_muc_quy_doi_boc_pe")
                };
            }
        };
        task.setOnSucceeded(e -> {
            long[] c = task.getValue();
            lblKpiHopDong.setText(c[0] + " dòng");
            lblKpiVatTu.setText(c[1] + " mã");
            lblKpiDinhMuc.setText(c[2] + " định mức");
            lblKpiQuyDoiPe.setText(c[3] + " mã PE");
        });
        task.setOnFailed(e -> {
            lblKpiHopDong.setText("Lỗi DB");
            lblKpiVatTu.setText("Lỗi DB");
            lblKpiDinhMuc.setText("Lỗi DB");
            lblKpiQuyDoiPe.setText("Lỗi DB");
        });
        bgExecutor.submit(task);
    }

    private void updateClock() {
        shellView.setClockText(LocalDateTime.now().format(CLOCK_FMT));
    }

    public void shutdown() {
        clockTimeline.stop();
        if (donHangController != null) {
            donHangController.shutdown();
        }
        if (theoDoiFullController != null) {
            theoDoiFullController.shutdown();
        }
        if (nguoiDungController != null) {
            nguoiDungController.shutdown();
        }
        bgExecutor.shutdownNow();
    }

    private static final class SummaryDao extends AbstractDao {
        long count(String table) {
            return queryCount("SELECT COUNT(*) FROM " + table);
        }
    }
}