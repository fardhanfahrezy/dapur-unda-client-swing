package com.posbakery.component;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class EmptyStatePanel extends JPanel {
    public EmptyStatePanel(String title, String subtitle) {
        super(new GridBagLayout());
        setBackground(ThemePalette.BG_CARD);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 12, 4, 12);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(ThemePalette.FONT_CARD_TITLE);
        titleLbl.setForeground(ThemePalette.TEXT_PRIMARY);
        gbc.gridy = 0;
        add(titleLbl, gbc);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(ThemePalette.FONT_SUBTITLE);
        subLbl.setForeground(ThemePalette.TEXT_SECONDARY);
        gbc.gridy = 1;
        add(subLbl, gbc);
    }
}
