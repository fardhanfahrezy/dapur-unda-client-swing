package com.posbakery;

import com.posbakery.config.ThemeConfig;
import com.posbakery.controller.AuthController;
import com.posbakery.api.ApiClient;
import com.posbakery.view.LoginFrame;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        ThemeConfig.setup();
        SwingUtilities.invokeLater(() -> {
            ApiClient apiClient = new ApiClient();
            AuthController authController = new AuthController(apiClient);
            new LoginFrame(apiClient, authController).setVisible(true);
        });
    }
}
