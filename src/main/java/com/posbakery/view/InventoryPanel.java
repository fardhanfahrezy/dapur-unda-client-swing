package com.posbakery.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.EmptyStatePanel;
import com.posbakery.component.IconUtil;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.ScrollableGridPanel;
import com.posbakery.component.StatusBadge;
import com.posbakery.component.StatusBadgeRenderer;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.InventoryController;
import com.posbakery.core.SessionManager;
import com.posbakery.model.Product;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.table.DefaultTableModel;

public class InventoryPanel extends JPanel {
    private static final class ProductOption {
        final long id;
        final String label;
        ProductOption(long id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label + " (#" + id + ")"; }
    }

    private final InventoryController controller;
    private final CardLayout viewCards = new CardLayout();
    private final JPanel body = new JPanel(viewCards);
    private final ScrollableGridPanel gridPanel = new ScrollableGridPanel(new GridLayout(0, 3, 12, 12));
    private final DefaultTableModel listModel = ThemePalette.nonEditableModel(
            "ID", "SKU", "Produk", "Stok Fisik", "Reservasi", "Tersedia", "Minimum", "Status");
    private final JTable table = new JTable(listModel);
    private final PaginationBar paginationBar;
    private final JTextField searchField = new JTextField(16);
    private final JButton searchBtn = new JButton("Cari");
    private final List<ProductOption> loadedOptions = new ArrayList<>();

    private boolean gridMode = true;
    private int currentPage = 1;

    public InventoryPanel(InventoryController controller) {
        super(new BorderLayout(0, 10));
        this.controller = controller;
        setBackground(ThemePalette.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        this.paginationBar = new PaginationBar(p -> {
            currentPage = p;
            refresh();
        });

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(paginationBar, BorderLayout.SOUTH);

        refresh();
    }

    private JPanel buildHeader() {
        JPanel top = new JPanel(new BorderLayout(10, 6));
        top.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel title = new JLabel("Supply & Inventory");
        title.setFont(ThemePalette.FONT_TITLE);
        JLabel sub = new JLabel("Daftar stok produk bakery yang tersedia");
        sub.setFont(ThemePalette.FONT_SUBTITLE);
        sub.setForeground(ThemePalette.TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Search...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, IconUtil.svg("search", 15));
        searchField.setPreferredSize(new Dimension(190, 42));
        searchBtn.setPreferredSize(new Dimension(76, 42));
        JButton gridBtn = new JButton("Grid");
        gridBtn.setPreferredSize(new Dimension(70, 42));
        JButton listBtn = new JButton("List");
        listBtn.setPreferredSize(new Dimension(70, 42));

        searchBtn.addActionListener(e -> { currentPage = 1; refresh(); });
        searchField.addActionListener(e -> { currentPage = 1; refresh(); });
        gridBtn.addActionListener(e -> { gridMode = true; viewCards.show(body, "GRID"); });
        listBtn.addActionListener(e -> { gridMode = false; viewCards.show(body, "LIST"); });

        actions.add(searchField);
        actions.add(searchBtn);
        actions.add(gridBtn);
        actions.add(listBtn);

        if (SessionManager.isAdmin()) {
            JButton historyBtn = new JButton("Riwayat Stok");
            historyBtn.setPreferredSize(new Dimension(125, 42));
            historyBtn.addActionListener(e -> openMovementsDialog());
            actions.add(historyBtn);

            JButton adjustBtn = new JButton("Sesuaikan Stok");
            adjustBtn.setBackground(ThemePalette.ACCENT_ORANGE);
            adjustBtn.setForeground(java.awt.Color.WHITE);
            adjustBtn.setPreferredSize(new Dimension(145, 42));
            adjustBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
            adjustBtn.addActionListener(e -> openAdjustDialog());
            actions.add(adjustBtn);
        }

        top.add(titles, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);
        return top;
    }

    private JPanel buildBody() {
        gridPanel.setOpaque(false);
        gridPanel.bindResponsiveColumns(260, 2, 4);
        JScrollPane gridScroll = new JScrollPane(gridPanel);
        gridScroll.setBorder(null);
        gridScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        gridScroll.getViewport().setBackground(ThemePalette.BG_CANVAS);

        ThemePalette.styleTable(table);
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer(true));
        JScrollPane listScroll = new JScrollPane(table);
        listScroll.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));

        body.add(gridScroll, "GRID");
        body.add(listScroll, "LIST");
        body.add(new EmptyStatePanel("Data Stok Kosong", "Belum ada produk sesuai filter"), "EMPTY");
        return body;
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
        String q = searchField.getText().trim();
        searchBtn.setEnabled(false);
        controller.loadOverview(q, currentPage, 16, data -> {
            searchBtn.setEnabled(true);
            JsonNode items = data.path("items");
            JsonNode pg = data.path("pagination");
            paginationBar.update(pg.path("page").asInt(1), pg.path("total_pages").asInt(1), pg.path("total").asInt(0));

            if (!items.isArray() || items.isEmpty()) {
                viewCards.show(body, "EMPTY");
                return;
            }

            gridPanel.removeAll();
            listModel.setRowCount(0);
            loadedOptions.clear();
            for (JsonNode n : items) {
                long pid = n.path("id").asLong();
                String pname = n.path("name").asText();
                loadedOptions.add(new ProductOption(pid, pname));

                int available = n.path("available_stock").asInt();
                int min = n.path("minimum_stock").asInt();
                String statusText = available <= 0 ? "Out of stock" : (available <= min ? "Running low" : "Stock is safe");

                listModel.addRow(new Object[]{
                        pid,
                        n.path("sku").asText(),
                        pname,
                        n.path("stock_on_hand").asInt(),
                        n.path("reserved_stock").asInt(),
                        available,
                        min,
                        statusText
                });

                Product p = new Product();
                p.setName(pname);
                p.setPhotoPath(n.path("photo_path").asText(null));
                JPanel card = new JPanel(new BorderLayout(0, 6));
                card.setBackground(ThemePalette.BG_CARD);
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ThemePalette.BORDER),
                        BorderFactory.createEmptyBorder(10, 10, 10, 10)
                ));
                card.add(SalesPanel.buildThumbnailLabel(p, 0, 80), BorderLayout.NORTH);
                JLabel nameLbl = new JLabel(pname);
                nameLbl.setFont(ThemePalette.FONT_CARD_TITLE);
                JPanel foot = new JPanel(new BorderLayout());
                foot.setOpaque(false);
                foot.add(new JLabel("Stok: " + available), BorderLayout.WEST);
                foot.add(StatusBadge.forStock(available, min), BorderLayout.EAST);
                card.add(nameLbl, BorderLayout.CENTER);
                card.add(foot, BorderLayout.SOUTH);
                gridPanel.add(card);
            }
            gridPanel.revalidate();
            gridPanel.repaint();
            viewCards.show(body, gridMode ? "GRID" : "LIST");
        }, err -> {
            searchBtn.setEnabled(true);
            if (silentErrorHandler != null) {
                silentErrorHandler.accept(err);
            } else {
                JOptionPane.showMessageDialog(InventoryPanel.this, "Gagal memuat stok: " + err, "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void openMovementsDialog() {
        controller.loadMovements(100, data -> {
            DefaultTableModel mvModel = ThemePalette.nonEditableModel(
                    "ID", "Waktu", "Produk", "Tipe", "Delta", "Pelaksana", "Catatan");
            if (data != null && data.isArray()) {
                for (JsonNode n : data) {
                    mvModel.addRow(new Object[]{
                            n.path("id").asLong(),
                            n.path("created_at").asText(),
                            n.path("product_name").asText(),
                            n.path("movement_type").asText(),
                            n.path("quantity_delta").asInt(),
                            n.path("username").asText(),
                            n.path("notes").asText("-")
                    });
                }
            }
            JTable mvTable = new JTable(mvModel);
            ThemePalette.styleTable(mvTable);
            JScrollPane scroll = new JScrollPane(mvTable);
            scroll.setPreferredSize(new Dimension(760, 400));
            JOptionPane.showMessageDialog(this, scroll, "Riwayat Pergerakan Stok (100 Terbaru)", JOptionPane.PLAIN_MESSAGE);
        }, err -> JOptionPane.showMessageDialog(this, "Gagal memuat riwayat stok: " + err, "Error", JOptionPane.ERROR_MESSAGE));
    }

    private void openAdjustDialog() {
        if (loadedOptions.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Belum ada data produk untuk disesuaikan.");
            return;
        }
        JComboBox<ProductOption> prodBox = new JComboBox<>(loadedOptions.toArray(new ProductOption[0]));
        int selectedRow = table.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < loadedOptions.size()) {
            prodBox.setSelectedIndex(selectedRow);
        }
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"RESTOCK", "ADJUSTMENT_IN", "ADJUSTMENT_OUT"});
        JTextField deltaField = new JTextField("10");
        JTextField notesField = new JTextField("Penyesuaian dari Desktop Swing");

        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));
        form.add(new JLabel("Produk:"));
        form.add(prodBox);
        form.add(new JLabel("Tipe:"));
        form.add(typeBox);
        form.add(new JLabel("Delta Stok (+ masuk, - keluar):"));
        form.add(deltaField);
        form.add(new JLabel("Catatan:"));
        form.add(notesField);

        if (JOptionPane.showConfirmDialog(this, form, "Penyesuaian Stok", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            ProductOption chosen = (ProductOption) prodBox.getSelectedItem();
            long pid = chosen.id;
            int delta = Integer.parseInt(deltaField.getText().trim());
            String type = String.valueOf(typeBox.getSelectedItem());
            controller.adjustStock(pid, type, delta, notesField.getText().trim(), msg -> {
                JOptionPane.showMessageDialog(InventoryPanel.this, msg);
                refresh();
            }, err -> JOptionPane.showMessageDialog(InventoryPanel.this, err, "Gagal", JOptionPane.ERROR_MESSAGE));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Input angka tidak valid.");
        }
    }
}
