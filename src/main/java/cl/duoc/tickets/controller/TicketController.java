package cl.duoc.tickets.controller;

import cl.duoc.tickets.dto.EstadisticaEvento;
import cl.duoc.tickets.dto.TicketRequest;
import cl.duoc.tickets.model.Ticket;
import cl.duoc.tickets.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Ticket> crear(@Valid @RequestBody TicketRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(req));
    }

    @GetMapping
    public List<Ticket> listar(@RequestParam(required = false) String usuario,
                               @RequestParam(required = false) String evento) {
        return service.listar(usuario, evento);
    }

    @GetMapping("/estadisticas")
    public List<EstadisticaEvento> estadisticas(@RequestParam(required = false) String evento) {
        return service.estadisticas(evento);
    }

    @GetMapping("/{id}")
    public Ticket obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public Ticket actualizar(@PathVariable Long id, @Valid @RequestBody TicketRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}