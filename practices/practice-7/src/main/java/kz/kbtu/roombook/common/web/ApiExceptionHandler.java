package kz.kbtu.roombook.common.web;

import kz.kbtu.roombook.common.BookingConflictException;
import kz.kbtu.roombook.common.BusinessRuleException;
import kz.kbtu.roombook.common.DuplicateRoomException;
import kz.kbtu.roombook.common.NotFoundException;
import kz.kbtu.roombook.common.RoomInUseException;
import kz.kbtu.roombook.common.TimetableConflictException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String TYPE_BASE = "https://roombook.kbtu.kz/errors/";

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException ex) {
        return problem(NOT_FOUND, "not-found", "Resource not found", ex.getMessage());
    }

    @ExceptionHandler(BookingConflictException.class)
    ProblemDetail conflict(BookingConflictException ex) {
        var pd = problem(CONFLICT, "booking-conflict", "Booking conflict", ex.getMessage());
        pd.setProperty("conflictingBookingId", ex.conflictingId());
        return pd;
    }

    @ExceptionHandler(TimetableConflictException.class)
    ProblemDetail timetableConflict(TimetableConflictException ex) {
        return problem(CONFLICT, "timetable-conflict", "Timetable conflict", ex.getMessage());
    }

    @ExceptionHandler({DuplicateRoomException.class, RoomInUseException.class})
    ProblemDetail stateConflict(RuntimeException ex) {
        return problem(CONFLICT, "conflict", "Conflict", ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail businessRule(BusinessRuleException ex) {
        return problem(BAD_REQUEST, "business-rule", "Business rule violated", ex.getMessage());
    }

    @ExceptionHandler(PropertyReferenceException.class)
    ProblemDetail unknownProperty(PropertyReferenceException ex) {
        return problem(BAD_REQUEST, "bad-request", "Bad request", "Unknown sort property '" + ex.getPropertyName() + "'");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail forbidden(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "forbidden", "Forbidden", "Only the organizer or an ADMIN may change this booking");
    }

    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail unauthorized(AuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "unauthorized", "Unauthorized", "Invalid username or password");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception ex) {
        log.error("Unhandled error", ex);
        return problem(INTERNAL_SERVER_ERROR, "internal", "Internal error", "An unexpected error occurred");
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errors = ex.getBindingResult().getAllErrors().stream()
                .map(e -> Map.of(
                        "field", e instanceof FieldError fe ? fe.getField() : e.getObjectName(),
                        "message", String.valueOf(e.getDefaultMessage())))
                .toList();
        return validation(errors, headers, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errors = ex.getParameterValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream().map(e -> Map.of(
                        "field", String.valueOf(r.getMethodParameter().getParameterName()),
                        "message", String.valueOf(e.getDefaultMessage()))))
                .toList();
        return validation(errors, headers, request);
    }

    private ResponseEntity<Object> validation(List<Map<String, String>> errors, HttpHeaders headers, WebRequest request) {
        var pd = problem(BAD_REQUEST, "validation", "Invalid request", errors.size() + " field(s) are invalid");
        pd.setProperty("errors", errors);
        return handleExceptionInternal(new IllegalArgumentException(), pd, headers, BAD_REQUEST, request);
    }

    private static ProblemDetail problem(HttpStatus status, String type, String title, String detail) {
        var pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(TYPE_BASE + type));
        pd.setTitle(title);
        return pd;
    }
}
