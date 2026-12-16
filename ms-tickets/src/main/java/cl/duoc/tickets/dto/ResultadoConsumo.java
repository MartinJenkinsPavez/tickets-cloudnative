package cl.duoc.tickets.dto;

import cl.duoc.tickets.model.TicketProcesado;

import java.util.List;

/** Respuesta del endpoint que consume la cola 1. */
public record ResultadoConsumo(
        int leidos,
        int guardadosEnOracle,
        int enviadosACola2,
        List<TicketProcesado> guardados,
        List<String> errores
) {}
