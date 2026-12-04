package com.cosmocats.market.web.exception;

import com.cosmocats.market.featuretoggle.exception.FeatureNotAvailableException;
import com.cosmocats.market.service.exception.InvalidReferenceException;
import com.cosmocats.market.service.exception.ResourceConflictException;
import com.cosmocats.market.service.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String NOT_FOUND_TYPE = "https://cosmo-cats.market/errors/not-found";
    private static final String CONFLICT_TYPE = "https://cosmo-cats.market/errors/conflict";
    private static final String VALIDATION_TYPE = "https://cosmo-cats.market/errors/validation";
    private static final String MALFORMED_REQUEST_TYPE = "https://cosmo-cats.market/errors/malformed-request";
    private static final String UNAUTHORIZED_TYPE = "https://cosmo-cats.market/errors/unauthorized";
    private static final String FORBIDDEN_TYPE = "https://cosmo-cats.market/errors/forbidden";
    private static final String FEATURE_DISABLED_TYPE = "https://cosmo-cats.market/errors/feature-disabled";
    private static final String INTERNAL_ERROR_TYPE = "https://cosmo-cats.market/errors/internal";

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.NOT_FOUND, NOT_FOUND_TYPE, "Resource not found", ex.getMessage(), request);
    }

    @ExceptionHandler(FeatureNotAvailableException.class)
    public ProblemDetail handleFeatureNotAvailable(FeatureNotAvailableException ex, HttpServletRequest request) {
        // For a client a switched-off feature looks the same as an endpoint that doesn't exist yet
        return buildProblem(HttpStatus.NOT_FOUND, FEATURE_DISABLED_TYPE, "Feature not available", ex.getMessage(),
                request);
    }

    @ExceptionHandler(InvalidReferenceException.class)
    public ProblemDetail handleInvalidReference(InvalidReferenceException ex, HttpServletRequest request) {
        return buildValidationProblem(List.of(ex.getMessage()), request);
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ProblemDetail handleConflict(ResourceConflictException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.CONFLICT, CONFLICT_TYPE, "Conflict", ex.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request) {
        // Safety net for races the service checks can't see (two requests creating the same thing at once).
        // The database message is not returned: it contains table and constraint names.
        log.warn("Constraint violation on {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return buildProblem(HttpStatus.CONFLICT, CONFLICT_TYPE, "Conflict",
                "The request conflicts with existing data", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        // The reason (expired, bad signature, unknown key) goes to the log only, the client just has to re-authenticate
        log.debug("Authentication failed on {}: {}", request.getRequestURI(), ex.getMessage());
        return buildProblem(HttpStatus.UNAUTHORIZED, UNAUTHORIZED_TYPE, "Unauthorized",
                "Missing or invalid credentials", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.FORBIDDEN, FORBIDDEN_TYPE, "Forbidden",
                "You don't have permission to perform this action", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<String> errors = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.add("Field '" + error.getField() + "' " + error.getDefaultMessage());
        }
        return buildValidationProblem(errors, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleParameterValidation(HandlerMethodValidationException ex, HttpServletRequest request) {
        List<String> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String parameterName = result.getMethodParameter().getParameterName();
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                errors.add("Parameter '" + parameterName + "' " + error.getDefaultMessage());
            }
        }
        return buildValidationProblem(errors, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String expectedType = ex.getRequiredType() == null ? "a different type" : ex.getRequiredType().getSimpleName();
        String error = "Parameter '" + ex.getName() + "' must be of type " + expectedType;
        return buildValidationProblem(List.of(error), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        // The parser message is not returned on purpose: it exposes internal class names
        log.debug("Unreadable request body on {}", request.getRequestURI(), ex);
        return buildProblem(HttpStatus.BAD_REQUEST, MALFORMED_REQUEST_TYPE, "Malformed request",
                "Request body is missing or is not valid JSON for this endpoint", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleOther(Exception ex, HttpServletRequest request) {
        // Spring MVC errors (404 unknown path, 405, 415, ...) already know their status and headers
        if (ex instanceof ErrorResponse errorResponse) {
            ProblemDetail problem = errorResponse.getBody();
            problem.setInstance(URI.create(request.getRequestURI()));
            return ResponseEntity.status(errorResponse.getStatusCode())
                    .headers(errorResponse.getHeaders())
                    .body(problem);
        }

        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        ProblemDetail problem = buildProblem(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_TYPE,
                "Internal server error", "Unexpected error occurred, please try again later", request);
        return ResponseEntity.internalServerError().body(problem);
    }

    private static ProblemDetail buildValidationProblem(List<String> errors, HttpServletRequest request) {
        ProblemDetail problem = buildProblem(HttpStatus.BAD_REQUEST, VALIDATION_TYPE, "Validation failed",
                String.join("; ", errors), request);
        problem.setProperty("errors", errors);
        return problem;
    }

    private static ProblemDetail buildProblem(HttpStatus status, String type, String title, String detail,
                                              HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(type));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }
}
