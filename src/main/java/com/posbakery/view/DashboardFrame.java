package com.posbakery.view;

import com.posbakery.api.ApiClient;
import com.posbakery.component.Header;
import com.posbakery.component.Sidebar;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.AuditController;
import com.posbakery.controller.AuthController;
import com.posbakery.controller.ExpenseController;
import com.posbakery.controller.InventoryController;
import com.posbakery.controller.ProductController;
import com.posbakery.controller.ReportController;
import com.posbakery.controller.SalesController;
import com.posbakery.controller.UserController;
import com.posbakery.core.SessionManager;
import com.posbakery.model.User;
import com.posbakery.realtime.RealtimeEventHandler;
import com.posbakery.realtime.WebSocketClient;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.WindowConstants;

public class DashboardFrame extends JFrame {
    private final JLabel realtimeStatusLabel = new JLabel("Realtime: Menghubungkan...");
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(contentLayout);
    private String activeKey = "CASHIER";
    private WebSocketClient wsClient;

    public DashboardFrame(ApiClient apiClient, User user) {
        super("POS Bakery - " + user.getName() + " (" + user.getRole() + ")");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1240, 760);
        setLocationRelativeTo(null);
        getContentPane().setBackground(ThemePalette.BG_CANVAS);

        AuthController authController = new AuthController(apiClient);
        ProductController productController = new ProductController(apiClient);
        InventoryController inventoryController = new InventoryController(apiClient);
        SalesController salesController = new SalesController(apiClient);
        ReportController reportController = new ReportController(apiClient);

        InventoryPanel inventoryPanel = new InventoryPanel(inventoryController);
        TransactionPanel transactionPanel = new TransactionPanel(salesController);
        final ProductPanel[] productRef = new ProductPanel[1];
        SalesPanel salesPanel = new SalesPanel(productController, salesController, () -> {
            if (productRef[0] != null) {
                productRef[0].refresh();
            }
            inventoryPanel.refresh();
            transactionPanel.refresh();
        });

        final Set<String> dirtyTabs = new HashSet<>();
        final ReportPanel[] reportRef = new ReportPanel[1];
        java.util.function.Consumer<String> bgErr = msg -> realtimeStatusLabel.setText("Sinkronisasi tertunda: " + msg);
        Runnable refreshActiveTab = () -> {
            dirtyTabs.remove(activeKey);
            switch (activeKey) {
                case "CASHIER" -> {
                    salesPanel.refreshProducts();
                    salesPanel.refreshRecentOrders();
                }
                case "PRODUCTS" -> {
                    if (productRef[0] != null) {
                        productRef[0].refresh(bgErr);
                    }
                }
                case "SUPPLY" -> inventoryPanel.refresh(bgErr);
                case "HISTORY" -> transactionPanel.refresh(bgErr);
                case "REPORT" -> {
                    if (reportRef[0] != null) {
                        reportRef[0].refresh();
                    }
                }
                default -> { }
            }
        };

        Sidebar sidebar = new Sidebar(key -> {
            activeKey = key;
            contentLayout.show(contentArea, key);
            if (dirtyTabs.contains(key)) {
                refreshActiveTab.run();
            }
        });
        sidebar.addItem("CASHIER", "Cashier (POS)", "cart");
        sidebar.addItem("SUPPLY", "Supply & Stok", "box");
        sidebar.addItem("HISTORY", "History", "history");

        contentArea.setBackground(ThemePalette.BG_CANVAS);
        contentArea.add(salesPanel, "CASHIER");
        contentArea.add(inventoryPanel, "SUPPLY");
        contentArea.add(transactionPanel, "HISTORY");

        ProductPanel productPanel = null;
        ReportPanel reportPanel = null;
        ExpensePanel expensePanel = null;
        UserPanel userPanel = null;
        AuditLogPanel auditLogPanel = null;
        if (SessionManager.isAdmin()) {
            productPanel = new ProductPanel(productController);
            productRef[0] = productPanel;
            reportPanel = new ReportPanel(reportController, salesController);
            reportRef[0] = reportPanel;
            expensePanel = new ExpensePanel(new ExpenseController(apiClient));
            userPanel = new UserPanel(new UserController(apiClient));
            auditLogPanel = new AuditLogPanel(new AuditController(apiClient));
            sidebar.addItem("PRODUCTS", "Master Produk", "box");
            sidebar.addItem("REPORT", "Report", "report");
            sidebar.addItem("EXPENSES", "Pengeluaran", "cash");
            sidebar.addItem("USERS", "Manajemen Akun", "sidebar");
            sidebar.addItem("AUDIT", "Audit Log", "history");

            contentArea.add(productPanel, "PRODUCTS");
            contentArea.add(reportPanel, "REPORT");
            contentArea.add(expensePanel, "EXPENSES");
            contentArea.add(userPanel, "USERS");
            contentArea.add(auditLogPanel, "AUDIT");
        }
        sidebar.setActive("CASHIER");

        final ProductPanel searchProductPanel = productPanel;
        final ReportPanel searchReportPanel = reportPanel;
        final ExpensePanel searchExpensePanel = expensePanel;
        final UserPanel searchUserPanel = userPanel;
        final AuditLogPanel searchAuditPanel = auditLogPanel;
        Header header = new Header(
                user.getName() + " (" + user.getRole() + ")",
                () -> {
                    sidebar.setVisible(!sidebar.isVisible());
                    revalidate();
                },
                query -> {
                    switch (activeKey) {
                        case "SUPPLY" -> inventoryPanel.search(query);
                        case "PRODUCTS" -> { if (searchProductPanel != null) searchProductPanel.search(query); }
                        case "HISTORY" -> transactionPanel.search(query);
                        case "REPORT" -> { if (searchReportPanel != null) searchReportPanel.search(query); }
                        case "EXPENSES" -> { if (searchExpensePanel != null) searchExpensePanel.search(query); }
                        case "USERS" -> { if (searchUserPanel != null) searchUserPanel.search(query); }
                        case "AUDIT" -> { if (searchAuditPanel != null) searchAuditPanel.search(query); }
                        default -> salesPanel.search(query);
                    }
                },
                () -> {
                    if (wsClient != null) {
                        wsClient.closeIntentionally();
                    }
                    authController.logout(() -> {
                        SessionManager.clear();
                        dispose();
                        new LoginFrame(apiClient, authController).setVisible(true);
                    });
                }
        );

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(ThemePalette.BG_CARD);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));
        realtimeStatusLabel.setFont(ThemePalette.FONT_SMALL);
        realtimeStatusLabel.setForeground(ThemePalette.TEXT_SECONDARY);
        footer.add(realtimeStatusLabel, BorderLayout.WEST);

        JPanel centerWrap = new JPanel(new BorderLayout());
        centerWrap.add(header, BorderLayout.NORTH);
        centerWrap.add(contentArea, BorderLayout.CENTER);
        centerWrap.add(footer, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);
        add(centerWrap, BorderLayout.CENTER);

        // Debounce event bursts and refresh only the visible tab to avoid query storms on LAN.
        Timer refreshTimer = new Timer(350, e -> refreshActiveTab.run());
        refreshTimer.setRepeats(false);

        final boolean[] connectedOnce = new boolean[1];
        RealtimeEventHandler eventHandler = new RealtimeEventHandler();
        eventHandler.addListener((eventType, payload) -> {
            if ("CONNECTED".equals(eventType)) {
                // Skip initial connect because panels already load data when constructed.
                if (!connectedOnce[0]) {
                    connectedOnce[0] = true;
                    return;
                }
                dirtyTabs.addAll(Set.of("CASHIER", "PRODUCTS", "SUPPLY", "HISTORY", "REPORT"));
                refreshTimer.restart();
            } else if ("STOCK_UPDATED".equals(eventType)
                    || "TRANSACTION_COMPLETED".equals(eventType)
                    || "SALE_CREATED".equals(eventType)
                    || "DASHBOARD_UPDATED".equals(eventType)
                    || "LOW_STOCK_ALERT".equals(eventType)) {
                dirtyTabs.addAll(Set.of("CASHIER", "PRODUCTS", "SUPPLY", "HISTORY", "REPORT"));
                refreshTimer.restart();
            }
        });

        String token = SessionManager.getToken();
        if (token != null) {
            wsClient = new WebSocketClient(token, eventHandler, realtimeStatusLabel::setText);
            wsClient.connect();
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                refreshTimer.stop();
                if (wsClient != null) {
                    wsClient.closeIntentionally();
                }
            }
        });
    }
}
