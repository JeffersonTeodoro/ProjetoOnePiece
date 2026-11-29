package br.com.onepiecemarket.listing;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import br.com.onepiecemarket.listing.ListingService.CatalogItemNotFoundException;
import br.com.onepiecemarket.listing.ListingService.ListingConflictException;
import br.com.onepiecemarket.listing.ListingService.ListingNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ListingExceptionHandler {

    @ExceptionHandler(ListingNotFoundException.class)
    ResponseEntity<ApiError> listingNotFound(ListingNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(CatalogItemNotFoundException.class)
    ResponseEntity<ApiError> printingNotFound(CatalogItemNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(ListingConflictException.class)
    ResponseEntity<ApiError> conflict(ListingConflictException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
