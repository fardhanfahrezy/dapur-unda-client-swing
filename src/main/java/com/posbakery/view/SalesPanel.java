package com.posbakery.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.EmptyStatePanel;
import com.posbakery.component.IconUtil;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.ScrollableGridPanel;
import com.posbakery.component.StatusBadge;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.ProductController;
import com.posbakery.controller.SalesController;
import com.posbakery.model.Category;
import com.posbakery.model.Product;
import com.posbakery.model.Transaction;
import com.posbakery.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import net.miginfocom.swing.MigLayout;

public class SalesPanel extends JPanel {
    private static final class CartItem {
        final Product product;
        int quantity;
        CartItem(Product p, int q) { this.product = p; this.quantity = q; }
    }

    private final ProductController productController;
    private final SalesController salesController;
    private final Runnable onCompleted;

    private final JPanel orderStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
    private final JPanel categoryStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
    private final ScrollableGridPanel menuGrid = new ScrollableGridPanel(new GridLayout(0, 3, 12, 12));
    private final PaginationBar paginationBar;

    private final CardLayout cartCardLayout = new CardLayout();
    private final JPanel cartBody = new JPanel(cartCardLayout);
    private final JPanel cartItemsList = new JPanel();
    private final JTextField notesField = new JTextField();
    private final JLabel subTotalVal = new JLabel("Rp 0");
    private final JLabel totalVal = new JLabel("Rp 0");
    private final JTextField cashPaidField = new JTextField();
    private final JLabel changeVal = new JLabel("Rp 0");
    private final JPanel cashInputRow = new JPanel(new BorderLayout(6, 4));
    private final JButton cashMethodBtn = new JButton("Tunai (Cash)", IconUtil.svg("cash", 16));
    private final JButton qrisMethodBtn = new JButton("QRIS", IconUtil.svg("qris", 16));
    private final JButton placeOrderBtn = new JButton("Place Order");
    private final JLabel orderStatusLabel = new JLabel(" ");

    private final CardLayout rightFooterCards = new CardLayout();
    private final JPanel rightFooterWrap = new JPanel(rightFooterCards);
    private final JLabel qrImageLabel = new JLabel("Memuat QRIS...", SwingConstants.CENTER);
    private final JLabel qrStatusLabel = new JLabel("Scan QRIS lalu tunggu verifikasi otomatis", SwingConstants.CENTER);
    private final JLabel resultTitleLabel = new JLabel("Payment Success", SwingConstants.CENTER);
    private final JLabel resultMsgLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel resultIconLabel = new JLabel("✓", SwingConstants.CENTER);
    private final JButton printReceiptBtn = new JButton("Cetak Struk PDF");

    private static final Map<String, ImageIcon> THUMB_CACHE = new ConcurrentHashMap<>();
    private final Map<Long, CartItem> cart = new LinkedHashMap<>();
    private Long selectedCategoryId = null;
    private String currentSearch = "";
    private int currentPage = 1;
    private boolean isQrisMode = false;
    private long lastCompletedTxId = -1;
    private Long pendingCashTxId = null;
    private String pendingCashIdemKey = null;
    private SwingWorker<SalesController.CheckoutResult, ImageIcon> activeQrisWorker;

    public SalesPanel(ProductController productController, SalesController salesController, Runnable onCompleted) {
        super(new BorderLayout(12, 0));
        this.productController = productController;
        this.salesController = salesController;
        this.onCompleted = onCompleted;
        setBackground(ThemePalette.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        this.paginationBar = new PaginationBar(page -> {
            currentPage = page;
            refreshProducts();
        });

        add(buildLeftMenuArea(), BorderLayout.CENTER);
        add(buildRightOrderPanel(), BorderLayout.EAST);

        loadCategories();
        refreshProducts();
        refreshRecentOrders();
        renderCart();
    }

    public void search(String query) {
        this.currentSearch = query == null ? "" : query;
        this.currentPage = 1;
        refreshProducts();
    }

    public void refreshProducts() {
        productController.loadProducts(currentSearch, selectedCategoryId, true, currentPage, 15, result -> {
            renderMenuGrid(result.items());
            paginationBar.update(result.page(), result.totalPages(), result.total());
        }, err -> orderStatusLabel.setText("Gagal memuat menu: " + err));
    }

    public void refreshRecentOrders() {
        salesController.loadTransactions("", 1, 6, result -> {
            orderStrip.removeAll();
            for (Transaction tx : result.items()) {
                JPanel card = new JPanel(new MigLayout("insets 8 10 8 10, fillx", "[grow][]", "[]2[]4[]"));
                card.setBackground(ThemePalette.BG_CARD);
                card.setPreferredSize(new Dimension(175, 76));
                card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                boolean isPending = "PENDING".equalsIgnoreCase(tx.getStatus());
                card.setToolTipText(isPending
                        ? "Klik untuk cek ulang status QRIS " + tx.getInvoiceNumber()
                        : "Klik untuk cetak struk PDF " + tx.getInvoiceNumber());
                card.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
                card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));

                JLabel inv = new JLabel(tx.getInvoiceNumber());
                inv.setFont(ThemePalette.FONT_SMALL);
                inv.setForeground(ThemePalette.TEXT_PRIMARY);
                JLabel amt = new JLabel(CurrencyFormatter.formatIdr(tx.getTotalAmount()));
                amt.setFont(ThemePalette.FONT_CARD_TITLE);

                card.add(inv, "growx, wrap");
                card.add(amt, "growx, wrap");
                card.add(StatusBadge.forTransaction(tx.getStatus()), "left");
                card.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (isPending) {
                            salesController.recheckQrisStatus(tx.getId(), msg -> {
                                setStatusMessage(msg, false);
                                refreshRecentOrders();
                                onCompleted.run();
                            }, err -> setStatusMessage("Gagal cek status QRIS: " + err, true));
                        } else {
                            downloadAndOpenReceipt(tx.getId(), tx.getInvoiceNumber());
                        }
                    }
                });
                orderStrip.add(card);
            }
            orderStrip.revalidate();
            orderStrip.repaint();
        }, err -> setStatusMessage("Gagal memuat Order List: " + err, true));
    }

    private JPanel buildLeftMenuArea() {
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);

        JPanel topBars = new JPanel();
        topBars.setLayout(new BoxLayout(topBars, BoxLayout.Y_AXIS));
        topBars.setOpaque(false);

        JLabel orderHdr = new JLabel("Order List");
        orderHdr.setFont(ThemePalette.FONT_CARD_TITLE);
        orderHdr.setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 0));
        orderStrip.setOpaque(false);
        JScrollPane orderScroll = new JScrollPane(orderStrip);
        orderScroll.setBorder(null);
        orderScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        orderScroll.setPreferredSize(new Dimension(0, 92));
        orderScroll.getViewport().setOpaque(false);
        orderScroll.setOpaque(false);

        categoryStrip.setOpaque(false);
        JScrollPane catScroll = new JScrollPane(categoryStrip);
        catScroll.setBorder(null);
        catScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        catScroll.setPreferredSize(new Dimension(0, 48));
        catScroll.getViewport().setOpaque(false);
        catScroll.setOpaque(false);

        topBars.add(orderHdr);
        topBars.add(orderScroll);
        topBars.add(catScroll);

        menuGrid.setOpaque(false);
        menuGrid.bindResponsiveColumns(210, 2, 4);
        JScrollPane gridScroll = new JScrollPane(menuGrid);
        gridScroll.setBorder(null);
        gridScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        gridScroll.getViewport().setBackground(ThemePalette.BG_CANVAS);
        gridScroll.getVerticalScrollBar().setUnitIncrement(16);

        left.add(topBars, BorderLayout.NORTH);
        left.add(gridScroll, BorderLayout.CENTER);
        left.add(paginationBar, BorderLayout.SOUTH);
        return left;
    }

    private JPanel buildRightOrderPanel() {
        JPanel right = new JPanel(new MigLayout("fill, insets 14", "[grow]", "[][grow][]"));
        right.setPreferredSize(new Dimension(350, 0));
        right.setBackground(ThemePalette.BG_CARD);
        right.putClientProperty(FlatClientProperties.STYLE, "arc: 14");
        right.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Order Summary");
        title.setFont(ThemePalette.FONT_TITLE);
        JButton clearBtn = new JButton("Kosongkan");
        clearBtn.setPreferredSize(new Dimension(110, 42));
        clearBtn.setToolTipText("Kosongkan seluruh item di keranjang");
        clearBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        clearBtn.addActionListener(e -> {
            if (!cart.isEmpty() && JOptionPane.showConfirmDialog(
                    this, "Kosongkan seluruh item di keranjang?", "Konfirmasi",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            cart.clear();
            clearPendingCash();
            notesField.setText("");
            rightFooterCards.show(rightFooterWrap, "FORM");
            renderCart();
        });
        header.add(title, BorderLayout.WEST);
        header.add(clearBtn, BorderLayout.EAST);

        cartItemsList.setLayout(new BoxLayout(cartItemsList, BoxLayout.Y_AXIS));
        cartItemsList.setBackground(ThemePalette.BG_CARD);
        JScrollPane cartScroll = new JScrollPane(cartItemsList);
        cartScroll.setBorder(null);

        cartBody.add(new EmptyStatePanel("No Item Selected", "Klik kartu produk untuk menambah ke keranjang"), "EMPTY");
        cartBody.add(cartScroll, "ITEMS");

        // Form footer
        JPanel footer = new JPanel(new MigLayout("fillx, insets 8 0 0 0", "[grow]", "[]6[]4[]6[]4[]6[]6[]6[]4[]"));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER));

        notesField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Catatan transaksi (opsional)...");
        footer.add(notesField, "growx, wrap");
        footer.add(rowPair("Sub Total", subTotalVal), "growx, wrap");
        footer.add(rowPair("Total", totalVal), "growx, wrap");

        JLabel pmLabel = new JLabel("Payment Method");
        pmLabel.setFont(ThemePalette.FONT_CARD_TITLE);
        footer.add(pmLabel, "wrap");

        JPanel pmRow = new JPanel(new GridLayout(1, 2, 8, 0));
        pmRow.setOpaque(false);
        cashMethodBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        qrisMethodBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        cashMethodBtn.setPreferredSize(new Dimension(0, 46));
        qrisMethodBtn.setPreferredSize(new Dimension(0, 46));
        pmRow.add(cashMethodBtn);
        pmRow.add(qrisMethodBtn);
        footer.add(pmRow, "growx, wrap");

        cashPaidField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nominal tunai diterima");
        cashPaidField.setPreferredSize(new Dimension(0, 42));
        cashPaidField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateChange(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateChange(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateChange(); }
        });

        JPanel quickCash = new JPanel(new GridLayout(1, 4, 6, 0));
        quickCash.setOpaque(false);
        JButton exactBtn = quickCashBtn("Uang Pas", () -> cashPaidField.setText(currentTotal().stripTrailingZeros().toPlainString()));
        JButton k20Btn = quickCashBtn("20rb", () -> cashPaidField.setText("20000"));
        JButton k50Btn = quickCashBtn("50rb", () -> cashPaidField.setText("50000"));
        JButton k100Btn = quickCashBtn("100rb", () -> cashPaidField.setText("100000"));
        quickCash.add(exactBtn);
        quickCash.add(k20Btn);
        quickCash.add(k50Btn);
        quickCash.add(k100Btn);

        JPanel cashInputs = new JPanel(new GridLayout(2, 2, 6, 4));
        cashInputs.setOpaque(false);
        cashInputs.add(new JLabel("Tunai Diterima:"));
        cashInputs.add(cashPaidField);
        cashInputs.add(new JLabel("Kembalian:"));
        cashInputs.add(changeVal);

        cashInputRow.setOpaque(false);
        cashInputRow.add(quickCash, BorderLayout.NORTH);
        cashInputRow.add(cashInputs, BorderLayout.CENTER);
        footer.add(cashInputRow, "growx, wrap");

        placeOrderBtn.setBackground(ThemePalette.ACCENT_ORANGE);
        placeOrderBtn.setForeground(Color.WHITE);
        placeOrderBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        footer.add(placeOrderBtn, "growx, h 52!, wrap");

        orderStatusLabel.setFont(ThemePalette.FONT_SMALL);
        orderStatusLabel.setForeground(ThemePalette.TEXT_SECONDARY);
        footer.add(orderStatusLabel, "growx");

        // Inline Payment Result Card (Success / Failed)
        JPanel resultCard = new JPanel(new MigLayout("fillx, insets 16", "[grow]", "[]8[]4[]12[]6[]"));
        resultCard.setBackground(ThemePalette.BG_CARD);
        resultCard.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER));

        JPanel iconWrap = new JPanel(new GridBagLayout());
        iconWrap.setOpaque(false);
        resultIconLabel.setOpaque(true);
        resultIconLabel.setPreferredSize(new Dimension(52, 52));
        resultIconLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        resultIconLabel.setForeground(Color.WHITE);
        resultIconLabel.putClientProperty(FlatClientProperties.STYLE, "arc: 999");
        iconWrap.add(resultIconLabel);

        resultTitleLabel.setFont(ThemePalette.FONT_TITLE);
        resultMsgLabel.setFont(ThemePalette.FONT_SUBTITLE);
        resultMsgLabel.setForeground(ThemePalette.TEXT_SECONDARY);

        printReceiptBtn.setBackground(ThemePalette.BG_MUTED);
        printReceiptBtn.setForeground(ThemePalette.TEXT_PRIMARY);
        printReceiptBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        printReceiptBtn.addActionListener(e -> {
            if (lastCompletedTxId > 0) {
                downloadAndOpenReceipt(lastCompletedTxId, "TX-" + lastCompletedTxId);
            }
        });

        JButton resetBtn = new JButton("Pesanan Baru / Kembali");
        resetBtn.setBackground(ThemePalette.ACCENT_ORANGE);
        resetBtn.setForeground(Color.WHITE);
        resetBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        resetBtn.addActionListener(e -> rightFooterCards.show(rightFooterWrap, "FORM"));

        resultCard.add(iconWrap, "growx, wrap");
        resultCard.add(resultTitleLabel, "growx, wrap");
        resultCard.add(resultMsgLabel, "growx, wrap");
        resultCard.add(printReceiptBtn, "growx, h 44!, hidemode 3, wrap");
        resultCard.add(resetBtn, "growx, h 44!");

        // Inline QR Payment Card (Bottom-Right Cashier)
        JPanel qrCard = new JPanel(new MigLayout("fillx, insets 10", "[grow]", "[]6[]6[]"));
        qrCard.setBackground(ThemePalette.BG_CARD);
        qrCard.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER));

        JPanel qrHdr = new JPanel(new BorderLayout());
        qrHdr.setOpaque(false);
        JLabel qrTitle = new JLabel("QR Payment");
        qrTitle.setFont(ThemePalette.FONT_CARD_TITLE);
        JButton backFromQrBtn = new JButton("Kembali");
        backFromQrBtn.setPreferredSize(new Dimension(96, 42));
        backFromQrBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        backFromQrBtn.addActionListener(e -> {
            if (activeQrisWorker != null && !activeQrisWorker.isDone()) {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Pemantauan pembayaran QRIS masih aktif. Batalkan polling sekarang?",
                        "Konfirmasi Batal QRIS",
                        JOptionPane.YES_NO_OPTION);
                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }
                activeQrisWorker.cancel(true);
            }
            placeOrderBtn.setEnabled(true);
            setStatusMessage("Polling QRIS dibatalkan. Cek status di History jika pelanggan sudah scan.", false);
            rightFooterCards.show(rightFooterWrap, "FORM");
        });
        qrHdr.add(qrTitle, BorderLayout.WEST);
        qrHdr.add(backFromQrBtn, BorderLayout.EAST);

        qrImageLabel.setPreferredSize(new Dimension(200, 200));
        qrImageLabel.setOpaque(true);
        qrImageLabel.setBackground(Color.WHITE);
        qrImageLabel.setBorder(BorderFactory.createLineBorder(ThemePalette.ACCENT_ORANGE, 2));

        qrStatusLabel.setFont(ThemePalette.FONT_SMALL);
        qrStatusLabel.setForeground(ThemePalette.TEXT_SECONDARY);

        qrCard.add(qrHdr, "growx, wrap");
        qrCard.add(qrImageLabel, "center, wrap");
        qrCard.add(qrStatusLabel, "growx");

        rightFooterWrap.setOpaque(false);
        rightFooterWrap.add(footer, "FORM");
        rightFooterWrap.add(qrCard, "QRIS");
        rightFooterWrap.add(resultCard, "RESULT");

        cashMethodBtn.addActionListener(e -> setPaymentMode(false));
        qrisMethodBtn.addActionListener(e -> setPaymentMode(true));
        setPaymentMode(false);

        placeOrderBtn.addActionListener(e -> submitOrder());

        right.add(header, "growx, wrap");
        right.add(cartBody, "grow, wrap");
        right.add(rightFooterWrap, "growx");
        return right;
    }

    private JButton quickCashBtn(String label, Runnable action) {
        JButton b = new JButton(label);
        b.setFont(ThemePalette.FONT_SMALL);
        b.setPreferredSize(new Dimension(0, 42));
        b.setFocusPainted(false);
        b.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        b.addActionListener(e -> action.run());
        return b;
    }

    private void showInlineResult(boolean success, String title, String message) {
        resultIconLabel.setText(success ? "✓" : "✕");
        resultIconLabel.setBackground(success ? ThemePalette.SUCCESS_GREEN : ThemePalette.DANGER_RED);
        resultTitleLabel.setForeground(success ? ThemePalette.SUCCESS_GREEN : ThemePalette.DANGER_RED);
        resultTitleLabel.setText(title);
        String safeMsg = (message == null ? "" : message)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        resultMsgLabel.setText("<html><center>" + safeMsg + "</center></html>");
        printReceiptBtn.setVisible(success && lastCompletedTxId > 0);
        rightFooterCards.show(rightFooterWrap, "RESULT");
    }

    private void setStatusMessage(String message, boolean error) {
        orderStatusLabel.setText(message == null || message.isBlank() ? " " : message);
        orderStatusLabel.setForeground(error ? ThemePalette.DANGER_RED : ThemePalette.TEXT_SECONDARY);
    }

    private void downloadAndOpenReceipt(long txId, String label) {
        setStatusMessage("Mengunduh struk PDF " + label + "...", false);
        salesController.downloadReceiptPdf(txId, pdf -> {
            try {
                File temp = Files.createTempFile("struk_" + txId + "_", ".pdf").toFile();
                Files.write(temp.toPath(), pdf);
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(temp);
                }
                setStatusMessage("Struk PDF dibuka: " + temp.getName(), false);
            } catch (Exception ex) {
                setStatusMessage("Gagal membuka struk PDF: " + ex.getMessage(), true);
            }
        }, err -> setStatusMessage("Gagal mengunduh struk: " + err, true));
    }

    private JPanel rowPair(String label, JLabel valueLabel) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(ThemePalette.FONT_BODY);
        valueLabel.setFont(ThemePalette.FONT_CARD_TITLE);
        p.add(l, BorderLayout.WEST);
        p.add(valueLabel, BorderLayout.EAST);
        return p;
    }

    private void setPaymentMode(boolean qris) {
        this.isQrisMode = qris;
        cashInputRow.setVisible(!qris);
        cashMethodBtn.setBackground(qris ? Color.WHITE : ThemePalette.ACCENT_ORANGE_SOFT);
        qrisMethodBtn.setBackground(qris ? ThemePalette.ACCENT_ORANGE_SOFT : Color.WHITE);
        cashMethodBtn.setBorder(BorderFactory.createLineBorder(
                qris ? ThemePalette.BORDER : ThemePalette.ACCENT_ORANGE, qris ? 1 : 2));
        qrisMethodBtn.setBorder(BorderFactory.createLineBorder(
                qris ? ThemePalette.ACCENT_ORANGE : ThemePalette.BORDER, qris ? 2 : 1));
        revalidate();
    }

    private void loadCategories() {
        productController.loadCategories(categories -> {
            categoryStrip.removeAll();
            JButton allBtn = new JButton("All Menu");
            styleCategoryPill(allBtn, selectedCategoryId == null);
            allBtn.addActionListener(e -> {
                selectedCategoryId = null;
                currentPage = 1;
                loadCategories();
                refreshProducts();
            });
            categoryStrip.add(allBtn);

            for (Category c : categories) {
                JButton btn = new JButton(c.getName());
                styleCategoryPill(btn, selectedCategoryId != null && selectedCategoryId == c.getId());
                btn.addActionListener(e -> {
                    selectedCategoryId = c.getId();
                    currentPage = 1;
                    loadCategories();
                    refreshProducts();
                });
                categoryStrip.add(btn);
            }
            categoryStrip.revalidate();
            categoryStrip.repaint();
        }, err -> setStatusMessage("Gagal memuat kategori: " + err, true));
    }

    private void styleCategoryPill(JButton btn, boolean active) {
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 8, 42));
        btn.setBackground(active ? ThemePalette.ACCENT_ORANGE_SOFT : ThemePalette.BG_CARD);
        btn.setForeground(active ? ThemePalette.ACCENT_ORANGE : ThemePalette.TEXT_PRIMARY);
        btn.putClientProperty(
                FlatClientProperties.STYLE,
                "arc: 999; borderWidth: 1; borderColor: " + (active ? "#FE4E10" : "#E7E7E7")
        );
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
    }

    private void renderMenuGrid(List<Product> products) {
        menuGrid.removeAll();
        if (products.isEmpty()) {
            menuGrid.setLayout(new BorderLayout());
            menuGrid.add(new EmptyStatePanel("Produk Tidak Ditemukan", "Coba kata kunci atau kategori lain"), BorderLayout.CENTER);
        } else {
            menuGrid.setLayout(new GridLayout(0, menuGrid.computeColumns(3), 12, 12));
            for (Product p : products) {
                menuGrid.add(createProductCard(p));
            }
        }
        menuGrid.revalidate();
        menuGrid.repaint();
    }

    private JPanel createProductCard(Product p) {
        boolean canBuy = p.isActive() && p.getAvailableStock() > 0;
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(ThemePalette.BG_CARD);
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER, 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        if (canBuy) {
            card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        JLabel thumb = buildThumbnailLabel(p, 0, 92);
        JLabel nameLbl = new JLabel(p.getName());
        nameLbl.setFont(ThemePalette.FONT_CARD_TITLE);
        nameLbl.setForeground(canBuy ? ThemePalette.TEXT_PRIMARY : ThemePalette.TEXT_SECONDARY);

        JPanel meta = new JPanel(new BorderLayout(8, 0));
        meta.setOpaque(false);
        JLabel catLbl = new JLabel(p.getCategoryName() + " • Stok: " + p.getAvailableStock());
        catLbl.setFont(ThemePalette.FONT_SMALL);
        catLbl.setForeground(p.getAvailableStock() > 0 ? ThemePalette.TEXT_SECONDARY : ThemePalette.DANGER_RED);
        JLabel priceLbl = new JLabel(CurrencyFormatter.formatIdr(p.getSellingPrice()));
        priceLbl.setFont(ThemePalette.FONT_CARD_TITLE);
        priceLbl.setForeground(ThemePalette.ACCENT_ORANGE);

        meta.add(catLbl, BorderLayout.WEST);
        meta.add(priceLbl, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        south.add(nameLbl, BorderLayout.NORTH);
        south.add(meta, BorderLayout.CENTER);

        card.add(thumb, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);

        if (canBuy) {
            card.setFocusable(true);
            card.setToolTipText("Klik atau tekan Enter untuk tambah ke keranjang");
            Runnable pickAction = () -> {
                rightFooterCards.show(rightFooterWrap, "FORM");
                addToCart(p);
            };
            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    card.requestFocusInWindow();
                    pickAction.run();
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    setCardHighlighted(card, true);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (!card.isFocusOwner()) {
                        setCardHighlighted(card, false);
                    }
                }
            });
            card.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    setCardHighlighted(card, true);
                }

                @Override
                public void focusLost(FocusEvent e) {
                    setCardHighlighted(card, false);
                }
            });
            card.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
                        e.consume();
                        pickAction.run();
                    }
                }
            });
        }

        return card;
    }

    private void setCardHighlighted(JPanel card, boolean active) {
        if (active) {
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ThemePalette.ACCENT_ORANGE, 2),
                    BorderFactory.createEmptyBorder(9, 9, 9, 9)
            ));
        } else {
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ThemePalette.BORDER, 1),
                    BorderFactory.createEmptyBorder(10, 10, 10, 10)
            ));
        }
    }

    public static JLabel buildThumbnailLabel(Product p, int w, int h) {
        JLabel lbl = new JLabel("", SwingConstants.CENTER);
        lbl.setPreferredSize(new Dimension(w, h));
        lbl.setOpaque(true);
        lbl.setBackground(ThemePalette.BG_MUTED);
        String path = p.getPhotoPath();
        if (path != null && !path.isBlank()) {
            File file = new File(path);
            if (file.exists()) {
                String cacheKey = path + "@" + w + "x" + h + "@" + file.lastModified();
                ImageIcon cached = THUMB_CACHE.get(cacheKey);
                if (cached != null) {
                    lbl.setIcon(cached);
                    return lbl;
                }
                ImageIcon raw = new ImageIcon(file.getAbsolutePath());
                int srcW = raw.getIconWidth();
                int srcH = raw.getIconHeight();
                int boxW = w > 0 ? w : 160;
                ImageIcon scaled;
                if (srcW > 0 && srcH > 0) {
                    double scale = Math.min((double) boxW / srcW, (double) h / srcH);
                    int dstW = Math.max(1, (int) Math.round(srcW * scale));
                    int dstH = Math.max(1, (int) Math.round(srcH * scale));
                    scaled = new ImageIcon(raw.getImage().getScaledInstance(dstW, dstH, Image.SCALE_SMOOTH));
                } else {
                    scaled = raw;
                }
                THUMB_CACHE.put(cacheKey, scaled);
                lbl.setIcon(scaled);
                return lbl;
            }
        }
        String initials = p.getName() != null && p.getName().length() >= 2
                ? p.getName().substring(0, 2).toUpperCase()
                : "BK";
        lbl.setText(initials);
        lbl.setFont(ThemePalette.FONT_TITLE);
        lbl.setForeground(ThemePalette.ACCENT_ORANGE);
        return lbl;
    }

    private void addToCart(Product p) {
        CartItem existing = cart.get(p.getId());
        int nextQty = existing == null ? 1 : existing.quantity + 1;
        if (nextQty > p.getAvailableStock()) {
            setStatusMessage("Stok " + p.getName() + " tersisa " + p.getAvailableStock() + ".", true);
            return;
        }
        setStatusMessage(" ", false);
        cart.put(p.getId(), new CartItem(p, nextQty));
        clearPendingCash();
        renderCart();
    }

    private void clearPendingCash() {
        pendingCashTxId = null;
        pendingCashIdemKey = null;
    }

    private void renderCart() {
        cartItemsList.removeAll();
        if (cart.isEmpty()) {
            cartCardLayout.show(cartBody, "EMPTY");
            subTotalVal.setText("Rp 0");
            totalVal.setText("Rp 0");
            placeOrderBtn.setEnabled(false);
            updateChange();
            return;
        }

        cartCardLayout.show(cartBody, "ITEMS");
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart.values()) {
            BigDecimal line = item.product.getSellingPrice().multiply(BigDecimal.valueOf(item.quantity));
            total = total.add(line);

            JPanel row = new JPanel(new BorderLayout(6, 2));
            row.setBackground(ThemePalette.BG_CARD);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
            row.setBorder(BorderFactory.createEmptyBorder(6, 0, 8, 0));

            JLabel name = new JLabel(item.product.getName());
            name.setFont(ThemePalette.FONT_BODY);
            JLabel price = new JLabel(CurrencyFormatter.formatIdr(line));
            price.setFont(ThemePalette.FONT_SMALL);
            price.setForeground(ThemePalette.TEXT_SECONDARY);

            JPanel left = new JPanel(new GridLayout(2, 1));
            left.setOpaque(false);
            left.add(name);
            left.add(price);

            JPanel qtyBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            qtyBox.setOpaque(false);
            JButton minus = new JButton("-");
            minus.setPreferredSize(new Dimension(42, 42));
            minus.setToolTipText("Kurangi jumlah");
            JLabel qtyLbl = new JLabel(String.valueOf(item.quantity));
            qtyLbl.setFont(ThemePalette.FONT_CARD_TITLE);
            JButton plus = new JButton("+");
            plus.setPreferredSize(new Dimension(42, 42));
            plus.setToolTipText("Tambah jumlah");
            minus.addActionListener(e -> {
                if (item.quantity <= 1) {
                    cart.remove(item.product.getId());
                } else {
                    item.quantity--;
                }
                clearPendingCash();
                renderCart();
            });
            plus.addActionListener(e -> addToCart(item.product));
            qtyBox.add(minus);
            qtyBox.add(qtyLbl);
            qtyBox.add(plus);

            row.add(left, BorderLayout.CENTER);
            row.add(qtyBox, BorderLayout.EAST);
            cartItemsList.add(row);
        }

        String formatted = CurrencyFormatter.formatIdr(total);
        subTotalVal.setText(formatted);
        totalVal.setText(formatted);
        placeOrderBtn.setEnabled(true);
        updateChange();
        cartItemsList.revalidate();
        cartItemsList.repaint();
    }

    private BigDecimal currentTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart.values()) {
            total = total.add(item.product.getSellingPrice().multiply(BigDecimal.valueOf(item.quantity)));
        }
        return total;
    }

    private void updateChange() {
        try {
            String raw = cashPaidField.getText().trim();
            if (raw.isEmpty()) {
                changeVal.setText("Rp 0");
                changeVal.setForeground(ThemePalette.TEXT_PRIMARY);
                return;
            }
            BigDecimal paid = new BigDecimal(raw);
            BigDecimal change = paid.subtract(currentTotal());
            if (change.compareTo(BigDecimal.ZERO) < 0) {
                changeVal.setText("Kurang " + CurrencyFormatter.formatIdr(change.abs()));
                changeVal.setForeground(ThemePalette.DANGER_RED);
            } else {
                changeVal.setText(CurrencyFormatter.formatIdr(change));
                changeVal.setForeground(ThemePalette.SUCCESS_GREEN);
            }
        } catch (Exception e) {
            changeVal.setText("Nominal tidak valid");
            changeVal.setForeground(ThemePalette.DANGER_RED);
        }
    }

    private void submitOrder() {
        if (cart.isEmpty()) {
            return;
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (CartItem ci : cart.values()) {
            items.add(Map.of("product_id", ci.product.getId(), "quantity", ci.quantity));
        }

        String notes = notesField.getText();
        placeOrderBtn.setEnabled(false);
        if (!isQrisMode) {
            try {
                double cash = Double.parseDouble(cashPaidField.getText().trim());
                if (BigDecimal.valueOf(cash).compareTo(currentTotal()) < 0) {
                    placeOrderBtn.setEnabled(true);
                    lastCompletedTxId = -1;
                    showInlineResult(false, "Payment Failed", "Jumlah uang tunai kurang dari total transaksi.");
                    return;
                }
                if (pendingCashIdemKey == null) {
                    pendingCashIdemKey = UUID.randomUUID().toString();
                }
                setStatusMessage("Memproses pembayaran tunai...", false);
                salesController.checkoutCash(items, notes, cash, pendingCashTxId, pendingCashIdemKey,
                        txId -> pendingCashTxId = txId,
                        res -> {
                            placeOrderBtn.setEnabled(true);
                            setStatusMessage(" ", false);
                            lastCompletedTxId = res.transactionId();
                            cart.clear();
                            clearPendingCash();
                            notesField.setText("");
                            cashPaidField.setText("");
                            renderCart();
                            showInlineResult(true, "Payment Success", res.message());
                            refreshRecentOrders();
                            onCompleted.run();
                        }, err -> {
                            placeOrderBtn.setEnabled(true);
                            setStatusMessage(" ", false);
                            lastCompletedTxId = -1;
                            showInlineResult(false, "Payment Failed", err);
                        });
            } catch (NumberFormatException ex) {
                placeOrderBtn.setEnabled(true);
                lastCompletedTxId = -1;
                showInlineResult(false, "Payment Failed", "Nominal tunai tidak valid.");
            }
        } else {
            qrImageLabel.setIcon(null);
            qrImageLabel.setText("Membuat QRIS...");
            qrStatusLabel.setText("Menghubungi Midtrans...");
            rightFooterCards.show(rightFooterWrap, "QRIS");
            activeQrisWorker = salesController.checkoutQris(items, notes, icon -> {
                qrImageLabel.setText("");
                qrImageLabel.setIcon(icon);
                qrStatusLabel.setText("Scan QRIS • Menunggu pembayaran...");
            }, res -> {
                placeOrderBtn.setEnabled(true);
                setStatusMessage(" ", false);
                boolean ok = res.transactionId() > 0;
                lastCompletedTxId = ok ? res.transactionId() : -1;
                if (ok) {
                    cart.clear();
                    notesField.setText("");
                    renderCart();
                    refreshRecentOrders();
                    onCompleted.run();
                }
                showInlineResult(ok, ok ? "Payment Success" : "Payment Status", res.message());
            }, err -> {
                placeOrderBtn.setEnabled(true);
                setStatusMessage(" ", false);
                lastCompletedTxId = -1;
                showInlineResult(false, "Payment Failed", err);
            });
        }
    }
}
