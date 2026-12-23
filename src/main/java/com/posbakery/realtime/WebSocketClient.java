package com.posbakery.realtime;

import com.posbakery.config.ApiConfig;
import java.net.URI;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import org.java_websocket.handshake.ServerHandshake;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebSocketClient extends org.java_websocket.client.WebSocketClient {
    private static final Logger log = LoggerFactory.getLogger(WebSocketClient.class);
    private final RealtimeEventHandler handler;
    private final Consumer<String> statusCallback;
    private volatile boolean intentionalClose = false;

    public WebSocketClient(String token, RealtimeEventHandler handler, Consumer<String> statusCallback) {
        super(URI.create(ApiConfig.WS_URL + "/"), Map.of("Authorization", "Bearer " + token));
        this.handler = handler;
        this.statusCallback = statusCallback;
    }

    public void closeIntentionally() {
        intentionalClose = true;
        close();
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        log.info("WebSocket connected");
        SwingUtilities.invokeLater(() -> statusCallback.accept("Realtime: Terhubung"));
    }

    @Override
    public void onMessage(String message) {
        handler.handleMessage(message);
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        log.info("WebSocket closed: {} ({})", reason, code);
        if (intentionalClose) {
            SwingUtilities.invokeLater(() -> statusCallback.accept("Realtime: Terputus"));
            return;
        }
        if (code == 4001) {
            SwingUtilities.invokeLater(() -> statusCallback.accept("Realtime: Sesi berakhir, login ulang"));
            return;
        }
        SwingUtilities.invokeLater(() -> statusCallback.accept("Realtime: Terputus, menyambung ulang..."));
        Thread retryThread = new Thread(() -> {
            try {
                Thread.sleep(5000);
                if (!intentionalClose) {
                    reconnect();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("WebSocket reconnect failed: {}", e.getMessage());
            }
        }, "ws-reconnect");
        retryThread.setDaemon(true);
        retryThread.start();
    }

    @Override
    public void onError(Exception ex) {
        log.warn("WebSocket error: {}", ex.getMessage());
        SwingUtilities.invokeLater(() -> statusCallback.accept("Realtime: Gangguan koneksi"));
    }
}
