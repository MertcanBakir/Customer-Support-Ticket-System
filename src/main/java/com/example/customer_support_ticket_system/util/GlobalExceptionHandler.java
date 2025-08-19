package com.example.customer_support_ticket_system.util;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice // JSON dönen global handler
public class GlobalExceptionHandler {

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail, HttpServletRequest req) {
        // (opsiyonel) log korelasyonu için
        MDC.put("httpStatus", String.valueOf(status.value()));
        try {
            ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
            pd.setTitle(status.getReasonPhrase());
            pd.setProperty("path", req.getRequestURI());
            return ResponseEntity.status(status).body(pd);
        } finally {
            MDC.remove("httpStatus");
        }
    }

    // 404 - senin NotFoundException'ını ve JPA EntityNotFound'u yakala
    @ExceptionHandler({ NotFoundException.class, EntityNotFoundException.class })
    public ResponseEntity<ProblemDetail> handleNotFound(Exception ex, HttpServletRequest req) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage(), req);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest req) {
        return problem(HttpStatus.UNAUTHORIZED, ex.getMessage(), req);
    }

    // 400 - JSON parse / enum / body eksik
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        String msg = "Malformed request body: " + rootMsg(ex);
        return problem(HttpStatus.BAD_REQUEST, msg, req);
    }

    // 400 - @Valid (DTO) alan hataları
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        if (msg.isEmpty()) msg = "Validation failed";
        return problem(HttpStatus.BAD_REQUEST, msg, req);
    }

    // 400 - @Validated (path/query) alan hataları
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraint(ConstraintViolationException ex, HttpServletRequest req) {
        String msg = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, msg, req);
    }

    // 409 - unique/email çakışmaları
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        String msg = "Data integrity violation: " + rootMsg(ex);
        return problem(HttpStatus.CONFLICT, msg, req);
    }

    // 403 - yetki yok (Spring Security)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleDenied(AccessDeniedException ex, HttpServletRequest req) {
        return problem(HttpStatus.FORBIDDEN, "Access denied", req);
    }

    // 405 - yanlış HTTP metodu
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethod(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        // İstersen .allow(ex.getSupportedHttpMethods()) de ekleyebilirsin
        return problem(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage(), req);
    }

    // 500 - yakalanmayan her şey
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleAny(Exception ex, HttpServletRequest req) {
        // log.error("500", ex); // gerçek projede logla
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error: " + rootMsg(ex), req);
    }

    private String rootMsg(Throwable t) {
        Throwable r = t;
        while (r.getCause() != null) r = r.getCause();
        return r.getMessage() != null ? r.getMessage() : r.toString();
    }
}