package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ShippingExceptionHandler {

    @ExceptionHandler(ShippingExceptions.InvalidShippingWebhookException.class)
    ResponseEntity<ApiError> invalidWebhook(ShippingExceptions.InvalidShippingWebhookException exception) {
        return error(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(ShippingExceptions.ShippingIntegrationUnavailableException.class)
    ResponseEntity<ApiError> unavailable(ShippingExceptions.ShippingIntegrationUnavailableException exception) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    @ExceptionHandler(ShippingExceptions.ShippingQuoteException.class)
    ResponseEntity<ApiError> conflict(ShippingExceptions.ShippingQuoteException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
