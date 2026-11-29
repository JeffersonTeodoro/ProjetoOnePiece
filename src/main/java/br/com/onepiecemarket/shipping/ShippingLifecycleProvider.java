package br.com.onepiecemarket.shipping;

import java.time.Instant;
import java.util.Map;

public interface ShippingLifecycleProvider {

    boolean supports(String providerCode);

    LabelResponse createLabel(LabelRequest request);

    VerifiedShipmentEvent verifyWebhook(Map<String, String> headers, String rawBody);

    record LabelRequest(
            String provider,
            String serviceCode,
            String serviceName,
            Map<String, String> recipientAddress,
            String idempotencyKey) {
    }

    record LabelResponse(
            String provider,
            String providerShipmentId,
            String trackingCode,
            String carrier) {
    }

    record VerifiedShipmentEvent(
            String provider,
            String eventId,
            String providerShipmentId,
            ShipmentStatus status,
            String description,
            Instant occurredAt) {
    }

    class WebhookVerificationException extends RuntimeException {
        public WebhookVerificationException() {
            super("Shipping webhook verification failed");
        }
    }
}
