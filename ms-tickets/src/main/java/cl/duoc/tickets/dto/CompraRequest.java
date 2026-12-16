package cl.duoc.tickets.dto;

import jakarta.validation.constraints.*;

/** El cliente selecciona un evento y la cantidad de entradas. */
public record CompraRequest(
        @NotNull Long eventoId,
        @NotNull @Min(1) @Max(10) Integer cantidad,
        @NotBlank @Email String usuario
) {}
