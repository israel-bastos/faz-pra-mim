package com.fazpramim.common.adapters.web;

import com.fazpramim.common.domain.DomainValidationException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.NoSuchElementException;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public final class GlobalExceptionHandler {

    @ExceptionHandler(DomainValidationException.class)
    public ResponseEntity<ApiError> handleDomainValidation(
            DomainValidationException exception,
            HttpServletRequest request
    ) {
        return createError(HttpStatus.BAD_REQUEST, exception.getErrorCode().name(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleRequestValidation(HttpServletRequest request) {
        return createError(
                HttpStatus.BAD_REQUEST,
                ApiErrorCode.REQUEST_VALIDATION_FAILED.name(),
                request
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(HttpServletRequest request) {
        return createError(HttpStatus.BAD_REQUEST, ApiErrorCode.REQUEST_VALIDATION_FAILED.name(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableRequest(HttpServletRequest request) {
        return createError(
                HttpStatus.BAD_REQUEST,
                ApiErrorCode.INVALID_REQUEST_BODY.name(),
                request
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleInvalidArgument(HttpServletRequest request) {
        return createError(
                HttpStatus.BAD_REQUEST,
                ApiErrorCode.INVALID_ARGUMENT.name(),
                request
        );
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ApiError> handleMissingResource(HttpServletRequest request) {
        return createError(
                HttpStatus.NOT_FOUND,
                ApiErrorCode.RESOURCE_NOT_FOUND.name(),
                request
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleStatus(ResponseStatusException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        String reason = exception.getReason();
        String code = reason != null && isStableCode(reason) ? reason : switch (status) {
            case UNAUTHORIZED -> ApiErrorCode.INVALID_CREDENTIALS.name();
            case CONFLICT -> ApiErrorCode.RESOURCE_CONFLICT.name();
            case NOT_FOUND -> ApiErrorCode.RESOURCE_NOT_FOUND.name();
            default -> status.is4xxClientError() ? ApiErrorCode.INVALID_ARGUMENT.name() : ApiErrorCode.INTERNAL_SERVER_ERROR.name();
        };
        return createError(status, code, request);
    }

    private boolean isStableCode(String value) {
        try {
            ApiErrorCode.valueOf(value);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpectedException(HttpServletRequest request) {
        return createError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ApiErrorCode.INTERNAL_SERVER_ERROR.name(),
                request
        );
    }

    private ResponseEntity<ApiError> createError(
            HttpStatus status,
            String code,
            HttpServletRequest request
    ) {
        ApiError body = new ApiError(Instant.now(), status.value(), code, request.getRequestURI(), null);
        return ResponseEntity.status(status).body(body);
    }
}
