package com.posbakery.component;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class Sidebar extends JPanel {
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Consumer<String> onNavigate;

    public Sidebar(Consumer<String> onNavigate) {
        this.onNavigate = onNavigate;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(ThemePalette.BG_CARD);
        setPreferredSize(new Dimension(220, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, ThemePalette.BORDER),
                BorderFactory.createEmptyBorder(16, 12, 16, 12)
        ));

        JLabel brand = new JLabel("POS Bakery");
        brand.setFont(ThemePalette.FONT_TITLE);
        brand.setForeground(ThemePalette.ACCENT_ORANGE);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(brand);
        add(Box.createVerticalStrut(18));
    }

    public void addItem(String key, String label, String iconName) {
        Icon icon = iconName == null ? null : IconUtil.svg(iconName, 16);
        JButton btn = new JButton(label, icon);
        btn.setIconTextGap(10);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btn.setPreferredSize(new Dimension(196, 46));
        btn.setFocusPainted(false);
        btn.setFont(ThemePalette.FONT_BODY);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        styleInactive(btn);

        btn.addActionListener(e -> {
            setActive(key);
            onNavigate.accept(key);
        });

        navButtons.put(key, btn);
        add(btn);
        add(Box.createVerticalStrut(6));
    }

    public void setActive(String activeKey) {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            if (entry.getKey().equals(activeKey)) {
                entry.getValue().setBackground(ThemePalette.ACCENT_ORANGE_SOFT);
                entry.getValue().setForeground(ThemePalette.ACCENT_ORANGE);
            } else {
                styleInactive(entry.getValue());
            }
        }
    }

    private void styleInactive(JButton btn) {
        btn.setBackground(Color.WHITE);
        btn.setForeground(ThemePalette.TEXT_PRIMARY);
    }
}
