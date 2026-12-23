package com.posbakery.component;

import java.awt.GridLayout;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScrollableGridPanelTest {
    @Test
    void adjustsColumnsBetweenMinAndMaxOnResize() {
        GridLayout grid = new GridLayout(0, 3, 12, 12);
        ScrollableGridPanel panel = new ScrollableGridPanel(grid);
        panel.bindResponsiveColumns(210, 2, 4);

        ComponentEvent resize = new ComponentEvent(panel, ComponentEvent.COMPONENT_RESIZED);
        ComponentListener listener = panel.getComponentListeners()[0];

        panel.setSize(400, 300);
        listener.componentResized(resize);
        assertEquals(2, grid.getColumns());

        panel.setSize(650, 300);
        listener.componentResized(resize);
        assertEquals(3, grid.getColumns());

        panel.setSize(1000, 300);
        listener.componentResized(resize);
        assertEquals(4, grid.getColumns());
    }
}
