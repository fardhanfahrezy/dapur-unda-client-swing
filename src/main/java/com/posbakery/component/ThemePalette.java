package com.posbakery.component;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public final class ThemePalette {
    public static final Color BG_CANVAS = new Color(0xFA, 0xFA, 0xFA);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BG_MUTED = new Color(0xF3, 0xF4, 0xF6);
    public static final Color BORDER = new Color(0xE7, 0xE7, 0xE7);
    public static final Color TEXT_PRIMARY = new Color(0x3D, 0x3D, 0x3D);
    public static final Color TEXT_SECONDARY = new Color(0x6D, 0x6D, 0x6D);

    public static final Color ACCENT_ORANGE = new Color(0xFE, 0x4E, 0x10);
    public static final Color ACCENT_ORANGE_HOVER = new Color(0xEF, 0x34, 0x08);
    public static final Color ACCENT_ORANGE_SOFT = new Color(0xFF, 0xF4, 0xED);
    public static final Color DANGER_RED = new Color(0xDC, 0x26, 0x26);
    public static final Color DANGER_SOFT = new Color(0xFE, 0xE2, 0xE2);
    public static final Color SUCCESS_GREEN = new Color(0x16, 0x65, 0x34);
    public static final Color SUCCESS_SOFT = new Color(0xDC, 0xFC, 0xE7);
    public static final Color WARNING_AMBER = new Color(0x85, 0x4D, 0x0E);
    public static final Color WARNING_SOFT = new Color(0xFE, 0xF9, 0xC3);

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 18);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_CARD_TITLE = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);

    private ThemePalette() {
    }

    public static DefaultTableModel nonEditableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(BG_CARD);
        table.setGridColor(BORDER);
        table.setSelectionBackground(ACCENT_ORANGE_SOFT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setRowHeight(44);
        table.getTableHeader().setFont(FONT_CARD_TITLE);
        table.getTableHeader().setBackground(BG_MUTED);
        table.getTableHeader().setForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
    }

    public static void styleCard(JPanel panel, int padV, int padH) {
        panel.setBackground(BG_CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(padV, padH, padV, padH)
        ));
    }
}
