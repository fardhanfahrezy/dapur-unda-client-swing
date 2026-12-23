package com.posbakery.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.AuthController;
import com.posbakery.api.ApiClient;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

public class LoginFrame extends JFrame {
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton loginButton = new JButton("Masuk");
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame(ApiClient apiClient, AuthController authController) {
        super("POS Bakery - Login");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(440, 340);
        setLocationRelativeTo(null);
        getContentPane().setBackground(ThemePalette.BG_CANVAS);

        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(ThemePalette.BG_CANVAS);
        outer.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel card = new JPanel(new BorderLayout(0, 14));
        ThemePalette.styleCard(card, 22, 22);
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 14");

        JPanel hdr = new JPanel(new GridLayout(2, 1, 0, 4));
        hdr.setOpaque(false);
        JLabel title = new JLabel("POS Bakery");
        title.setFont(ThemePalette.FONT_TITLE);
        title.setForeground(ThemePalette.ACCENT_ORANGE);
        JLabel sub = new JLabel("Masuk untuk memulai sesi kasir atau admin");
        sub.setFont(ThemePalette.FONT_SUBTITLE);
        sub.setForeground(ThemePalette.TEXT_SECONDARY);
        hdr.add(title);
        hdr.add(sub);

        JPanel form = new JPanel(new GridLayout(5, 1, 6, 6));
        form.setOpaque(false);
        usernameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan username");
        passwordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan password");
        usernameField.setPreferredSize(new Dimension(0, 42));
        passwordField.setPreferredSize(new Dimension(0, 42));
        errorLabel.setFont(ThemePalette.FONT_SMALL);
        errorLabel.setForeground(ThemePalette.DANGER_RED);

        form.add(new JLabel("Username"));
        form.add(usernameField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        form.add(errorLabel);

        loginButton.setBackground(ThemePalette.ACCENT_ORANGE);
        loginButton.setForeground(Color.WHITE);
        loginButton.setPreferredSize(new Dimension(0, 44));
        loginButton.setFocusPainted(false);
        loginButton.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        getRootPane().setDefaultButton(loginButton);

        card.add(hdr, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(loginButton, BorderLayout.SOUTH);
        outer.add(card, BorderLayout.CENTER);
        add(outer, BorderLayout.CENTER);

        loginButton.addActionListener(e -> {
            errorLabel.setText(" ");
            loginButton.setEnabled(false);
            loginButton.setText("Memproses...");
            authController.login(
                    usernameField.getText(),
                    new String(passwordField.getPassword()),
                    user -> {
                        dispose();
                        new DashboardFrame(apiClient, user).setVisible(true);
                    },
                    err -> {
                        loginButton.setEnabled(true);
                        loginButton.setText("Masuk");
                        errorLabel.setText(err);
                    }
            );
        });
    }
}
