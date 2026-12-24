package com.stapimex.baobi.view;

import com.stapimex.baobi.model.UserSession;
import com.stapimex.baobi.update.AppVersion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.Map;

public class MainShellView extends BorderPane {

    public enum Route {
        DASHBOARD("Trang Chủ Tổng Quan", "Tổng quan"),
        HOP_DONG("Quản lý Hợp đồng / Đơn hàng", "Hợp đồng"),
        VAT_TU("Danh mục Vật tư Bao bì", "Vật tư"),
        DINH_MUC("Định mức Đóng gói", "Định mức"),
        QUY_DOI_PE("Quy đổi Bọc PE", "Quy đổi PE"),
        THEO_DOI_FULL("Bảng Theo dõi 34 Cột", "Theo dõi Full"),
        DOI_CHIEU("Đối chiếu & Khóa ca BB", "Đối chiếu"),
        NGUOI_DUNG("Quản lý Người dùng", "Người dùng"),
        AUDIT_LOGS("Nhật ký Hệ thống", "Audit Logs");

        private final String title;
        private final String shortName;

        Route(String title, String shortName) {
            this.title = title;
            this.shortName = shortName;
        }

        public String getTitle() { return title; }
        public String getShortName() { return shortName; }
    }

    private static final double SIDEBAR_EXPANDED_WIDTH = 248;
    private static final double SIDEBAR_COLLAPSED_WIDTH = 64;

    private final VBox sidebar = new VBox();
    private final HBox brandBar = new HBox(8);
    private final Label logo = new Label("BB");
    private final VBox brandText = new VBox(1);
    private final Region brandSpacer = new Region();
    private final VBox sidebarNavBox = new VBox(4);
    private final Label lblBrandTitle = new Label("STAPIMEX ERP");
    private final Label lblBrandSub = new Label("Phân hệ Bao bì Tân Long");
    private final Button btnToggleSidebar = new Button("☰");
    private final Button btnCheckUpdate = new Button("🔄  Cập nhật (v" + AppVersion.getCurrentVersion() + ")");
    private final Button btnUpdateConfig = new Button("⚙");
    private final Button btnLogout = new Button("Đăng Xuất / Thoát");

    private final Label lblBadge = new Label("BBTL");
    private final Label lblHeaderTitle = new Label("Trang Chủ Tổng Quan");
    private final Label lblUserName = new Label("bao_bi");
    private final Label lblUserRole = new Label("Nhân viên Bao bì");
    private final Label lblClock = new Label("--/--/---- | --:--:--");

    private final Label lblWelcome = new Label("Xin chào, bao_bi");

    private final StackPane contentArea = new StackPane();
    private final Map<Route, Button> navButtons = new LinkedHashMap<>();
    private final Map<Route, Button> quickOpenButtons = new LinkedHashMap<>();

    private boolean sidebarCollapsed = false;

    public MainShellView() {
        setStyle("-fx-background-color: #f3f5f8;");
        setLeft(buildSidebar());
        setTop(buildHeader());
        setCenter(buildContentWrapper());
        refreshUserInfo();
    }

    public void refreshUserInfo() {
        String displayName = UserSession.displayLabel();
        if (displayName == null || displayName.isBlank()) {
            displayName = System.getProperty("stapimex.user", "bao_bi");
        }

        String roleName = UserSession.getTenVaiTro();
        if (roleName == null || roleName.isBlank()) {
            roleName = "Nhân viên Bao bì";
        }

        lblUserName.setText(displayName);
        lblUserRole.setText(roleName);

        String shortGreeting = (UserSession.getHoTen() != null && !UserSession.getHoTen().isBlank())
                ? UserSession.getHoTen()
                : displayName;
        lblWelcome.setText("Xin chào, " + shortGreeting);

        Button userMgmtBtn = navButtons.get(Route.NGUOI_DUNG);
        if (userMgmtBtn != null) {
            boolean canManageUsers = UserSession.canManageUsers();
            userMgmtBtn.setVisible(canManageUsers);
            userMgmtBtn.setManaged(canManageUsers);
        }
    }

    private VBox buildSidebar() {
        sidebar.setMinWidth(SIDEBAR_EXPANDED_WIDTH);
        sidebar.setPrefWidth(SIDEBAR_EXPANDED_WIDTH);
        sidebar.setMaxWidth(SIDEBAR_EXPANDED_WIDTH);
        sidebar.setStyle("-fx-background-color: #0b1628;");

        // Brand bar
        logo.setMinSize(34, 34);
        logo.setPrefSize(34, 34);
        logo.setMaxSize(34, 34);
        logo.setAlignment(Pos.CENTER);
        logo.setStyle("-fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; "
                + "-fx-font-weight: bold; -fx-background-radius: 8;");

        lblBrandTitle.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px;");
        lblBrandSub.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        brandText.getChildren().setAll(lblBrandTitle, lblBrandSub);
        brandText.setMinWidth(0);

        HBox.setHgrow(brandSpacer, Priority.ALWAYS);
        brandSpacer.setMinWidth(0);

        btnToggleSidebar.setMinSize(34, 34);
        btnToggleSidebar.setPrefSize(34, 34);
        btnToggleSidebar.setMaxSize(34, 34);
        btnToggleSidebar.setStyle("-fx-background-color: #16243b; -fx-text-fill: #e2e8f0; "
                + "-fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 0;");

        brandBar.getChildren().setAll(logo, brandText, brandSpacer, btnToggleSidebar);
        brandBar.setAlignment(Pos.CENTER_LEFT);
        brandBar.setPadding(new Insets(12));
        brandBar.setMaxWidth(Double.MAX_VALUE);
        brandBar.setStyle("-fx-border-color: transparent transparent #1e293b transparent;");

        // Navigation items
        sidebarNavBox.setPadding(new Insets(10, 8, 10, 8));
        addNavItem(Route.DASHBOARD, "⌂", "Trang Chủ Tổng Quan");

        addSectionLabel("NGHIỆP VỤ BAO BÌ");
        addNavItem(Route.HOP_DONG, "📄", "Hợp đồng / Đơn hàng");
        addNavItem(Route.THEO_DOI_FULL, "📊", "Theo dõi kế hoạch bao bì");
        addNavItem(Route.DOI_CHIEU, "⚖", "Đối chiếu & Khóa ca");

        addSectionLabel("DANH MỤC & ĐỊNH MỨC");
        addNavItem(Route.VAT_TU, "📦", "Danh mục Vật tư");
        addNavItem(Route.DINH_MUC, "📐", "Định mức Đóng gói");
        addNavItem(Route.QUY_DOI_PE, "🔄", "Quy đổi Bọc PE");

        addSectionLabel("HỆ THỐNG");
        addNavItem(Route.NGUOI_DUNG, "👤", "Quản lý Người dùng");
        addNavItem(Route.AUDIT_LOGS, "🕒", "Nhật ký Audit Logs");

        ScrollPane navScroll = new ScrollPane(sidebarNavBox);
        navScroll.setFitToWidth(true);
        navScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        navScroll.setStyle("-fx-background-color: transparent; -fx-background: #0b1628;");
        navScroll.setMinWidth(0);
        navScroll.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(navScroll, Priority.ALWAYS);

        // Footer update + logout
        btnCheckUpdate.setMaxWidth(Double.MAX_VALUE);
        btnCheckUpdate.setStyle("-fx-background-color: #132238; -fx-text-fill: #7dd3fc; "
                + "-fx-border-color: #1e3a5f; -fx-border-radius: 6; -fx-background-radius: 6; "
                + "-fx-padding: 8 10; -fx-cursor: hand; -fx-alignment: CENTER_LEFT; -fx-font-size: 12px;");
        HBox.setHgrow(btnCheckUpdate, Priority.ALWAYS);

        btnUpdateConfig.setMinSize(34, 34);
        btnUpdateConfig.setPrefSize(34, 34);
        btnUpdateConfig.setTooltip(new Tooltip("Cấu hình nguồn cập nhật (LAN/SMB)"));
        btnUpdateConfig.setStyle("-fx-background-color: #132238; -fx-text-fill: #cbd5e1; "
                + "-fx-border-color: #1e3a5f; -fx-border-radius: 6; -fx-background-radius: 6; "
                + "-fx-cursor: hand; -fx-padding: 0;");

        HBox updateRow = new HBox(6, btnCheckUpdate, btnUpdateConfig);
        updateRow.setAlignment(Pos.CENTER_LEFT);

        btnLogout.setMaxWidth(Double.MAX_VALUE);
        btnLogout.setStyle("-fx-background-color: #111c2e; -fx-text-fill: #cbd5e1; "
                + "-fx-border-color: #1e293b; -fx-border-radius: 6; -fx-background-radius: 6; "
                + "-fx-padding: 10 12; -fx-cursor: hand; -fx-alignment: CENTER_LEFT;");
        VBox footer = new VBox(8, updateRow, btnLogout);
        footer.setPadding(new Insets(10));
        footer.setStyle("-fx-border-color: #1e293b transparent transparent transparent;");

        sidebar.getChildren().addAll(brandBar, navScroll, footer);
        return sidebar;
    }

    private void addSectionLabel(String text) {
        Label lbl = new Label(text);
        lbl.setUserData("SECTION_HEADER");
        lbl.setPadding(new Insets(12, 10, 4, 10));
        lbl.setStyle("-fx-text-fill: #64748b; -fx-font-size: 10px; -fx-font-weight: bold;");
        sidebarNavBox.getChildren().add(lbl);
    }

    private void addNavItem(Route route, String icon, String text) {
        Button btn = new Button(icon + "  " + text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setUserData(icon);
        btn.setPadding(new Insets(9, 12, 9, 12));
        btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #cbd5e1; "
                + "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 13px;");
        navButtons.put(route, btn);
        sidebarNavBox.getChildren().add(btn);
    }

    private HBox buildHeader() {
        lblBadge.setStyle("-fx-background-color: #e0e7ff; -fx-text-fill: #1d4ed8; "
                + "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 4 10; -fx-background-radius: 6;");

        lblHeaderTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lblUserName.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");
        lblUserRole.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        VBox userBox = new VBox(0, lblUserName, lblUserRole);
        userBox.setAlignment(Pos.CENTER_RIGHT);

        lblClock.setStyle("-fx-background-color: #fff1f2; -fx-text-fill: #e11d48; "
                + "-fx-border-color: #fecdd3; -fx-border-radius: 6; -fx-background-radius: 6; "
                + "-fx-padding: 5 12; -fx-font-weight: bold; -fx-font-size: 12px;");

        HBox header = new HBox(12, lblBadge, lblHeaderTitle, spacer, userBox, lblClock);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 20, 10, 20));
        header.setStyle("-fx-background-color: #ffffff; "
                + "-fx-border-color: transparent transparent #e2e8f0 transparent;");
        return header;
    }

    private StackPane buildContentWrapper() {
        contentArea.setPadding(new Insets(16));
        contentArea.setMinWidth(0);
        contentArea.setMaxWidth(Double.MAX_VALUE);
        return contentArea;
    }

    public VBox buildDashboardView(
            Label lblKpiHopDong,
            Label lblKpiVatTu,
            Label lblKpiDinhMuc,
            Label lblKpiQuyDoiPe
    ) {
        refreshUserInfo();
        VBox banner = buildDashboardBanner();

        Label secTitle = new Label("TRUY CẬP NHANH PHÂN HỆ BAO BÌ");
        secTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #64748b;");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        for (int c = 0; c < 4; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        grid.add(createQuickCard(Route.HOP_DONG, "📄", "#0284c7", "Hợp đồng / Đơn hàng",
                "Quản lý don_hang_hop_dong, lọc trạng thái & nhập nhanh.", lblKpiHopDong), 0, 0);
        grid.add(createQuickCard(Route.VAT_TU, "📦", "#7c3aed", "Danh mục Vật tư",
                "Tra cứu mã thùng, bọc PE, nhãn/decal trong danh_muc_vat_tu.", lblKpiVatTu), 1, 0);
        grid.add(createQuickCard(Route.DINH_MUC, "📐", "#059669", "Định mức Đóng gói",
                "Quản lý hệ số chuẩn theo mặt hàng, qui cách & size.", lblKpiDinhMuc), 2, 0);
        grid.add(createQuickCard(Route.QUY_DOI_PE, "🔄", "#ea580c", "Quy đổi Bọc PE",
                "Hệ số quy đổi cái/kg cho danh_muc_quy_doi_boc_pe.", lblKpiQuyDoiPe), 3, 0);

        VBox root = new VBox(16, banner, secTitle, grid);
        root.setMinWidth(0);
        return root;
    }

    private VBox buildDashboardBanner() {
        lblWelcome.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 24px; -fx-font-weight: bold;");
        Label desc = new Label("Hệ thống Quản lý Bao bì, Hợp đồng & Đối chiếu Kho — Xí nghiệp Tân Long (STAPIMEX)");
        desc.setWrapText(true);
        desc.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 13px;");
        VBox banner = new VBox(6, lblWelcome, desc);
        banner.setPadding(new Insets(22, 26, 22, 26));
        banner.setStyle("-fx-background-color: #0b1628; -fx-background-radius: 10;");
        banner.setMaxWidth(Double.MAX_VALUE);
        return banner;
    }

    private VBox createQuickCard(
            Route targetRoute, String icon, String accentHex,
            String name, String description, Label countLabel
    ) {
        Label iconLbl = new Label(icon + "  " + name);
        iconLbl.setWrapText(true);
        iconLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + accentHex + ";");

        countLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #475569;");

        Label descLbl = new Label(description);
        descLbl.setWrapText(true);
        descLbl.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");
        VBox.setVgrow(descLbl, Priority.ALWAYS);

        Button btnOpen = new Button("Mở công cụ →");
        btnOpen.setMaxWidth(Double.MAX_VALUE);
        btnOpen.setStyle("-fx-background-color: #ffffff; -fx-text-fill: " + accentHex + "; "
                + "-fx-border-color: " + accentHex + "; -fx-border-radius: 6; "
                + "-fx-background-radius: 6; -fx-font-weight: bold; -fx-cursor: hand;");
        quickOpenButtons.put(targetRoute, btnOpen);

        VBox card = new VBox(8, iconLbl, countLabel, descLbl, btnOpen);
        card.setPadding(new Insets(16));
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 10; "
                + "-fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        return card;
    }

    public void setActiveRoute(Route route) {
        lblHeaderTitle.setText(route.getTitle());
        navButtons.forEach((r, btn) -> {
            if (r == route) {
                btn.setStyle("-fx-background-color: #1d4ed8; -fx-text-fill: #ffffff; "
                        + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 13px;");
            } else {
                btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #cbd5e1; "
                        + "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 13px;");
            }
        });
    }

    public void setContent(Region view) {
        contentArea.getChildren().setAll(view);
    }

    public void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        double targetWidth = sidebarCollapsed ? SIDEBAR_COLLAPSED_WIDTH : SIDEBAR_EXPANDED_WIDTH;

        sidebar.setMinWidth(targetWidth);
        sidebar.setPrefWidth(targetWidth);
        sidebar.setMaxWidth(targetWidth);

        // Khi thu gọn: ẩn logo BB & chữ thương hiệu, chỉ giữ nút ☰ căn giữa cho gọn
        logo.setVisible(!sidebarCollapsed);
        logo.setManaged(!sidebarCollapsed);
        brandText.setVisible(!sidebarCollapsed);
        brandText.setManaged(!sidebarCollapsed);
        brandSpacer.setVisible(!sidebarCollapsed);
        brandSpacer.setManaged(!sidebarCollapsed);

        brandBar.setSpacing(sidebarCollapsed ? 0 : 8);
        brandBar.setPadding(new Insets(12, sidebarCollapsed ? 0 : 12, 12, sidebarCollapsed ? 0 : 12));
        brandBar.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);

        // Ẩn tiêu đề nhóm khi thu gọn
        sidebarNavBox.getChildren().forEach(node -> {
            if ("SECTION_HEADER".equals(node.getUserData())) {
                node.setVisible(!sidebarCollapsed);
                node.setManaged(!sidebarCollapsed);
            }
        });

        btnCheckUpdate.setText(sidebarCollapsed ? "🔄" : "🔄  Cập nhật (v" + AppVersion.getCurrentVersion() + ")");
        btnCheckUpdate.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);
        btnUpdateConfig.setVisible(!sidebarCollapsed);
        btnUpdateConfig.setManaged(!sidebarCollapsed);

        btnLogout.setText(sidebarCollapsed ? "⏻" : "Đăng Xuất / Thoát");
        btnLogout.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);

        navButtons.forEach((route, btn) -> {
            String icon = (String) btn.getUserData();
            btn.setText(sidebarCollapsed ? icon : icon + "  " + route.getShortName());
            btn.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);
            btn.setContentDisplay(ContentDisplay.TEXT_ONLY);
        });

        sidebar.requestLayout();
        if (getScene() != null && getScene().getRoot() != null) {
            getScene().getRoot().requestLayout();
        }
    }

    public void setClockText(String text) { lblClock.setText(text); }
    public Button getBtnToggleSidebar() { return btnToggleSidebar; }
    public Button getBtnCheckUpdate() { return btnCheckUpdate; }
    public Button getBtnUpdateConfig() { return btnUpdateConfig; }
    public Button getBtnLogout() { return btnLogout; }
    public Map<Route, Button> getNavButtons() { return navButtons; }
    public Map<Route, Button> getQuickOpenButtons() { return quickOpenButtons; }
}