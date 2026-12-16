package cl.duoc.tickets.model;

/**
 * Estado de una compra de entradas:
 *  PENDIENTE  : la compra se registro y su mensaje esta en la cola 1.
 *  CONFIRMADA : el consumidor proceso el mensaje y lo guardo en Oracle.
 *  RECHAZADA  : el mensaje fallo y quedo en la cola 2 (errores).
 */
public enum EstadoCompra {
    PENDIENTE,
    CONFIRMADA,
    RECHAZADA
}
