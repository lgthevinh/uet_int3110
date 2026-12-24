package com.example.internship.exception;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.NoSuchElementException;

/// Maps exceptions to problem responses without technical details.
@Slf4j
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_INPUT = "Thông tin còn thiếu hoặc không hợp lệ";

    @ExceptionHandler({ BusinessRuleException.class, IllegalArgumentException.class })
    ProblemDetail handleRejected(RuntimeException e) {
        return problem(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleInvalidInput(ConstraintViolationException e) {
        return problem(HttpStatus.BAD_REQUEST, INVALID_INPUT);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException e,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request
    ) {
        e.getBody().setDetail(INVALID_INPUT);
        return super.handleMethodArgumentNotValid(e, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
        MaxUploadSizeExceededException e,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request
    ) {
        e.getBody().setDetail("Tệp vượt quá 10 MB");
        return super.handleMaxUploadSizeExceededException(e, headers, status, request);
    }

    @ExceptionHandler
    ProblemDetail handleUnauthenticated(AuthenticationException e) {
        return problem(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleDisabled(DisabledException e) {
        return problem(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleForbidden(AccessDeniedException e) {
        log.warn("Access denied: {}", e.getMessage());
        return problem(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này");
    }

    @ExceptionHandler
    ProblemDetail handleNotFound(NoSuchElementException e) {
        return problem(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleConflict(DataIntegrityViolationException e) {
        log.warn("Rejected by the database", e);
        return problem(HttpStatus.CONFLICT, "Yêu cầu trùng hoặc mâu thuẫn với dữ liệu đã có");
    }

    @ExceptionHandler({ IOException.class, UncheckedIOException.class })
    ProblemDetail handleStorageFailure(Exception e) {
        log.error("File storage failed", e);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Tạm thời chưa lưu được tệp, vui lòng thử lại");
    }

    private static ProblemDetail problem(HttpStatus status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
