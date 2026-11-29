package br.com.onepiecemarket.order;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InventoryReservationScheduler {

    private final InventoryReservationExpirationService expirationService;

    public InventoryReservationScheduler(InventoryReservationExpirationService expirationService) {
        this.expirationService = expirationService;
    }

    @Scheduled(fixedDelayString = "${marketplace.orders.reservation-sweep-delay:PT1M}")
    public void expireReservations() {
        expirationService.expireBatch();
    }
}
