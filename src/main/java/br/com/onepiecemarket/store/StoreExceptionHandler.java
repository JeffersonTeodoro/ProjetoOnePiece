package br.com.onepiecemarket.store;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import br.com.onepiecemarket.store.StoreExceptions.StoreConflictException;
import br.com.onepiecemarket.store.StoreExceptions.StoreMemberNotFoundException;
import br.com.onepiecemarket.store.StoreExceptions.StoreNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class StoreExceptionHandler {

    @ExceptionHandler(StoreNotFoundException.class)
    ResponseEntity<ApiError> storeNotFound(StoreNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(StoreMemberNotFoundException.class)
    ResponseEntity<ApiError> memberNotFound(StoreMemberNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(StoreAccessDeniedException.class)
    ResponseEntity<ApiError> accessDenied(StoreAccessDeniedException exception) {
        return error(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(StoreConflictException.class)
    ResponseEntity<ApiError> conflict(StoreConflictException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
