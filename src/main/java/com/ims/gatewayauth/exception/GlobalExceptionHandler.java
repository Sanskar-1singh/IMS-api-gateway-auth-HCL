
package com.ims.gatewayauth.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Value("${app.api.problem-base-uri}")
    private String problemBaseUri;

    // 401 - Invalid login credentials
    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail handleBadCredentials(
            BadCredentialsException exception) {

        return createProblem(
                HttpStatus.UNAUTHORIZED,
                "Authentication failed",
                "Invalid email or password"
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(
            AccessDeniedException exception) {

        ProblemDetail problem = ProblemDetail.forStatus(
                HttpStatus.FORBIDDEN
        );

        problem.setTitle("Forbidden");
        problem.setDetail("You do not have permission to perform this operation.");

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(problem);
    }

    // 409 - Duplicate email
    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ProblemDetail handleDuplicateEmail(
            EmailAlreadyRegisteredException exception) {

        return createProblem(
                HttpStatus.CONFLICT,
                "Email already registered",
                "Email is already registered"
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method is not supported for this endpoint"
        );

        problem.setTitle("Method not allowed");

        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(problem);
    }

    // 400 - Validation errors from @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(
            MethodArgumentNotValidException exception) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.putIfAbsent(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        ProblemDetail problem = createProblem(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                "One or more fields contain invalid values"
        );

        problem.setProperty("errors", errors);

        return problem;
    }

    // 400 - Missing body, malformed JSON or incorrect JSON types
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleInvalidRequestBody(
            HttpMessageNotReadableException exception) {

        Throwable cause = exception.getMostSpecificCause();

        String message = cause.getMessage() == null
                ? ""
                : cause.getMessage();

        String detail;

        if (message.toLowerCase().contains("required request body")) {

            detail = "Request body is required.";

        } else {

            String field = findField(message);

            if (field != null) {

                String receivedType = findReceivedType(message);

                detail = field + " must be a string. "
                        + receivedType + " received.";

            } else {

                detail = "Request body contains malformed JSON "
                        + "or invalid field types.";
            }
        }

        return createProblem(
                HttpStatus.BAD_REQUEST,
                "Invalid request body",
                detail
        );
    }

    // 409 - Database uniqueness constraint violation
    // Also protects against concurrent duplicate registrations.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(
            DataIntegrityViolationException exception) {

        log.warn("Database integrity constraint violation", exception);

        return createProblem(
                HttpStatus.CONFLICT,
                "Database constraint violation",
                "The request conflicts with existing database data."
        );
    }

    // 500 - Unexpected server errors
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneralException(
            Exception exception) {

        log.error("Unexpected application error", exception);

        return createProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal server error",
                "Something went wrong. Please try again later."
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(
            IllegalArgumentException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );

        problem.setTitle("Invalid request");

        return ResponseEntity.badRequest().body(problem);
    }

    private String findField(String message) {

        String[] fields = {
                "employeeName",
                "email",
                "password",
                "department"
        };

        for (String field : fields) {
            if (message.contains(field)) {
                return field;
            }
        }

        return null;
    }

    private String findReceivedType(String message) {

        if (message.contains("VALUE_NUMBER_INT")
                || message.contains("Integer value")) {
            return "Number";
        }

        if (message.contains("VALUE_NUMBER_FLOAT")
                || message.contains("Floating-point value")) {
            return "Decimal number";
        }

        if (message.contains("VALUE_TRUE")
                || message.contains("VALUE_FALSE")
                || message.contains("Boolean value")) {
            return "Boolean";
        }

        if (message.contains("START_ARRAY")
                || message.contains("Array value")) {
            return "Array";
        }

        if (message.contains("START_OBJECT")
                || message.contains("Object value")) {
            return "Object";
        }

        return "Invalid value";
    }

    private ProblemDetail createProblem(
            HttpStatus status,
            String title,
            String detail) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(status, detail);

        problem.setTitle(title);

        problem.setType(
                URI.create(problemBaseUri + "/" + status.value())
        );

        return problem;
    }
}
