package br.com.onepiecemarket.notification;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationScheduler {

    private final NotificationDispatchService dispatchService;

    public NotificationScheduler(NotificationDispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @Scheduled(fixedDelayString = "${marketplace.notifications.dispatch-delay:PT30S}")
    public void dispatch() {
        dispatchService.dispatchBatch();
    }
}
