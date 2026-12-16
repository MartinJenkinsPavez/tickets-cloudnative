package cl.duoc.tickets.dto;

import cl.duoc.tickets.model.Ticket;

import java.time.LocalDateTime;
import java.util.UUID;

/** Mensaje que el productor publica en la cola 1 cada vez que cambia un ticket. */
public record TicketMensaje(
        String messageId,
        String operacion,      // CREAR, ACTUALIZAR, ELIMINAR
        Long ticketId,
        String evento,
        String usuario,
        Integer precio,
        String estado,
        String asiento,
        String s3Key,
        LocalDateTime fecha,
        boolean simularError   // solo para demostrar el manejo de errores (cola 2)
) {
    public static TicketMensaje de(Ticket t, String operacion, boolean simularError) {
        return new TicketMensaje(
                UUID.randomUUID().toString(),
                operacion,
                t.getId(),
                t.getEvento(),
                t.getUsuario(),
                t.getPrecio(),
                t.getEstado() == null ? null : t.getEstado().name(),
                t.getAsiento(),
                t.getS3Key(),
                LocalDateTime.now(),
                simularError);
    }
}
