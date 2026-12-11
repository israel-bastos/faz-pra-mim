package com.fazpramim.library.adapters.web;

import com.fazpramim.common.adapters.web.ApiError;
import com.fazpramim.library.application.TxtSongImportException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public final class SongImportExceptionHandler {
    @ExceptionHandler(TxtSongImportException.class)
    public ResponseEntity<ApiError> handleTxtImport(TxtSongImportException exception, HttpServletRequest request) {
        Map<String, Object> details = exception.getInvalidLines().isEmpty() ? null
                : Map.of("invalidLines", exception.getInvalidLines());
        ApiError body = new ApiError(Instant.now(), HttpStatus.BAD_REQUEST.value(), exception.getCode(),
                request.getRequestURI(), details);
        return ResponseEntity.badRequest().body(body);
    }
}
