package br.com.onepiecemarket.collection;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import br.com.onepiecemarket.collection.CollectionExceptions.CollectionConflictException;
import br.com.onepiecemarket.collection.CollectionExceptions.CollectionItemNotFoundException;
import br.com.onepiecemarket.collection.CollectionExceptions.CollectionNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CollectionExceptionHandler {

    @ExceptionHandler(CollectionItemNotFoundException.class)
    ResponseEntity<ApiError> collectionItemNotFound(CollectionItemNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(CollectionNotFoundException.class)
    ResponseEntity<ApiError> collectionNotFound(CollectionNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(CollectionConflictException.class)
    ResponseEntity<ApiError> conflict(CollectionConflictException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
