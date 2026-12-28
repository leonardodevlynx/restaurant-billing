package com.facturation.restaurant.infrastructure.adapter.in.rest.advice;

import com.facturation.restaurant.application.dto.response.ErrorResponse;
import com.facturation.restaurant.domain.exception.ConsultaLimiteExcedidoException;
import com.facturation.restaurant.domain.exception.ConsultaNoDisponibleException;
import com.facturation.restaurant.domain.exception.CredencialesInvalidasException;
import com.facturation.restaurant.domain.exception.DemasiadosIntentosException;
import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.exception.PedidoNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PedidoNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePedidoNotFound(PedidoNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(ex.getCodigo(), ex.getMessage(), HttpStatus.NOT_FOUND.value());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(ConsultaNoDisponibleException.class)
    public ResponseEntity<ErrorResponse> handleConsultaNoDisponible(ConsultaNoDisponibleException ex) {
        ErrorResponse error = new ErrorResponse(ex.getCodigo(), ex.getMessage(), HttpStatus.SERVICE_UNAVAILABLE.value());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
    }

    @ExceptionHandler(ConsultaLimiteExcedidoException.class)
    public ResponseEntity<ErrorResponse> handleConsultaLimiteExcedido(ConsultaLimiteExcedidoException ex) {
        ErrorResponse error = new ErrorResponse(ex.getCodigo(), ex.getMessage(), HttpStatus.TOO_MANY_REQUESTS.value());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error);
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponse> handleCredencialesInvalidas(CredencialesInvalidasException ex) {
        ErrorResponse error = new ErrorResponse(ex.getCodigo(), ex.getMessage(), HttpStatus.UNAUTHORIZED.value());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @ExceptionHandler(DemasiadosIntentosException.class)
    public ResponseEntity<ErrorResponse> handleDemasiadosIntentos(DemasiadosIntentosException ex) {
        ErrorResponse error = new ErrorResponse(ex.getCodigo(), ex.getMessage(), HttpStatus.TOO_MANY_REQUESTS.value());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleNoAutenticado(AuthenticationException ex) {
        ErrorResponse error = new ErrorResponse("NO_AUTENTICADO",
                "Inicia sesión para continuar", HttpStatus.UNAUTHORIZED.value());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccesoDenegado(AccessDeniedException ex) {
        ErrorResponse error = new ErrorResponse("ACCESO_DENEGADO",
                "Tu usuario no tiene permiso para esta acción", HttpStatus.FORBIDDEN.value());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ErrorResponse> handleDomainException(DomainException ex) {
        ErrorResponse error = new ErrorResponse(ex.getCodigo(), ex.getMessage(), HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errores.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errores);
    }

    // JSON mal formado, enum inexistente, UUID inválido o parámetro ausente: error del cliente, no del servidor
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleSolicitudInvalida(Exception ex) {
        ErrorResponse error = new ErrorResponse("SOLICITUD_INVALIDA",
                "La solicitud tiene un formato inválido", HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Error inesperado", ex);
        ErrorResponse error = new ErrorResponse("ERROR_INTERNO", "Ocurrió un error inesperado", HttpStatus.INTERNAL_SERVER_ERROR.value());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}