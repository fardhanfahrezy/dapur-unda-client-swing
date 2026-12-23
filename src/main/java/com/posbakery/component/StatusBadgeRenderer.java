package com.posbakery.component;

import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class StatusBadgeRenderer implements TableCellRenderer {
    private final boolean stockMode;

    public StatusBadgeRenderer(boolean stockMode) {
        this.stockMode = stockMode;
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 6));
        cell.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        String text = value == null ? "" : String.valueOf(value);

        StatusBadge badge;
        if (stockMode) {
            if ("Out of stock".equalsIgnoreCase(text)) {
                badge = new StatusBadge(text, ThemePalette.DANGER_SOFT, ThemePalette.DANGER_RED);
            } else if ("Running low".equalsIgnoreCase(text)) {
                badge = new StatusBadge(text, ThemePalette.WARNING_SOFT, ThemePalette.WARNING_AMBER);
            } else {
                badge = new StatusBadge(text, ThemePalette.SUCCESS_SOFT, ThemePalette.SUCCESS_GREEN);
            }
        } else {
            badge = StatusBadge.forTransaction(text);
        }
        cell.add(badge);
        return cell;
    }
}
