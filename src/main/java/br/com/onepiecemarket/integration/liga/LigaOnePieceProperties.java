package br.com.onepiecemarket.integration.liga;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "marketplace.integration.liga")
public record LigaOnePieceProperties(
        String apiKey,
        boolean syncEnabled,
        String syncCron,
        Duration connectTimeout,
        Duration readTimeout) {
}
