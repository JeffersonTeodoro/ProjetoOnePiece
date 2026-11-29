package br.com.onepiecemarket.collection;

public final class CollectionExceptions {

    private CollectionExceptions() {
    }

    public static class CollectionNotFoundException extends RuntimeException {
        public CollectionNotFoundException() { super("Collection not found"); }
    }

    public static class CollectionItemNotFoundException extends RuntimeException {
        public CollectionItemNotFoundException() { super("Collection item or category not found"); }
    }

    public static class CollectionConflictException extends RuntimeException {
        public CollectionConflictException(String message) { super(message); }
    }
}
