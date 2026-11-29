package br.com.onepiecemarket.payment;

public final class PaymentExceptions {
    private PaymentExceptions() {
    }

    public static class PaymentIntegrationUnavailableException extends RuntimeException {
        public PaymentIntegrationUnavailableException() {
            super("A payment provider is not configured");
        }
    }

    public static class InvalidPaymentWebhookException extends RuntimeException {
        public InvalidPaymentWebhookException() {
            super("Payment webhook signature or payload is invalid");
        }
    }

    public static class PaymentConflictException extends RuntimeException {
        public PaymentConflictException(String message) { super(message); }
    }
}
