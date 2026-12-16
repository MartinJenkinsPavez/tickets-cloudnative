package cl.duoc.tickets.dto;

import cl.duoc.tickets.model.Compra;
import cl.duoc.tickets.model.Evento;

import java.time.LocalDateTime;

/**
 * Resumen que recibe el cliente al comprar: detalles del evento,
 * numero de entradas, precio unitario y total.
 */
public record ResumenCompra(
        Long compraId,
        DetalleEvento evento,
        String usuario,
        int cantidadEntradas,
        int precioUnitario,
        long total,
        String estado,
        LocalDateTime fechaCompra,
        String comprobanteS3,
        String colaDestino
) {
    public record DetalleEvento(Long id, String nombre, LocalDateTime fecha, String lugar) {
        static DetalleEvento de(Evento e) {
            return new DetalleEvento(e.getId(), e.getNombre(), e.getFecha(), e.getLugar());
        }
    }

    public static ResumenCompra de(Compra c, String colaDestino) {
        return new ResumenCompra(
                c.getId(),
                DetalleEvento.de(c.getEvento()),
                c.getUsuario(),
                c.getCantidad(),
                c.getPrecioUnitario(),
                c.getTotal(),
                c.getEstado().name(),
                c.getFechaCompra(),
                c.getS3Key(),
                colaDestino);
    }
}
