package com.fixmate.presentation;

import com.fixmate.gateway.AiGatewayException;
import com.fixmate.presentation.dto.ApiErrorResponse;
import com.fixmate.service.exception.AppointmentNotFoundException;
import com.fixmate.service.exception.AppointmentSlotUnavailableException;
import com.fixmate.service.exception.ChatSessionNotFoundException;
import com.fixmate.service.exception.DeviceInUseException;
import com.fixmate.service.exception.DeviceNotFoundException;
import com.fixmate.service.exception.DuplicateDeviceException;
import com.fixmate.service.exception.DuplicateEmailException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidAppointmentInputException;
import com.fixmate.service.exception.InvalidChatInputException;
import com.fixmate.service.exception.InvalidCredentialsException;
import com.fixmate.service.exception.InvalidDeviceInputException;
import com.fixmate.service.exception.InvalidTokenException;
import com.fixmate.service.exception.InvalidUserInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
import com.fixmate.service.exception.UserNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @ExceptionHandler({
            InvalidUserInputException.class,
            InvalidDeviceInputException.class,
            InvalidChatInputException.class,
            InvalidAppointmentInputException.class
    })
    public ResponseEntity<ApiErrorResponse> handleInvalidInput(RuntimeException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler({
            DuplicateEmailException.class,
            DuplicateDeviceException.class,
            DeviceInUseException.class,
            AppointmentSlotUnavailableException.class
    })
    public ResponseEntity<ApiErrorResponse> handleConflict(RuntimeException ex) {
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({
            UserNotFoundException.class,
            DeviceNotFoundException.class,
            UserDeviceNotFoundException.class,
            ChatSessionNotFoundException.class,
            AppointmentNotFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleNotFound(RuntimeException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex) {
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidToken(InvalidTokenException ex) {
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiErrorResponse> handleForbidden(ForbiddenException ex) {
        return buildErrorResponse(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(AiGatewayException.class)
    public ResponseEntity<ApiErrorResponse> handleAiGatewayError(AiGatewayException ex) {
        return buildErrorResponse(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Request body is missing or malformed");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + ex.getName() + "'");
    }

    private ResponseEntity<ApiErrorResponse> buildErrorResponse(HttpStatus status, String message) {
        ApiErrorResponse body = new ApiErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                message,
                Instant.now(clock)
        );
        return ResponseEntity.status(status).body(body);
    }
}
