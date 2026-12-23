package com.posbakery.component;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class Header extends JPanel {
    private final JTextField searchField = new JTextField(24);
    private final JLabel userLabel = new JLabel();

    public Header(
            String userDisplay,
            Runnable onToggleSidebar,
            Consumer<String> onGlobalSearch,
            Runnable onLogout) {
        super(new BorderLayout(12, 0));
        setBackground(ThemePalette.BG_CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemePalette.BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JButton toggleBtn = new JButton(IconUtil.svg("sidebar", 18));
        toggleBtn.setFocusPainted(false);
        toggleBtn.setPreferredSize(new java.awt.Dimension(44, 42));
        toggleBtn.setToolTipText("Tampilkan / sembunyikan menu samping");
        toggleBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderColor: #E7E7E7; background: #FFFFFF");
        toggleBtn.addActionListener(e -> onToggleSidebar.run());

        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari di halaman aktif...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, IconUtil.svg("search", 15));
        searchField.setPreferredSize(new java.awt.Dimension(260, 42));
        searchField.setToolTipText("Ketik kata kunci lalu tekan Enter untuk mencari di halaman aktif");
        searchField.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        searchField.addActionListener(e -> onGlobalSearch.accept(searchField.getText().trim()));

        left.add(toggleBtn);
        left.add(searchField);
        add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        userLabel.setText(userDisplay);
        userLabel.setFont(ThemePalette.FONT_BODY);
        userLabel.setForeground(ThemePalette.TEXT_SECONDARY);

        JButton logoutBtn = new JButton("Tutup Sesi");
        logoutBtn.setBackground(ThemePalette.DANGER_RED);
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setPreferredSize(new java.awt.Dimension(116, 42));
        logoutBtn.setToolTipText("Tutup sesi kasir dan kembali ke halaman login");
        logoutBtn.setFocusPainted(false);
        logoutBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        logoutBtn.addActionListener(e -> {
            if (javax.swing.JOptionPane.showConfirmDialog(
                    this, "Tutup sesi kasir dan keluar ke halaman login?", "Konfirmasi",
                    javax.swing.JOptionPane.YES_NO_OPTION) == javax.swing.JOptionPane.YES_OPTION) {
                onLogout.run();
            }
        });

        right.add(userLabel);
        right.add(logoutBtn);
        add(right, BorderLayout.EAST);
    }
}
