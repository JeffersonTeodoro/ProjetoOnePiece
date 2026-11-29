package br.com.onepiecemarket.order;

public final class OrderExceptions {
    private OrderExceptions() {
    }

    public static class OrderNotFoundException extends RuntimeException {
        public OrderNotFoundException() { super("Order not found"); }
    }

    public static class CheckoutConflictException extends RuntimeException {
        public CheckoutConflictException(String message) { super(message); }
    }
}
