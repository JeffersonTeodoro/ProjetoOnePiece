package br.com.onepiecemarket.order;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import br.com.onepiecemarket.order.OrderExceptions.CheckoutConflictException;
import br.com.onepiecemarket.order.OrderExceptions.OrderNotFoundException;
import br.com.onepiecemarket.shipping.ShippingExceptions.ShippingIntegrationUnavailableException;
import br.com.onepiecemarket.shipping.ShippingExceptions.ShippingQuoteException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class OrderExceptionHandler {

    @ExceptionHandler(OrderNotFoundException.class)
    ResponseEntity<ApiError> notFound(OrderNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(CheckoutConflictException.class)
    ResponseEntity<ApiError> conflict(CheckoutConflictException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(ShippingIntegrationUnavailableException.class)
    ResponseEntity<ApiError> shippingUnavailable(ShippingIntegrationUnavailableException exception) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    @ExceptionHandler(ShippingQuoteException.class)
    ResponseEntity<ApiError> invalidQuote(ShippingQuoteException exception) {
        return error(HttpStatus.BAD_GATEWAY, exception.getMessage());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
