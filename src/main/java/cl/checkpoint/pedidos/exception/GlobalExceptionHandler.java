package cl.checkpoint.pedidos.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce las excepciones de la capa web a respuestas JSON con el codigo HTTP adecuado
 * (400 datos invalidos, 404 no encontrado, 409 conflicto de negocio).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacion(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> campos.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ErrorResponse body = new ErrorResponse(Instant.now(), 400, "Bad Request",
                "La solicitud tiene datos invalidos", req.getRequestURI(), campos);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> jsonInvalido(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es un JSON valido", req);
    }

    @ExceptionHandler({ MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class })
    public ResponseEntity<ErrorResponse> parametroInvalido(Exception ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "Parametro de la solicitud ausente o con formato invalido", req);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> negocio(ResponseStatusException ex, HttpServletRequest req) {
        return error(ex.getStatusCode(), ex.getReason(), req);
    }

    private ResponseEntity<ErrorResponse> error(HttpStatusCode status, String mensaje, HttpServletRequest req) {
        HttpStatus s = HttpStatus.resolve(status.value());
        String nombre = s != null ? s.getReasonPhrase() : String.valueOf(status.value());
        return ResponseEntity.status(status).body(ErrorResponse.of(status.value(), nombre, mensaje, req.getRequestURI()));
    }
}
