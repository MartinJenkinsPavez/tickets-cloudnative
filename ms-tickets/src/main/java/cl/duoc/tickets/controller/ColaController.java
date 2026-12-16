package cl.duoc.tickets.controller;

import cl.duoc.tickets.dto.EstadoColas;
import cl.duoc.tickets.dto.ResultadoConsumo;
import cl.duoc.tickets.messaging.TicketConsumidor;
import cl.duoc.tickets.model.TicketProcesado;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Endpoints de las colas RabbitMQ. */
@RestController
@RequestMapping("/cola")
public class ColaController {

    private final TicketConsumidor consumidor;

    public ColaController(TicketConsumidor consumidor) {
        this.consumidor = consumidor;
    }

    /** Endpoint adicional: consume los mensajes de la cola 1 y los guarda en Oracle Cloud. */
    @PostMapping("/consumir")
    public ResultadoConsumo consumir(@RequestParam(defaultValue = "100") int max) {
        return consumidor.consumirCola1(Math.max(1, Math.min(max, 500)));
    }

    /** Registros guardados en la tabla TICKETS_PROCESADOS de Oracle. */
    @GetMapping("/procesados")
    public List<TicketProcesado> procesados() {
        return consumidor.listarProcesados();
    }

    /** Mensajes pendientes en la cola 1 y en la cola 2 (errores). */
    @GetMapping("/estado")
    public EstadoColas estado() {
        return consumidor.estado();
    }
}
