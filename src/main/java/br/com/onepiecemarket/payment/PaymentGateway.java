package br.com.onepiecemarket.payment;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public interface PaymentGateway {

    boolean supports(String providerCode);

    PaymentSession createPayment(CreatePaymentRequest request);

    VerifiedPaymentEvent verifyWebhook(Map<String, String> headers, String rawBody);

    record CreatePaymentRequest(
            UUID paymentId,
            UUID orderId,
            UUID sellerOrderId,
            UUID storeId,
            BigDecimal amount,
            BigDecimal marketplaceFee,
            String currency,
            String idempotencyKey,
            String buyerEmail) {
    }

    record PaymentSession(
            String provider,
            String providerCheckoutId,
            String checkoutUrl,
            String status) {
    }

    record VerifiedPaymentEvent(
            String provider,
            String eventId,
            String eventType,
            String providerPaymentId,
            UUID localPaymentId,
            PaymentEventStatus status,
            BigDecimal amount,
            String currency,
            String rawPayload) {
    }

    enum PaymentEventStatus {
        PAID,
        FAILED,
        REFUNDED,
        IGNORED
    }

    class WebhookVerificationException extends RuntimeException {
        public WebhookVerificationException() {
            super("Payment webhook verification failed");
        }
    }
}
