package br.com.onepiecemarket.notification;

import java.util.Map;
import java.util.UUID;

public interface EmailNotificationProvider {
    boolean isConfigured();

    void send(UUID notificationId, String recipient, String eventType, Map<String, String> payload);
}
