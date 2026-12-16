package cl.duoc.tickets.dto;

import cl.duoc.tickets.model.Compra;
import cl.duoc.tickets.model.Ticket;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Mensaje que el productor publica en la cola 1.
 *  - Tickets: cada vez que se crea, modifica o elimina un ticket (CREAR, ACTUALIZAR, ELIMINAR).
 *  - EFT: cada vez que un cliente compra entradas (COMPRA).
 */
public record TicketMensaje(
        String messageId,
        String operacion,      // CREAR, ACTUALIZAR, ELIMINAR, COMPRA
        Long ticketId,
        String evento,
        String usuario,
        Integer precio,        // en una compra: precio unitario
        String estado,
        String asiento,
        String s3Key,
        LocalDateTime fecha,
        boolean simularError,  // solo para demostrar el manejo de errores (cola 2)
        Long compraId,         // EFT: datos de la compra
        Integer cantidad,
        Long total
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
                simularError,
                null, null, null);
    }

    public static TicketMensaje deCompra(Compra c, boolean simularError) {
        return new TicketMensaje(
                UUID.randomUUID().toString(),
                "COMPRA",
                null,
                c.getEvento().getNombre(),
                c.getUsuario(),
                c.getPrecioUnitario(),
                c.getEstado().name(),
                null,
                c.getS3Key(),
                LocalDateTime.now(),
                simularError,
                c.getId(),
                c.getCantidad(),
                c.getTotal());
    }
}
