package br.com.onepiecemarket.integration.liga;

public class LigaOnePieceException extends RuntimeException {

    private final String errorCode;
    private final boolean retryable;

    public LigaOnePieceException(String errorCode, String message, boolean retryable) {
        super(message);
        this.errorCode = errorCode;
        this.retryable = retryable;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
