package com.posbakery.config;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import javax.swing.UIManager;

public final class ThemeConfig {
    private ThemeConfig() {
    }

    public static void setup() {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", new Color(0xFE, 0x4E, 0x10));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.rowHeight", 46);
        UIManager.put("TableHeader.height", 42);
        UIManager.put("ScrollBar.width", 16);
        UIManager.put("ScrollBar.thumbArc", 999);
    }
}
