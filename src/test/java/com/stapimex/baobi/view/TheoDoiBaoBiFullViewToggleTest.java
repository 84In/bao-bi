package com.stapimex.baobi.view;

import atlantafx.base.theme.PrimerLight;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.skin.VirtualFlow;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class TheoDoiBaoBiFullViewToggleTest {

    private static volatile boolean fxStarted = false;

    @BeforeAll
    static void startFx() throws Exception {
        if (!fxStarted) {
            CountDownLatch latch = new CountDownLatch(1);
            try {
                Platform.startup(() -> {
                    Platform.setImplicitExit(false);
                    Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                    fxStarted = true;
                    latch.countDown();
                });
            } catch (IllegalStateException alreadyStarted) {
                fxStarted = true;
                latch.countDown();
            }
            assertTrue(latch.await(15, TimeUnit.SECONDS), "JavaFX toolkit failed to start");
        }
    }

    @Test
    void testTogglePinAndGroupPreservesLayoutHeadersAndTables() throws Exception {
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<TheoDoiBaoBiFullView> viewRef = new AtomicReference<>();
        AtomicReference<CheckBox> chkGroupRef = new AtomicReference<>();
        AtomicReference<CheckBox> chkPinRef = new AtomicReference<>();
        List<Throwable> uncaught = new ArrayList<>();

        runOnFxAndWait(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((t, e) -> uncaught.add(e));
            MainShellView shell = new MainShellView();
            TheoDoiBaoBiFullView view = new TheoDoiBaoBiFullView();
            view.setRows(manyRows());
            shell.setContent(view);

            Stage stage = new Stage();
            Scene scene = new Scene(shell, 1400, 800);
            stage.setScene(scene);
            stage.show();
            stageRef.set(stage);
            viewRef.set(view);
            chkGroupRef.set(findCheckBox(view, "Nhóm theo HĐ"));
            chkPinRef.set(findCheckBox(view, "Ghim 10 cột"));
        });

        try {
            waitPulses();

            // 1. Initial state (pinned=true, grouped=true)
            runOnFxAndWait(() -> {
                TheoDoiBaoBiFullView view = viewRef.get();
                assertNoSidebarOverflow(view, 248.0, 1400.0);
                assertPinnedTablesHealthy(view);
            });

            // 2. Uncheck Pin (while grouped) + scroll horizontally
            runOnFxAndWait(() -> chkPinRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> {
                TheoDoiBaoBiFullView view = viewRef.get();
                assertNoSidebarOverflow(view, 248.0, 1400.0);
                assertUnpinnedTableHealthy(view);
                scrollTable(view.getTable(), Orientation.HORIZONTAL, 0.45);
                view.applyCss();
                view.layout();
            });
            waitPulses();

            // 3. Uncheck Group (while unpinned) + select row
            runOnFxAndWait(() -> {
                chkGroupRef.get().fire();
                viewRef.get().getTable().getSelectionModel().select(2);
            });
            waitPulses();
            runOnFxAndWait(() -> {
                TheoDoiBaoBiFullView view = viewRef.get();
                assertNoSidebarOverflow(view, 248.0, 1400.0);
                assertUnpinnedTableHealthy(view);
                assertEquals(36, view.getDisplayItems().size());
                scrollTable(view.getTable(), Orientation.HORIZONTAL, 0.0);
                view.applyCss();
                view.layout();
            });
            waitPulses();

            // 4. Re-check Pin (while ungrouped)
            runOnFxAndWait(() -> chkPinRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> {
                TheoDoiBaoBiFullView view = viewRef.get();
                assertNoSidebarOverflow(view, 248.0, 1400.0);
                assertPinnedTablesHealthy(view);
            });

            // 5. Re-check Group (while pinned)
            runOnFxAndWait(() -> chkGroupRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> {
                TheoDoiBaoBiFullView view = viewRef.get();
                assertNoSidebarOverflow(view, 248.0, 1400.0);
                assertPinnedTablesHealthy(view);
                assertEquals(48, view.getDisplayItems().size());
            });

            // 6. Second toggle cycle to verify idempotency
            runOnFxAndWait(() -> chkPinRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> assertUnpinnedTableHealthy(viewRef.get()));
            runOnFxAndWait(() -> chkPinRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> assertPinnedTablesHealthy(viewRef.get()));

            // 7. Narrow window test (1140x680)
            runOnFxAndWait(() -> {
                stageRef.get().setWidth(1140);
                stageRef.get().setHeight(680);
            });
            waitPulses();
            runOnFxAndWait(() -> assertNoSidebarOverflow(viewRef.get(), 248.0, 1140.0));
        } finally {
            runOnFxAndWait(() -> {
                if (stageRef.get() != null) {
                    stageRef.get().close();
                }
            });
        }

        assertTrue(uncaught.isEmpty(), "Unexpected uncaught exceptions on FX thread: " + uncaught);
    }

    @Test
    void testVerticalRowAlignmentWhenTogglingGroupWhileScrolledAndPinned() throws Exception {
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<TheoDoiBaoBiFullView> viewRef = new AtomicReference<>();
        AtomicReference<CheckBox> chkGroupRef = new AtomicReference<>();
        AtomicReference<CheckBox> chkPinRef = new AtomicReference<>();
        List<Throwable> uncaught = new ArrayList<>();

        runOnFxAndWait(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((t, e) -> uncaught.add(e));
            MainShellView shell = new MainShellView();
            TheoDoiBaoBiFullView view = new TheoDoiBaoBiFullView();
            view.setRows(manyRows(250)); // 750 data rows (similar to production 749 rows)
            shell.setContent(view);

            Stage stage = new Stage();
            Scene scene = new Scene(shell, 1400, 800);
            stage.setScene(scene);
            stage.show();
            stageRef.set(stage);
            viewRef.set(view);
            chkGroupRef.set(findCheckBox(view, "Nhóm theo HĐ"));
            chkPinRef.set(findCheckBox(view, "Ghim 10 cột"));
        });

        try {
            waitPulses();

            // Scroll ~25% down while pinned + grouped
            runOnFxAndWait(() -> scrollTable(viewRef.get().getTable(), Orientation.VERTICAL, 0.25));
            waitPulses();
            runOnFxAndWait(() -> assertVerticalRowsAligned(viewRef.get(), "pinned+grouped scrolled 25%"));

            // Uncheck Group while pinned + scrolled down
            runOnFxAndWait(() -> chkGroupRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> assertVerticalRowsAligned(viewRef.get(), "after unchecking Group while scrolled 25%"));

            // Scroll to ~60% while ungrouped, then re-check Group
            runOnFxAndWait(() -> scrollTable(viewRef.get().getTable(), Orientation.VERTICAL, 0.60));
            waitPulses();
            runOnFxAndWait(() -> assertVerticalRowsAligned(viewRef.get(), "ungrouped scrolled 60%"));

            runOnFxAndWait(() -> chkGroupRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> assertVerticalRowsAligned(viewRef.get(), "after re-checking Group while scrolled 60%"));

            // Unpin -> scroll vertically -> re-pin -> uncheck Group
            runOnFxAndWait(() -> chkPinRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> scrollTable(viewRef.get().getTable(), Orientation.VERTICAL, 0.35));
            waitPulses();
            runOnFxAndWait(() -> chkPinRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> assertVerticalRowsAligned(viewRef.get(), "after unpin -> scroll -> re-pin"));

            runOnFxAndWait(() -> chkGroupRef.get().fire());
            waitPulses();
            runOnFxAndWait(() -> assertVerticalRowsAligned(viewRef.get(), "after unpin -> scroll -> re-pin -> uncheck Group"));
        } finally {
            runOnFxAndWait(() -> {
                if (stageRef.get() != null) {
                    stageRef.get().close();
                }
            });
        }

        assertTrue(uncaught.isEmpty(), "Unexpected uncaught exceptions on FX thread: " + uncaught);
    }

    private static void assertVerticalRowsAligned(TheoDoiBaoBiFullView view, String phase) {
        TableView<?> main = view.getTable();
        TableView<?> frozen = null;
        for (Node n : view.lookupAll(".table-view")) {
            if (n instanceof TableView<?> tv && tv != main) {
                frozen = tv;
                break;
            }
        }
        assertNotNull(frozen, "frozenTable must exist in pinned mode (" + phase + ")");
        VirtualFlow<?> mainFlow = (VirtualFlow<?>) main.lookup(".virtual-flow");
        VirtualFlow<?> frozenFlow = (VirtualFlow<?>) frozen.lookup(".virtual-flow");
        assertNotNull(mainFlow);
        assertNotNull(frozenFlow);

        IndexedCell<?> mainFirst = mainFlow.getFirstVisibleCell();
        IndexedCell<?> frozenFirst = frozenFlow.getFirstVisibleCell();
        assertNotNull(mainFirst, "mainTable first visible cell must not be null (" + phase + ")");
        assertNotNull(frozenFirst, "frozenTable first visible cell must not be null (" + phase + ")");

        assertEquals(mainFirst.getIndex(), frozenFirst.getIndex(),
                "First visible row index mismatch between mainTable and frozenTable at: " + phase);
        assertEquals(mainFirst.getLayoutY(), frozenFirst.getLayoutY(), 1.5,
                "First visible row Y offset mismatch between mainTable and frozenTable at: " + phase);
    }

    private static void assertNoSidebarOverflow(TheoDoiBaoBiFullView view, double sidebarWidth, double sceneWidth) {
        double leftX = view.localToScene(0, 0).getX();
        double rightX = view.localToScene(view.getWidth(), 0).getX();
        assertTrue(leftX >= sidebarWidth - 1.0,
                "View overflowed left onto sidebar! leftX=" + leftX + " sidebarWidth=" + sidebarWidth);
        assertTrue(rightX <= sceneWidth + 1.0,
                "View overflowed right off scene! rightX=" + rightX + " sceneWidth=" + sceneWidth);
    }

    private static void assertPinnedTablesHealthy(TheoDoiBaoBiFullView view) {
        TableView<?> main = view.getTable();
        assertNotNull(main.getScene(), "mainTable must remain attached to Scene when pinned");
        assertTrue(main.getWidth() > 200, "mainTable width must be > 200 when pinned, got " + main.getWidth());

        List<TableView<?>> tables = new ArrayList<>();
        for (Node n : view.lookupAll(".table-view")) {
            if (n instanceof TableView<?> tv) {
                tables.add(tv);
            }
        }
        assertEquals(2, tables.size(), "Pinned mode must display both frozenTable and mainTable");
        TableView<?> frozen = tables.stream().filter(t -> t != main).findFirst().orElseThrow();
        assertEquals(10, frozen.getColumns().size(), "frozenTable must keep all 10 pinned columns");
        assertTrue(frozen.getWidth() > 200, "frozenTable width must be > 200, got " + frozen.getWidth());

        for (TableColumn<?, ?> col : frozen.getColumns()) {
            Node g = col.getGraphic();
            assertInstanceOf(Label.class, g, "Frozen column header graphic must be Label");
            Label lbl = (Label) g;
            assertNotNull(lbl.getText());
            assertFalse(lbl.getText().isBlank(), "Frozen column header text must not be blank");
            assertNotNull(lbl.getScene(), "Frozen column header Label must be attached to Scene: " + lbl.getText());
        }

        Node frozenHdr = frozen.lookup(".column-header-background");
        Node mainHdr = main.lookup(".column-header-background");
        assertNotNull(frozenHdr);
        assertNotNull(mainHdr);
        assertEquals(mainHdr.getBoundsInLocal().getHeight(), frozenHdr.getBoundsInLocal().getHeight(), 2.0,
                "Frozen and main table header heights must match");
    }

    private static void assertUnpinnedTableHealthy(TheoDoiBaoBiFullView view) {
        TableView<?> main = view.getTable();
        assertNotNull(main.getScene(), "mainTable must be attached to Scene when unpinned");
        assertTrue(main.getWidth() > 700, "mainTable should span full content width when unpinned, got " + main.getWidth());

        long visibleTopLevelCols = main.getColumns().stream().filter(TableColumn::isVisible).count();
        assertEquals(34, visibleTopLevelCols, "Unpinned mainTable should have 34 visible top-level columns (TLSX hidden)");

        for (int i = 0; i < 10; i++) {
            TableColumn<?, ?> col = main.getColumns().get(i);
            assertTrue(col.isVisible(), "First 10 column #" + i + " should be visible when unpinned");
            Node g = col.getGraphic();
            assertInstanceOf(Label.class, g);
            assertNotNull(g.getScene(), "Unpinned column header graphic must be attached to Scene");
        }
    }

    private static void scrollTable(TableView<?> tbl, Orientation orientation, double ratio) {
        for (Node n : tbl.lookupAll(".scroll-bar")) {
            if (n instanceof ScrollBar sb && sb.getOrientation() == orientation) {
                double val = sb.getMin() + (sb.getMax() - sb.getMin()) * ratio;
                sb.setValue(val);
            }
        }
    }

    private static void waitPulses() throws Exception {
        Thread.sleep(250);
        runOnFxAndWait(() -> {});
        Thread.sleep(150);
        runOnFxAndWait(() -> {});
    }

    private static CheckBox findCheckBox(Node root, String partialText) {
        for (Node n : root.lookupAll(".check-box")) {
            if (n instanceof CheckBox cb && cb.getText() != null && cb.getText().contains(partialText)) {
                return cb;
            }
        }
        return null;
    }

    private static List<TheoDoiBaoBiFull> manyRows() {
        return manyRows(12);
    }

    private static List<TheoDoiBaoBiFull> manyRows(int groupCount) {
        List<TheoDoiBaoBiFull> list = new ArrayList<>();
        for (int g = 1; g <= groupCount; g++) {
            String tt = (g == 2) ? "tam_ngung" : (g == 3 ? "da_hoan_thanh" : "dang_san_xuat");
            String hd = String.format("26WOO%03d", g);
            list.add(row(g, g * 10L + 1, hd, "WOOLWORTHS " + g, "RPD", "TBS", "10x1kg", "31/40", "VBBTH0" + g, "Thùng carton 10kg #" + g, "Cái", tt));
            list.add(row(g, g * 10L + 2, hd, "WOOLWORTHS " + g, "RPD", "TBS", "10x1kg", "31/40", "VBBPE0" + g, "Bọc PE 1kg #" + g, "Kg", tt));
            list.add(row(g, g * 10L + 3, hd, "WOOLWORTHS " + g, "RPD", "TBS", "10x1kg", "31/40", "VBBTU0" + g, "Túi PA #" + g, "Cái", tt));
        }
        return list;
    }

    private static TheoDoiBaoBiFull row(long idDh, long idVt, String hd, String kh, String tenHang, String hieu, String qc, String size, String maVt, String tenVt, String dvt, String tt) {
        TheoDoiBaoBiFull r = new TheoDoiBaoBiFull();
        r.setIdDonHang(idDh);
        r.setIdVatTu(idVt);
        r.setHopDong(hd);
        r.setKhachHang(kh);
        r.setTenHang(tenHang);
        r.setHieuBaoBi(hieu);
        r.setQuiCach(qc);
        r.setSize(size);
        r.setMaVatTu(maVt);
        r.setTenVatTu(tenVt);
        r.setDvt(dvt);
        r.setTrangThai(tt);
        r.setSoLuongTheoDinhMuc(BigDecimal.valueOf(100));
        r.setApsx(BigDecimal.valueOf(500));
        r.setSoLuongLanhTheoHd(BigDecimal.valueOf(1000));
        r.setTonKhoVatTu(BigDecimal.valueOf(250));
        return r;
    }

    private static void runOnFxAndWait(Runnable r) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> err = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                err.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(20, TimeUnit.SECONDS), "FX task timed out");
        if (err.get() != null) {
            if (err.get() instanceof AssertionError ae) {
                throw ae;
            }
            throw new RuntimeException(err.get());
        }
    }
}
