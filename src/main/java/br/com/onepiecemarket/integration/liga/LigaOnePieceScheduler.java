package br.com.onepiecemarket.integration.liga;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("'${marketplace.integration.liga.api-key:}'.trim().length() > 0")
@ConditionalOnProperty(
        prefix = "marketplace.integration.liga",
        name = "sync-enabled",
        havingValue = "true")
public class LigaOnePieceScheduler {

    private final LigaOnePieceService service;

    public LigaOnePieceScheduler(LigaOnePieceService service) {
        this.service = service;
    }

    @Scheduled(cron = "${marketplace.integration.liga.sync-cron:0 0 3 * * *}")
    public void syncEditions() {
        service.syncEditions();
    }
}
