package cl.checkpoint.pedidos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CambioEstadoRequest(
        @NotBlank
        @Pattern(regexp = "RECIBIDO|EN_COLA|EN_PREPARACION|RECHAZADO|ENTREGADO",
                message = "Estado no valido") String estado) {
}
