package com.posbakery.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.component.EmptyStatePanel;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.AuditController;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public class AuditLogPanel extends JPanel {
    private static final int PAGE_SIZE = 20;
    private final AuditController controller;
    private final DefaultTableModel model = ThemePalette.nonEditableModel(
            "ID", "User", "Aksi", "Entitas", "Entity ID", "Waktu");
    private final JTable table = new JTable(model);
    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = new JPanel(bodyCards);
    private final PaginationBar paginationBar;
    private final JButton reloadBtn = new JButton("Muat Audit Log");
    private final List<JsonNode> allRows = new ArrayList<>();
    private String currentSearch = "";
    private int currentPage = 1;

    public AuditLogPanel(AuditController controller) {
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
        JLabel title = new JLabel("Audit Log");
        title.setFont(ThemePalette.FONT_TITLE);
        JLabel sub = new JLabel("Riwayat aktivitas sistem dan perubahan data");
        sub.setFont(ThemePalette.FONT_SUBTITLE);
        sub.setForeground(ThemePalette.TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);

        reloadBtn.setPreferredSize(new Dimension(145, 42));
        top.add(titles, BorderLayout.WEST);
        top.add(reloadBtn, BorderLayout.EAST);

        ThemePalette.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));
        body.add(scroll, "TABLE");
        body.add(new EmptyStatePanel("Belum Ada Audit Log", "Catatan aktivitas sistem akan muncul di sini"), "EMPTY");

        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(paginationBar, BorderLayout.SOUTH);

        reloadBtn.addActionListener(e -> refresh());
        refresh();
    }

    public void search(String query) {
        this.currentSearch = query == null ? "" : query.trim();
        this.currentPage = 1;
        refresh();
    }

    public void refresh() {
        reloadBtn.setEnabled(false);
        int offset = (currentPage - 1) * PAGE_SIZE;
        controller.loadAuditLogs(PAGE_SIZE, offset, currentSearch, data -> {
            reloadBtn.setEnabled(true);
            allRows.clear();
            if (data != null && data.isArray()) {
                for (JsonNode n : data) {
                    allRows.add(n);
                }
            }
            renderPage();
        }, err -> {
            reloadBtn.setEnabled(true);
            JOptionPane.showMessageDialog(AuditLogPanel.this, "Gagal memuat audit log: " + err, "Error", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void renderPage() {
        boolean hasMore = allRows.size() == PAGE_SIZE;
        int totalPages = hasMore ? currentPage + 1 : currentPage;
        int totalApprox = ((currentPage - 1) * PAGE_SIZE) + allRows.size();
        paginationBar.update(currentPage, totalPages, totalApprox);
        if (allRows.isEmpty()) {
            bodyCards.show(body, "EMPTY");
            return;
        }
        model.setRowCount(0);
        for (JsonNode n : allRows) {
            model.addRow(new Object[]{
                    n.path("id").asLong(),
                    n.path("username").asText(),
                    n.path("action").asText(),
                    n.path("entity_type").asText(),
                    n.path("entity_id").asText(),
                    n.path("created_at").asText()
            });
        }
        bodyCards.show(body, "TABLE");
    }
}
