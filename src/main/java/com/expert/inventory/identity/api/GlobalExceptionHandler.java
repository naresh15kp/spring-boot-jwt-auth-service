package com.expert.inventory.identity.api;

import com.expert.inventory.identity.domain.UserAlreadyExistsException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Centralized translation of exceptions into RFC 7807 {@link ProblemDetail} responses.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));

        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST,
                URI.create("urn:problem-type:validation"),
                "Validation failed",
                "One or more fields are invalid",
                req);
        problem.setProperty("errors", fieldErrors);
        return problem;
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    ProblemDetail handleConflict(UserAlreadyExistsException ex, HttpServletRequest req) {
        return problem(HttpStatus.CONFLICT,
                URI.create("urn:problem-type:user-already-exists"),
                "User already exists",
                ex.getMessage(),
                req);
    }

    @ExceptionHandler({BadCredentialsException.class, UsernameNotFoundException.class})
    ProblemDetail handleBadCredentials(AuthenticationException ex, HttpServletRequest req) {
        // Deliberately generic message to avoid user enumeration.
        return problem(HttpStatus.UNAUTHORIZED,
                URI.create("urn:problem-type:invalid-credentials"),
                "Invalid credentials",
                "The supplied credentials are not valid",
                req);
    }

    @ExceptionHandler(DisabledException.class)
    ProblemDetail handleDisabled(DisabledException ex, HttpServletRequest req) {
        return problem(HttpStatus.FORBIDDEN,
                URI.create("urn:problem-type:account-disabled"),
                "Account disabled",
                "User account is disabled",
                req);
    }

    @ExceptionHandler(LockedException.class)
    ProblemDetail handleLocked(LockedException ex, HttpServletRequest req) {
        return problem(HttpStatus.FORBIDDEN,
                URI.create("urn:problem-type:account-locked"),
                "Account locked",
                "User account is locked",
                req);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnknown(Exception ex, HttpServletRequest req) {
        log.error("Unhandled exception on {}", req.getRequestURI(), ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR,
                URI.create("urn:problem-type:internal-error"),
                "Internal server error",
                "An unexpected error occurred",
                req);
    }

    private static ProblemDetail problem(HttpStatus status, URI type, String title,
                                         String detail, HttpServletRequest req) {
        ProblemDetail p = ProblemDetail.forStatus(status);
        p.setType(type);
        p.setTitle(title);
        p.setDetail(detail);
        p.setInstance(URI.create(req.getRequestURI()));
        p.setProperty("timestamp", Instant.now().toString());
        return p;
    }
}

