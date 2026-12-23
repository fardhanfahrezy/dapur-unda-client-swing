package com.posbakery.component;

import java.awt.Color;
import javax.swing.BorderFactory;
import javax.swing.JLabel;

public class StatusBadge extends JLabel {
    public StatusBadge(String text, Color bg, Color fg) {
        super(text);
        setOpaque(true);
        setBackground(bg);
        setForeground(fg);
        setFont(ThemePalette.FONT_SMALL);
        setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
    }

    public static StatusBadge forStock(int available, int minimum) {
        if (available <= 0) {
            return new StatusBadge("Out of stock", ThemePalette.DANGER_SOFT, ThemePalette.DANGER_RED);
        }
        if (available <= minimum) {
            return new StatusBadge("Running low", ThemePalette.WARNING_SOFT, ThemePalette.WARNING_AMBER);
        }
        return new StatusBadge("Stock is safe", ThemePalette.SUCCESS_SOFT, ThemePalette.SUCCESS_GREEN);
    }

    public static StatusBadge forTransaction(String status) {
        if ("COMPLETED".equalsIgnoreCase(status) || "PAID".equalsIgnoreCase(status)) {
            return new StatusBadge(status, ThemePalette.SUCCESS_SOFT, ThemePalette.SUCCESS_GREEN);
        }
        if ("PENDING".equalsIgnoreCase(status)) {
            return new StatusBadge(status, ThemePalette.WARNING_SOFT, ThemePalette.WARNING_AMBER);
        }
        return new StatusBadge(status, ThemePalette.DANGER_SOFT, ThemePalette.DANGER_RED);
    }
}
