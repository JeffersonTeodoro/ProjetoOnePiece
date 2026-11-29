package br.com.onepiecemarket.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "marketplace.payment.mercadopago")
public record MercadoPagoProperties(
        String clientId,
        String clientSecret,
        String redirectUri,
        String webhookSecret,
        String encryptionKeyBase64,
        String publicApiUrl,
        String publicWebUrl) {

    public boolean oauthConfigured() {
        return hasText(clientId) && hasText(clientSecret) && validHttps(redirectUri);
    }

    public boolean webhookConfigured() {
        return hasText(webhookSecret);
    }

    public boolean endpointsConfigured() {
        return validHttps(publicApiUrl) && validHttps(publicWebUrl);
    }

    private static boolean validHttps(String value) {
        return hasText(value) && value.startsWith("https://");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
