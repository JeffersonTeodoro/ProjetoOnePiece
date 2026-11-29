package br.com.onepiecemarket.store;

public final class StoreExceptions {

    private StoreExceptions() {
    }

    public static class StoreNotFoundException extends RuntimeException {
        public StoreNotFoundException() {
            super("Store not found");
        }
    }

    public static class StoreAccessDeniedException extends RuntimeException {
        public StoreAccessDeniedException() {
            super("You are not authorized to manage this store");
        }
    }

    public static class StoreConflictException extends RuntimeException {
        public StoreConflictException(String message) {
            super(message);
        }
    }

    public static class StoreMemberNotFoundException extends RuntimeException {
        public StoreMemberNotFoundException() {
            super("Store member not found");
        }
    }
}
