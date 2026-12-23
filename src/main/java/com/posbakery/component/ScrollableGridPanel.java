package com.posbakery.component;

import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.JPanel;
import javax.swing.Scrollable;

public class ScrollableGridPanel extends JPanel implements Scrollable {
    private int minCardWidth;
    private int minCols;
    private int maxCols;

    public ScrollableGridPanel(LayoutManager layout) {
        super(layout);
    }

    /** Automatically adjusts GridLayout column count between minCols and maxCols when resized. */
    public void bindResponsiveColumns(int minCardWidth, int minCols, int maxCols) {
        this.minCardWidth = Math.max(1, minCardWidth);
        this.minCols = minCols;
        this.maxCols = maxCols;
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (!(getLayout() instanceof GridLayout grid)) {
                    return;
                }
                int width = getWidth();
                if (width <= 0) {
                    return;
                }
                int cols = computeColumns(grid.getColumns());
                if (grid.getColumns() != cols) {
                    grid.setColumns(cols);
                    revalidate();
                    repaint();
                }
            }
        });
    }

    public int computeColumns(int fallback) {
        int width = getWidth();
        if (minCardWidth <= 0 || width <= 0) {
            return fallback;
        }
        return Math.max(minCols, Math.min(maxCols, width / minCardWidth));
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 64;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
