package com.posbakery.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.EmptyStatePanel;
import com.posbakery.component.IconUtil;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.StatusBadgeRenderer;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.SalesController;
import com.posbakery.core.PageResult;
import com.posbakery.model.Transaction;
import com.posbakery.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.nio.file.Files;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class TransactionPanel extends JPanel {
    private final SalesController controller;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel body = new JPanel(cardLayout);
    private final JTextField searchField = new JTextField(18);
    private final PaginationBar paginationBar;
    private final DefaultTableModel model = ThemePalette.nonEditableModel(
            "ID", "Invoice", "Kasir", "Tanggal", "Total", "Status");
    private final JTable table = new JTable(model);
    private final JButton searchBtn = new JButton("Cari");
    private final JButton recheckBtn = new JButton("Cek Status QRIS");
    private final JButton pdfBtn = new JButton("Unduh Struk PDF", IconUtil.svg("download", 15));
    private int currentPage = 1;

    public TransactionPanel(SalesController controller) {
        super(new BorderLayout(0, 10));
        this.controller = controller;
        setBackground(ThemePalette.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        this.paginationBar = new PaginationBar(p -> {
            currentPage = p;
            refresh();
        });

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel title = new JLabel("History");
        title.setFont(ThemePalette.FONT_TITLE);
        JLabel sub = new JLabel("Daftar riwayat transaksi penjualan");
        sub.setFont(ThemePalette.FONT_SUBTITLE);
        sub.setForeground(ThemePalette.TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari invoice / kasir...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, IconUtil.svg("search", 15));
        searchField.setPreferredSize(new Dimension(200, 42));
        searchBtn.setPreferredSize(new Dimension(80, 42));
        recheckBtn.setPreferredSize(new Dimension(145, 42));
        recheckBtn.setEnabled(false);
        pdfBtn.setBackground(ThemePalette.ACCENT_ORANGE);
        pdfBtn.setForeground(java.awt.Color.WHITE);
        pdfBtn.setPreferredSize(new Dimension(165, 42));
        pdfBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        actions.add(searchField);
        actions.add(searchBtn);
        actions.add(recheckBtn);
        actions.add(pdfBtn);

        top.add(titles, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);

        ThemePalette.styleTable(table);
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer(false));
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));
        body.add(tableScroll, "TABLE");
        body.add(new EmptyStatePanel("Belum Ada Transaksi", "Riwayat transaksi akan muncul di sini"), "EMPTY");

        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(paginationBar, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                boolean pending = row >= 0 && "PENDING".equalsIgnoreCase(String.valueOf(model.getValueAt(row, 5)));
                recheckBtn.setEnabled(pending);
            }
        });
        searchBtn.addActionListener(e -> { currentPage = 1; refresh(); });
        searchField.addActionListener(e -> { currentPage = 1; refresh(); });
        recheckBtn.addActionListener(e -> recheckSelectedQris());
        pdfBtn.addActionListener(e -> downloadSelectedPdf());
        refresh();
    }

    private void recheckSelectedQris() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi terlebih dahulu.");
            return;
        }
        long txId = Long.parseLong(String.valueOf(model.getValueAt(row, 0)));
        controller.recheckQrisStatus(txId, msg -> {
            JOptionPane.showMessageDialog(this, msg);
            refresh();
        }, err -> JOptionPane.showMessageDialog(this, err, "Gagal Cek Status", JOptionPane.ERROR_MESSAGE));
    }

    public void search(String query) {
        searchField.setText(query == null ? "" : query);
        currentPage = 1;
        refresh();
    }

    public void refresh() {
        refresh(null);
    }

    public void refresh(java.util.function.Consumer<String> silentErrorHandler) {
        searchBtn.setEnabled(false);
        controller.loadTransactions(searchField.getText().trim(), currentPage, 15, res -> {
            searchBtn.setEnabled(true);
            render(res);
        }, err -> {
            searchBtn.setEnabled(true);
            if (silentErrorHandler != null) {
                silentErrorHandler.accept(err);
            } else {
                JOptionPane.showMessageDialog(this, err, "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void downloadSelectedPdf() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi terlebih dahulu.");
            return;
        }
        long txId = Long.parseLong(String.valueOf(model.getValueAt(row, 0)));
        controller.downloadReceiptPdf(txId, bytes -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("struk-" + txId + ".pdf"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    Files.write(chooser.getSelectedFile().toPath(), bytes);
                    JOptionPane.showMessageDialog(this, "Struk PDF disimpan.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Simpan", JOptionPane.ERROR_MESSAGE);
                }
            }
        }, err -> JOptionPane.showMessageDialog(this, err, "Error PDF", JOptionPane.ERROR_MESSAGE));
    }

    private void render(PageResult<Transaction> result) {
        paginationBar.update(result.page(), result.totalPages(), result.total());
        if (result.items().isEmpty()) {
            cardLayout.show(body, "EMPTY");
            return;
        }
        model.setRowCount(0);
        for (Transaction tx : result.items()) {
            model.addRow(new Object[]{
                    tx.getId(),
                    tx.getInvoiceNumber(),
                    tx.getCashierName(),
                    tx.getTransactionDate(),
                    CurrencyFormatter.formatIdr(tx.getTotalAmount()),
                    tx.getStatus()
            });
        }
        cardLayout.show(body, "TABLE");
    }
}
