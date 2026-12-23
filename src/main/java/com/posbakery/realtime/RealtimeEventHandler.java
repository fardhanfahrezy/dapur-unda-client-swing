package com.posbakery.realtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RealtimeEventHandler {
    private static final Logger log = LoggerFactory.getLogger(RealtimeEventHandler.class);
    private final ObjectMapper mapper = new ObjectMapper();
    private final List<BiConsumer<String, JsonNode>> listeners = new CopyOnWriteArrayList<>();

    public void addListener(BiConsumer<String, JsonNode> listener) {
        listeners.add(listener);
    }

    public void handleMessage(String rawJson) {
        try {
            JsonNode root = mapper.readTree(rawJson);
            String eventType = root.path("event_type").asText("");
            JsonNode payload = root.path("payload");
            if (eventType.isBlank()) {
                return;
            }
            SwingUtilities.invokeLater(() -> {
                for (BiConsumer<String, JsonNode> listener : listeners) {
                    listener.accept(eventType, payload);
                }
            });
        } catch (Exception e) {
            log.warn("Failed to parse realtime event: {}", e.getMessage());
        }
    }
}
