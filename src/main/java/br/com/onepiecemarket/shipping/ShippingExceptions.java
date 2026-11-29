package br.com.onepiecemarket.shipping;

public final class ShippingExceptions {
    private ShippingExceptions() {
    }

    public static class ShippingIntegrationUnavailableException extends RuntimeException {
        public ShippingIntegrationUnavailableException() {
            super("A shipping provider is not configured");
        }
    }

    public static class ShippingQuoteException extends RuntimeException {
        public ShippingQuoteException(String message) {
            super(message);
        }
    }

    public static class InvalidShippingWebhookException extends RuntimeException {
        public InvalidShippingWebhookException() {
            super("Shipping webhook signature or payload is invalid");
        }
    }
}
