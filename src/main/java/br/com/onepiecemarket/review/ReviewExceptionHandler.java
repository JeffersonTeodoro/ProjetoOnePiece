package br.com.onepiecemarket.review;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ReviewExceptionHandler {

    @ExceptionHandler(ReviewService.ReviewConflictException.class)
    ResponseEntity<ApiError> conflict(ReviewService.ReviewConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(409, "Conflict", exception.getMessage()));
    }
}
