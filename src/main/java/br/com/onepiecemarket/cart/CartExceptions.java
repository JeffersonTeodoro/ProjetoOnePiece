package br.com.onepiecemarket.cart;

public final class CartExceptions {
    private CartExceptions() {
    }

    public static class CartItemNotFoundException extends RuntimeException {
        public CartItemNotFoundException() { super("Cart item not found"); }
    }

    public static class CartConflictException extends RuntimeException {
        public CartConflictException(String message) { super(message); }
    }
}
