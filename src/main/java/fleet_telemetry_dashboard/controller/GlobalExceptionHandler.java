package fleet_telemetry_dashboard.controller;

import fleet_telemetry_dashboard.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    /** A field failed validation, for example speedKmh is -5. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Validation failed", details);
    }

    /** The body is missing, is not valid JSON, or a value has the wrong type or format. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "Malformed request", List.of(
                "Request body is missing, is not valid JSON, or has a value of the wrong type "
                        + "(timestamps must look like 2026-12-18T10:00:00Z)"));
    }

    @ExceptionHandler(fleet_telemetry_dashboard.service.BadRequestException.class)
    public ResponseEntity<ApiError> handleBadRequest(fleet_telemetry_dashboard.service.BadRequestException ex) {
        return build(HttpStatus.BAD_REQUEST, "Bad request", List.of(ex.getMessage()));
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String error, List<String> details) {
        ApiError body = new ApiError(Instant.now(), status.value(), error, details);
        return ResponseEntity.status(status).body(body);
    }
}
