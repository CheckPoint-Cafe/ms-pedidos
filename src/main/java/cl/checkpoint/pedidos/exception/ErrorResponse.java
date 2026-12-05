package cl.checkpoint.pedidos.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/** Cuerpo JSON uniforme para todas las respuestas de error de la API. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(Instant timestamp, int status, String error, String mensaje, String path,
        Map<String, String> campos) {

    public static ErrorResponse of(int status, String error, String mensaje, String path) {
        return new ErrorResponse(Instant.now(), status, error, mensaje, path, null);
    }
}
