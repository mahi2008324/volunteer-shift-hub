package edu.sst.volunteershifthub.exception;

import edu.sst.volunteershifthub.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(OrganizerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrganizerProfileNotFound(
            OrganizerProfileNotFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(VolunteerShiftNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVolunteerShiftNotFound(
            VolunteerShiftNotFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateOrganizerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateOrganizerProfileEmail(
            DuplicateOrganizerProfileEmailException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        addFieldErrors(fieldErrors, ex.getBindingResult().getFieldErrors());
        return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, fieldErrors);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            Exception ex,
            HttpServletRequest request
    ) {
        Map<String, String> paramErrors = new LinkedHashMap<>();
        if (ex instanceof ConstraintViolationException cve) {
            for (ConstraintViolation<?> violation : cve.getConstraintViolations()) {
                String path = violation.getPropertyPath() == null ? "parameter" : violation.getPropertyPath().toString();
                String paramName = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
                paramErrors.putIfAbsent(paramName, violation.getMessage());
            }
        } else if (ex instanceof HandlerMethodValidationException hmve) {
            for (ParameterValidationResult result : hmve.getParameterValidationResults()) {
                // Spring may report @Valid body errors here when the method also has constrained parameters.
                if (result instanceof ParameterErrors bodyErrors) {
                    addFieldErrors(paramErrors, bodyErrors.getFieldErrors());
                    continue;
                }
                String paramName = result.getMethodParameter().getParameterName();
                if (paramName == null) {
                    paramName = "parameter";
                }
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    paramErrors.putIfAbsent(paramName, error.getDefaultMessage());
                }
            }
        }
        return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, paramErrors);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(
            Exception ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        String message = "Malformed request";
        if (ex instanceof HttpMessageNotReadableException) {
            message = "Malformed JSON request body";
        } else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            String name = mismatch.getName();
            String msg = "Invalid value for parameter '" + name + "'";
            message = msg;
            errors.put(name, msg);
        } else if (ex instanceof MissingServletRequestParameterException missing) {
            String name = missing.getParameterName();
            String msg = "Required parameter '" + name + "' is missing";
            message = msg;
            errors.put(name, msg);
        }
        return buildResponse(HttpStatus.BAD_REQUEST, message, request, errors);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ex.getStatusCode(), ex.getHeaders(), ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ex.getStatusCode(), ex.getHeaders(), ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotAcceptable(
            HttpMediaTypeNotAcceptableException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ex.getStatusCode(), ex.getHeaders(), ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "Resource not found", request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    private void addFieldErrors(Map<String, String> target, List<FieldError> fieldErrors) {
        for (FieldError error : fieldErrors) {
            // Tag element errors arrive as "tags[]"; report them under the field name.
            String field = error.getField().replaceAll("\\[.*", "");
            target.putIfAbsent(field, error.getDefaultMessage());
        }
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> errors
    ) {
        return buildResponse(status, HttpHeaders.EMPTY, message, request, errors);
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatusCode status,
            HttpHeaders headers,
            String message,
            HttpServletRequest request,
            Map<String, String> errors
    ) {
        ErrorResponse body = new ErrorResponse(status.value(), message, request.getRequestURI(), errors);
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}
