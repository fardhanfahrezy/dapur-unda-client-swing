package com.posbakery.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class PaginationBar extends JPanel {
    private final JLabel infoLabel = new JLabel("Page 1 of 1");
    private final JButton prevBtn = new JButton("<<");
    private final JButton nextBtn = new JButton(">>");
    private final JLabel currentBtn = new JLabel(" 1 ");
    private int currentPage = 1;
    private int totalPages = 1;

    public PaginationBar(IntConsumer onPageChange) {
        super(new BorderLayout());
        setBackground(ThemePalette.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));

        infoLabel.setFont(ThemePalette.FONT_SUBTITLE);
        infoLabel.setForeground(ThemePalette.TEXT_SECONDARY);
        add(infoLabel, BorderLayout.WEST);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        nav.setOpaque(false);

        currentBtn.setOpaque(true);
        currentBtn.setBackground(ThemePalette.ACCENT_ORANGE);
        currentBtn.setForeground(Color.WHITE);
        currentBtn.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        prevBtn.setPreferredSize(new java.awt.Dimension(52, 42));
        prevBtn.setToolTipText("Halaman sebelumnya");
        nextBtn.setPreferredSize(new java.awt.Dimension(52, 42));
        nextBtn.setToolTipText("Halaman berikutnya");

        nav.add(prevBtn);
        nav.add(currentBtn);
        nav.add(nextBtn);
        add(nav, BorderLayout.EAST);

        prevBtn.addActionListener(e -> {
            if (currentPage > 1) {
                onPageChange.accept(currentPage - 1);
            }
        });
        nextBtn.addActionListener(e -> {
            if (currentPage < totalPages) {
                onPageChange.accept(currentPage + 1);
            }
        });
    }

    public void update(int page, int totalPages, int totalItems) {
        this.currentPage = Math.max(1, page);
        this.totalPages = Math.max(1, totalPages);
        infoLabel.setText("Page " + this.currentPage + " of " + this.totalPages + " (" + totalItems + " items)");
        currentBtn.setText(" " + this.currentPage + " ");
        prevBtn.setEnabled(this.currentPage > 1);
        nextBtn.setEnabled(this.currentPage < this.totalPages);
    }
}
