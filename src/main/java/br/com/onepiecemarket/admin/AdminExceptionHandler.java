package br.com.onepiecemarket.admin;

import br.com.onepiecemarket.auth.AuthDtos.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AdminExceptionHandler {

    @ExceptionHandler(AdminService.AdminNotFoundException.class)
    ResponseEntity<ApiError> notFound(AdminService.AdminNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(404, "Not Found", exception.getMessage()));
    }

    @ExceptionHandler(AdminService.AdminOperationConflictException.class)
    ResponseEntity<ApiError> conflict(AdminService.AdminOperationConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(409, "Conflict", exception.getMessage()));
    }
}
