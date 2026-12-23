package com.posbakery.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.EmptyStatePanel;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.UserController;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class UserPanel extends JPanel {
    private static final int PAGE_SIZE = 15;
    private final UserController controller;
    private final DefaultTableModel model = ThemePalette.nonEditableModel(
            "ID", "Nama", "Username", "Role", "Aktif");
    private final JTable table = new JTable(model);
    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = new JPanel(bodyCards);
    private final PaginationBar paginationBar;
    private final JButton createBtn = new JButton("Buat Akun");
    private final JButton reloadBtn = new JButton("Muat Ulang");
    private final List<JsonNode> allRows = new ArrayList<>();
    private final List<JsonNode> pageRows = new ArrayList<>();
    private String currentSearch = "";
    private int currentPage = 1;

    public UserPanel(UserController controller) {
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
        JLabel title = new JLabel("Manajemen Akun");
        title.setFont(ThemePalette.FONT_TITLE);
        JLabel sub = new JLabel("Buat, ubah, dan aktif/nonaktifkan akun Admin dan Kasir");
        sub.setFont(ThemePalette.FONT_SUBTITLE);
        sub.setForeground(ThemePalette.TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);

        JPanel formCard = new JPanel(new GridLayout(2, 1, 0, 6));
        ThemePalette.styleCard(formCard, 8, 10);

        JPanel inputRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        inputRow.setOpaque(false);
        JTextField nameField = new JTextField(12);
        JTextField userField = new JTextField(10);
        JPasswordField passField = new JPasswordField(10);
        JComboBox<String> roleBox = new JComboBox<>(new String[]{"CASHIER", "ADMIN"});
        nameField.setPreferredSize(new Dimension(150, 42));
        userField.setPreferredSize(new Dimension(130, 42));
        passField.setPreferredSize(new Dimension(130, 42));
        roleBox.setPreferredSize(new Dimension(115, 42));

        inputRow.add(new JLabel("Nama:"));
        inputRow.add(nameField);
        inputRow.add(new JLabel("Username:"));
        inputRow.add(userField);
        inputRow.add(new JLabel("Password:"));
        inputRow.add(passField);
        inputRow.add(new JLabel("Role:"));
        inputRow.add(roleBox);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        btnRow.setOpaque(false);
        createBtn.setBackground(ThemePalette.ACCENT_ORANGE);
        createBtn.setForeground(Color.WHITE);
        createBtn.setPreferredSize(new Dimension(125, 42));
        createBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        JButton editBtn = new JButton("Edit Akun");
        editBtn.setPreferredSize(new Dimension(105, 42));
        JButton toggleBtn = new JButton("Aktif / Nonaktif");
        toggleBtn.setPreferredSize(new Dimension(135, 42));
        reloadBtn.setPreferredSize(new Dimension(110, 42));

        btnRow.add(createBtn);
        btnRow.add(editBtn);
        btnRow.add(toggleBtn);
        btnRow.add(reloadBtn);

        formCard.add(inputRow);
        formCard.add(btnRow);

        hdr.add(titles, BorderLayout.NORTH);
        hdr.add(formCard, BorderLayout.CENTER);

        ThemePalette.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));
        body.add(scroll, "TABLE");
        body.add(new EmptyStatePanel("Belum Ada Akun", "Buat akun baru atau ubah kata kunci pencarian"), "EMPTY");

        add(hdr, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(paginationBar, BorderLayout.SOUTH);

        reloadBtn.addActionListener(e -> refresh());
        editBtn.addActionListener(e -> editSelected());
        toggleBtn.addActionListener(e -> toggleSelectedStatus());
        createBtn.addActionListener(e -> {
            int roleId = "ADMIN".equals(roleBox.getSelectedItem()) ? 1 : 2;
            createBtn.setEnabled(false);
            controller.createUser(roleId, nameField.getText().trim(), userField.getText().trim(), new String(passField.getPassword()), msg -> {
                createBtn.setEnabled(true);
                JOptionPane.showMessageDialog(UserPanel.this, msg);
                nameField.setText("");
                userField.setText("");
                passField.setText("");
                refresh();
            }, err -> {
                createBtn.setEnabled(true);
                JOptionPane.showMessageDialog(UserPanel.this, err, "Gagal", JOptionPane.ERROR_MESSAGE);
            });
        });

        refresh();
    }

    private void editSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= pageRows.size()) {
            JOptionPane.showMessageDialog(this, "Pilih akun terlebih dahulu.");
            return;
        }
        JsonNode n = pageRows.get(row);
        JTextField name = new JTextField(n.path("name").asText());
        JComboBox<String> role = new JComboBox<>(new String[]{"CASHIER", "ADMIN"});
        role.setSelectedItem(n.path("role").asText("CASHIER"));

        JPanel form = new JPanel(new GridLayout(2, 2, 6, 6));
        form.add(new JLabel("Nama:"));
        form.add(name);
        form.add(new JLabel("Role:"));
        form.add(role);

        if (JOptionPane.showConfirmDialog(this, form, "Edit Akun " + n.path("username").asText(), JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        int roleId = "ADMIN".equals(role.getSelectedItem()) ? 1 : 2;
        controller.updateUser(n.path("id").asLong(), roleId, name.getText().trim(), msg -> {
            JOptionPane.showMessageDialog(this, msg);
            refresh();
        }, err -> JOptionPane.showMessageDialog(this, err, "Gagal", JOptionPane.ERROR_MESSAGE));
    }

    private void toggleSelectedStatus() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= pageRows.size()) {
            JOptionPane.showMessageDialog(this, "Pilih akun terlebih dahulu.");
            return;
        }
        JsonNode n = pageRows.get(row);
        boolean nextActive = !n.path("is_active").asBoolean();
        String label = nextActive ? "mengaktifkan" : "menonaktifkan";
        if (JOptionPane.showConfirmDialog(this, "Yakin ingin " + label + " akun \"" + n.path("username").asText() + "\"?",
                "Konfirmasi Status Akun", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        controller.setUserStatus(n.path("id").asLong(), nextActive, msg -> {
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
        controller.loadUsers(data -> {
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
            JOptionPane.showMessageDialog(UserPanel.this, "Gagal memuat daftar akun: " + err, "Error", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void renderPage() {
        List<JsonNode> filtered = new ArrayList<>();
        for (JsonNode n : allRows) {
            if (currentSearch.isEmpty()
                    || n.path("name").asText("").toLowerCase(Locale.ROOT).contains(currentSearch)
                    || n.path("username").asText("").toLowerCase(Locale.ROOT).contains(currentSearch)
                    || n.path("role").asText("").toLowerCase(Locale.ROOT).contains(currentSearch)) {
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
                    n.path("name").asText(),
                    n.path("username").asText(),
                    n.path("role").asText(),
                    n.path("is_active").asBoolean() ? "Aktif" : "Nonaktif"
            });
        }
        bodyCards.show(body, "TABLE");
    }
}
