package br.com.onepiecemarket.subscription;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class SubscriptionExceptionHandler {

    @ExceptionHandler(SubscriptionService.SubscriptionConflictException.class)
    ResponseEntity<ApiError> conflict(SubscriptionService.SubscriptionConflictException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(SubscriptionService.SubscriptionBillingUnavailableException.class)
    ResponseEntity<ApiError> billingUnavailable(
            SubscriptionService.SubscriptionBillingUnavailableException exception) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
