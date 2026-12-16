package cl.duoc.tickets.dto;

/** Cantidad de mensajes pendientes en cada cola. */
public record EstadoColas(
        String cola1,
        long mensajesCola1,
        String cola2,
        long mensajesCola2
) {}
