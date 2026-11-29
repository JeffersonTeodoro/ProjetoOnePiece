package br.com.onepiecemarket.payment;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import br.com.onepiecemarket.payment.PaymentExceptions.InvalidPaymentWebhookException;
import br.com.onepiecemarket.payment.PaymentExceptions.PaymentConflictException;
import br.com.onepiecemarket.payment.PaymentExceptions.PaymentIntegrationUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class PaymentExceptionHandler {

    @ExceptionHandler(InvalidPaymentWebhookException.class)
    ResponseEntity<ApiError> invalidWebhook(InvalidPaymentWebhookException exception) {
        return error(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(PaymentConflictException.class)
    ResponseEntity<ApiError> conflict(PaymentConflictException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(PaymentIntegrationUnavailableException.class)
    ResponseEntity<ApiError> providerUnavailable(PaymentIntegrationUnavailableException exception) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
