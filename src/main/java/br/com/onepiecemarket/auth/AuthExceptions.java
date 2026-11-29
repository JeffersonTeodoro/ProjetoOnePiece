package br.com.onepiecemarket.auth;

final class AuthExceptions {

    private AuthExceptions() {
    }

    static class EmailAlreadyRegisteredException extends RuntimeException {
        EmailAlreadyRegisteredException() {
            super("An account with this email already exists");
        }
    }

    static class InvalidRefreshTokenException extends RuntimeException {
        InvalidRefreshTokenException() {
            super("Refresh token is invalid or expired");
        }
    }

    static class InvalidPasswordException extends RuntimeException {
        InvalidPasswordException() {
            super("Password must not exceed 72 UTF-8 bytes");
        }
    }
}
