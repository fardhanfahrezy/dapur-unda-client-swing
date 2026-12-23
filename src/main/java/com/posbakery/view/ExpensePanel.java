package com.posbakery.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.EmptyStatePanel;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.ExpenseController;
import com.posbakery.util.CurrencyFormatter;
import com.toedter.calendar.JDateChooser;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class ExpensePanel extends JPanel {
    private static final int PAGE_SIZE = 15;
    private final ExpenseController controller;
    private final DefaultTableModel model = ThemePalette.nonEditableModel(
            "ID", "Tanggal", "Kategori", "Deskripsi", "Nominal");
    private final JTable table = new JTable(model);
    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = new JPanel(bodyCards);
    private final PaginationBar paginationBar;
    private final JButton addBtn = new JButton("Catat Pengeluaran");
    private final JButton reloadBtn = new JButton("Muat Ulang");
    private final List<JsonNode> allRows = new ArrayList<>();
    private final List<JsonNode> pageRows = new ArrayList<>();
    private String currentSearch = "";
    private int currentPage = 1;

    public ExpensePanel(ExpenseController controller) {
        super(new BorderLayout(0, 10));
        this.controller = controller;
        setBackground(ThemePalette.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        this.paginationBar = new PaginationBar(p -> {
            currentPage = p;
            renderPage();
        });

        JPanel hdr = new JPanel(new BorderLayout(0, 8));
        hdr.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel title = new JLabel("Pengeluaran Operasional");
        title.setFont(ThemePalette.FONT_TITLE);
        JLabel sub = new JLabel("Catat, ubah, dan hapus biaya operasional toko bakery");
        sub.setFont(ThemePalette.FONT_SUBTITLE);
        sub.setForeground(ThemePalette.TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);

        JPanel formCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        ThemePalette.styleCard(formCard, 8, 10);
        JTextField catField = new JTextField("Listrik", 10);
        JTextField descField = new JTextField("Biaya operasional", 14);
        JTextField amountField = new JTextField("100000", 8);
        JDateChooser dateChooser = new JDateChooser(new Date());
        dateChooser.setDateFormatString("yyyy-MM-dd");
        dateChooser.setPreferredSize(new Dimension(125, 42));
        catField.setPreferredSize(new Dimension(105, 42));
        descField.setPreferredSize(new Dimension(150, 42));
        amountField.setPreferredSize(new Dimension(95, 42));

        addBtn.setBackground(ThemePalette.ACCENT_ORANGE);
        addBtn.setForeground(Color.WHITE);
        addBtn.setPreferredSize(new Dimension(150, 42));
        addBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        JButton editBtn = new JButton("Edit");
        editBtn.setPreferredSize(new Dimension(75, 42));
        JButton deleteBtn = new JButton("Hapus");
        deleteBtn.setPreferredSize(new Dimension(85, 42));
        reloadBtn.setPreferredSize(new Dimension(105, 42));

        formCard.add(new JLabel("Kategori:"));
        formCard.add(catField);
        formCard.add(new JLabel("Deskripsi:"));
        formCard.add(descField);
        formCard.add(new JLabel("Nominal:"));
        formCard.add(amountField);
        formCard.add(new JLabel("Tanggal:"));
        formCard.add(dateChooser);
        formCard.add(addBtn);
        formCard.add(editBtn);
        formCard.add(deleteBtn);
        formCard.add(reloadBtn);

        hdr.add(titles, BorderLayout.NORTH);
        hdr.add(formCard, BorderLayout.CENTER);

        ThemePalette.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));
        body.add(scroll, "TABLE");
        body.add(new EmptyStatePanel("Belum Ada Pengeluaran", "Catat pengeluaran baru atau ubah kata kunci pencarian"), "EMPTY");

        add(hdr, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(paginationBar, BorderLayout.SOUTH);

        reloadBtn.addActionListener(e -> refresh());
        editBtn.addActionListener(e -> editSelected());
        deleteBtn.addActionListener(e -> deleteSelected());
        addBtn.addActionListener(e -> {
            if (dateChooser.getDate() == null) {
                JOptionPane.showMessageDialog(this, "Tanggal harus dipilih.");
                return;
            }
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                String dateStr = new SimpleDateFormat("yyyy-MM-dd").format(dateChooser.getDate());
                addBtn.setEnabled(false);
                controller.createExpense(catField.getText().trim(), descField.getText().trim(), amount, dateStr, msg -> {
                    addBtn.setEnabled(true);
                    JOptionPane.showMessageDialog(ExpensePanel.this, msg);
                    refresh();
                }, err -> {
                    addBtn.setEnabled(true);
                    JOptionPane.showMessageDialog(ExpensePanel.this, err, "Gagal", JOptionPane.ERROR_MESSAGE);
                });
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Nominal tidak valid.");
            }
        });

        refresh();
    }

    private void editSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= pageRows.size()) {
            JOptionPane.showMessageDialog(this, "Pilih pengeluaran terlebih dahulu.");
            return;
        }
        JsonNode n = pageRows.get(row);
        JTextField cat = new JTextField(n.path("expense_category").asText());
        JTextField desc = new JTextField(n.path("description").asText());
        JTextField amt = new JTextField(n.path("amount").asText());
        JTextField dt = new JTextField(n.path("expense_date").asText());

        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));
        form.add(new JLabel("Kategori:"));
        form.add(cat);
        form.add(new JLabel("Deskripsi:"));
        form.add(desc);
        form.add(new JLabel("Nominal:"));
        form.add(amt);
        form.add(new JLabel("Tanggal (YYYY-MM-DD):"));
        form.add(dt);

        if (JOptionPane.showConfirmDialog(this, form, "Edit Pengeluaran #" + n.path("id").asLong(), JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double amount = Double.parseDouble(amt.getText().trim());
            controller.updateExpense(n.path("id").asLong(), cat.getText().trim(), desc.getText().trim(), amount, dt.getText().trim(), msg -> {
                JOptionPane.showMessageDialog(this, msg);
                refresh();
            }, err -> JOptionPane.showMessageDialog(this, err, "Gagal", JOptionPane.ERROR_MESSAGE));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Nominal tidak valid.");
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= pageRows.size()) {
            JOptionPane.showMessageDialog(this, "Pilih pengeluaran terlebih dahulu.");
            return;
        }
        JsonNode n = pageRows.get(row);
        long id = n.path("id").asLong();
        if (JOptionPane.showConfirmDialog(this, "Hapus pengeluaran #" + id + "?", "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        controller.deleteExpense(id, msg -> {
            JOptionPane.showMessageDialog(this, msg);
            refresh();
        }, err -> JOptionPane.showMessageDialog(this, err, "Gagal", JOptionPane.ERROR_MESSAGE));
    }

    public void search(String query) {
        this.currentSearch = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        this.currentPage = 1;
        renderPage();
    }

    public void refresh() {
        reloadBtn.setEnabled(false);
        controller.loadExpenses(data -> {
            reloadBtn.setEnabled(true);
            allRows.clear();
            if (data != null && data.isArray()) {
                for (JsonNode n : data) {
                    allRows.add(n);
                }
            }
            currentPage = 1;
            renderPage();
        }, err -> {
            reloadBtn.setEnabled(true);
            JOptionPane.showMessageDialog(ExpensePanel.this, "Gagal memuat pengeluaran: " + err, "Error", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void renderPage() {
        List<JsonNode> filtered = new ArrayList<>();
        for (JsonNode n : allRows) {
            if (currentSearch.isEmpty()
                    || n.path("expense_category").asText("").toLowerCase(Locale.ROOT).contains(currentSearch)
                    || n.path("description").asText("").toLowerCase(Locale.ROOT).contains(currentSearch)
                    || n.path("expense_date").asText("").toLowerCase(Locale.ROOT).contains(currentSearch)) {
                filtered.add(n);
            }
        }
        int total = filtered.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / PAGE_SIZE));
        currentPage = Math.min(currentPage, totalPages);
        paginationBar.update(currentPage, totalPages, total);
        if (filtered.isEmpty()) {
            pageRows.clear();
            bodyCards.show(body, "EMPTY");
            return;
        }
        model.setRowCount(0);
        pageRows.clear();
        int start = (currentPage - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, total);
        for (int i = start; i < end; i++) {
            JsonNode n = filtered.get(i);
            pageRows.add(n);
            model.addRow(new Object[]{
                    n.path("id").asLong(),
                    n.path("expense_date").asText(),
                    n.path("expense_category").asText(),
                    n.path("description").asText(),
                    CurrencyFormatter.formatIdr(new BigDecimal(n.path("amount").asText("0")))
            });
        }
        bodyCards.show(body, "TABLE");
    }
}
