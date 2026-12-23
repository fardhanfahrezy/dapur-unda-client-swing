package com.posbakery.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.EmptyStatePanel;
import com.posbakery.component.IconUtil;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.ProductController;
import com.posbakery.core.PageResult;
import com.posbakery.core.SessionManager;
import com.posbakery.model.Category;
import com.posbakery.model.Product;
import com.posbakery.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class ProductPanel extends JPanel {
    private static final class CategoryOption {
        final long id;
        final String name;
        CategoryOption(long id, String name) { this.id = id; this.name = name; }
        @Override public String toString() { return name + " (#" + id + ")"; }
    }

    private final ProductController controller;
    private final JTextField searchField = new JTextField(18);
    private final JButton searchBtn = new JButton("Cari");
    private final PaginationBar paginationBar;
    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = new JPanel(bodyCards);
    private final DefaultTableModel tableModel = ThemePalette.nonEditableModel(
            "ID", "SKU", "Nama", "Kategori", "Harga Jual", "HPP", "Stok Tersedia", "Status");
    private final JTable table = new JTable(tableModel);
    private final List<Product> loadedProducts = new ArrayList<>();
    private final List<Category> cachedCategories = new ArrayList<>();
    private int currentPage = 1;

    public ProductPanel(ProductController controller) {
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
        JLabel title = new JLabel("Master Produk");
        title.setFont(ThemePalette.FONT_TITLE);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari SKU / nama...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, IconUtil.svg("search", 15));
        searchField.setPreferredSize(new Dimension(200, 42));
        searchBtn.setPreferredSize(new Dimension(80, 42));
        actions.add(searchField);
        actions.add(searchBtn);

        if (SessionManager.isAdmin()) {
            JButton catBtn = new JButton("Tambah Kategori");
            catBtn.setPreferredSize(new Dimension(140, 42));
            JButton addBtn = new JButton("Tambah Produk");
            addBtn.setBackground(ThemePalette.ACCENT_ORANGE);
            addBtn.setForeground(java.awt.Color.WHITE);
            addBtn.setPreferredSize(new Dimension(140, 42));
            addBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
            JButton editBtn = new JButton("Edit Produk");
            editBtn.setPreferredSize(new Dimension(120, 42));
            JButton deactivateBtn = new JButton("Nonaktifkan");
            deactivateBtn.setPreferredSize(new Dimension(120, 42));
            actions.add(catBtn);
            actions.add(addBtn);
            actions.add(editBtn);
            actions.add(deactivateBtn);
            catBtn.addActionListener(e -> openCategoryDialog());
            addBtn.addActionListener(e -> openProductDialog(null));
            editBtn.addActionListener(e -> editSelected());
            deactivateBtn.addActionListener(e -> deactivateSelected());
        }

        top.add(title, BorderLayout.WEST);
        top.add(actions, BorderLayout.EAST);

        ThemePalette.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));
        body.add(scroll, "TABLE");
        body.add(new EmptyStatePanel("Produk Kosong", "Belum ada produk sesuai kata kunci"), "EMPTY");

        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(paginationBar, BorderLayout.SOUTH);

        searchBtn.addActionListener(e -> { currentPage = 1; refresh(); });
        searchField.addActionListener(e -> { currentPage = 1; refresh(); });
        loadCategories();
        refresh();
    }

    private void loadCategories() {
        controller.loadCategories(cats -> {
            cachedCategories.clear();
            cachedCategories.addAll(cats);
        }, err -> {});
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
        controller.loadProducts(searchField.getText().trim(), null, currentPage, 20, res -> {
            searchBtn.setEnabled(true);
            renderProducts(res);
        }, err -> {
            searchBtn.setEnabled(true);
            if (silentErrorHandler != null) {
                silentErrorHandler.accept(err);
            } else {
                JOptionPane.showMessageDialog(this, err, "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void openCategoryDialog() {
        JTextField nameField = new JTextField(20);
        JTextField descField = new JTextField(20);
        JPanel form = new JPanel(new GridLayout(2, 2, 6, 6));
        form.add(new JLabel("Nama Kategori:"));
        form.add(nameField);
        form.add(new JLabel("Deskripsi (opsional):"));
        form.add(descField);
        if (JOptionPane.showConfirmDialog(this, form, "Tambah Kategori Produk", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama kategori wajib diisi.", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        controller.createCategory(name, descField.getText().trim(), cat -> {
            JOptionPane.showMessageDialog(this, "Kategori \"" + cat.getName() + "\" berhasil ditambahkan.");
            loadCategories();
        }, err -> JOptionPane.showMessageDialog(this, err, "Gagal", JOptionPane.ERROR_MESSAGE));
    }

    private void editSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= loadedProducts.size()) {
            JOptionPane.showMessageDialog(this, "Pilih produk terlebih dahulu.");
            return;
        }
        openProductDialog(loadedProducts.get(row));
    }

    private void openProductDialog(Product existing) {
        boolean isEdit = existing != null;
        JComboBox<CategoryOption> catBox = new JComboBox<>();
        for (Category c : cachedCategories) {
            CategoryOption opt = new CategoryOption(c.getId(), c.getName());
            catBox.addItem(opt);
            if (isEdit && c.getId() == existing.getCategoryId()) {
                catBox.setSelectedItem(opt);
            }
        }
        if (catBox.getItemCount() == 0) {
            catBox.addItem(new CategoryOption(isEdit ? existing.getCategoryId() : 1L, "Default"));
        }

        JTextField sku = new JTextField(isEdit ? existing.getSku() : "");
        JTextField name = new JTextField(isEdit ? existing.getName() : "");
        JTextField price = new JTextField(isEdit ? existing.getSellingPrice().stripTrailingZeros().toPlainString() : "15000");
        JTextField cost = new JTextField(isEdit ? existing.getCostPrice().stripTrailingZeros().toPlainString() : "8000");
        JTextField stock = new JTextField(isEdit ? String.valueOf(existing.getStockOnHand()) : "20");
        stock.setEnabled(!isEdit);
        JTextField minStock = new JTextField(isEdit ? String.valueOf(existing.getMinimumStock()) : "5");
        JTextField photoPath = new JTextField(isEdit && existing.getPhotoPath() != null ? existing.getPhotoPath() : "");
        JCheckBox activeCheck = new JCheckBox("Produk Aktif", !isEdit || existing.isActive());

        JPanel form = new JPanel(new GridLayout(9, 2, 6, 6));
        form.add(new JLabel("Kategori:"));
        form.add(catBox);
        form.add(new JLabel("SKU:"));
        form.add(sku);
        form.add(new JLabel("Nama Produk:"));
        form.add(name);
        form.add(new JLabel("Harga Jual:"));
        form.add(price);
        form.add(new JLabel("HPP (Cost Price):"));
        form.add(cost);
        form.add(new JLabel(isEdit ? "Stok Fisik (ubah di Supply & Stok):" : "Stok Fisik:"));
        form.add(stock);
        form.add(new JLabel("Stok Minimum:"));
        form.add(minStock);
        form.add(new JLabel("Photo Path (opsional):"));
        form.add(photoPath);
        form.add(new JLabel("Status:"));
        form.add(activeCheck);

        if (JOptionPane.showConfirmDialog(this, form, isEdit ? "Edit Produk" : "Tambah Produk Baru", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Product p = isEdit ? existing : new Product();
            CategoryOption selectedCat = (CategoryOption) catBox.getSelectedItem();
            p.setCategoryId(selectedCat == null ? 1L : selectedCat.id);
            p.setSku(sku.getText().trim());
            p.setName(name.getText().trim());
            p.setSellingPrice(new BigDecimal(price.getText().trim()));
            p.setCostPrice(new BigDecimal(cost.getText().trim()));
            p.setStockOnHand(Integer.parseInt(stock.getText().trim()));
            p.setMinimumStock(Integer.parseInt(minStock.getText().trim()));
            String pp = photoPath.getText().trim();
            p.setPhotoPath(pp.isEmpty() ? null : pp);
            p.setActive(activeCheck.isSelected());

            controller.saveProduct(p, saved -> {
                JOptionPane.showMessageDialog(this, "Produk " + saved.getName() + " tersimpan.");
                refresh();
            }, err -> JOptionPane.showMessageDialog(this, err, "Gagal Simpan", JOptionPane.ERROR_MESSAGE));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Format angka tidak valid.", "Validasi", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void deactivateSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih produk terlebih dahulu.");
            return;
        }
        long id = Long.parseLong(String.valueOf(tableModel.getValueAt(row, 0)));
        String prodName = String.valueOf(tableModel.getValueAt(row, 2));
        if (JOptionPane.showConfirmDialog(
                this,
                "Nonaktifkan produk \"" + prodName + "\" dari katalog kasir?",
                "Konfirmasi Nonaktifkan",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        controller.deactivateProduct(id, msg -> {
            JOptionPane.showMessageDialog(this, msg);
            refresh();
        }, err -> JOptionPane.showMessageDialog(this, err, "Gagal", JOptionPane.ERROR_MESSAGE));
    }

    private void renderProducts(PageResult<Product> result) {
        loadedProducts.clear();
        loadedProducts.addAll(result.items());
        paginationBar.update(result.page(), result.totalPages(), result.total());
        if (result.items().isEmpty()) {
            bodyCards.show(body, "EMPTY");
            return;
        }
        tableModel.setRowCount(0);
        for (Product p : result.items()) {
            tableModel.addRow(new Object[]{
                    p.getId(),
                    p.getSku(),
                    p.getName(),
                    p.getCategoryName(),
                    CurrencyFormatter.formatIdr(p.getSellingPrice()),
                    CurrencyFormatter.formatIdr(p.getCostPrice()),
                    p.getAvailableStock(),
                    p.isActive() ? "Aktif" : "Nonaktif"
            });
        }
        bodyCards.show(body, "TABLE");
    }
}
