package cl.duoc.tickets.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

/** Datos para agregar o modificar un evento. La fecha va en formato ISO: 2027-01-20T21:00:00 */
public record EventoRequest(
        @NotBlank @Size(max = 150) String nombre,
        @NotNull @Future LocalDateTime fecha,
        @NotNull @Positive Integer precio,
        @Size(max = 150) String lugar,
        @NotNull @PositiveOrZero Integer entradasDisponibles
) {}
