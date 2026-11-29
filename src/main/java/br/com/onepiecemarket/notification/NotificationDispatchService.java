package br.com.onepiecemarket.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationDispatchService {

    private final NotificationRepository notificationRepository;
    private final java.util.List<EmailNotificationProvider> providers;

    public NotificationDispatchService(
            NotificationRepository notificationRepository,
            java.util.List<EmailNotificationProvider> providers) {
        this.notificationRepository = notificationRepository;
        this.providers = providers;
    }

    @Transactional
    public int dispatchBatch() {
        EmailNotificationProvider provider = providers.stream()
                .filter(EmailNotificationProvider::isConfigured)
                .findFirst()
                .orElse(null);
        if (provider == null) {
            return 0;
        }
        var notifications = notificationRepository.findPendingForUpdate();
        for (Notification notification : notifications) {
            provider.send(
                    notification.getId(),
                    notification.getUser().getEmail(),
                    notification.getEventType(),
                    notification.getPayload());
            notification.markSent();
        }
        return notifications.size();
    }
}
