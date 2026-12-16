package cl.duoc.tickets.controller;

import cl.duoc.tickets.dto.EventoRequest;
import cl.duoc.tickets.model.Evento;
import cl.duoc.tickets.service.EventoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** EFT: eventos disponibles para la venta de entradas (nombre, fecha y precio). */
@RestController
@RequestMapping("/eventos")
public class EventoController {

    private final EventoService service;

    public EventoController(EventoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Evento> listar(@RequestParam(defaultValue = "false") boolean soloDisponibles) {
        return service.listar(soloDisponibles);
    }

    @GetMapping("/{id}")
    public Evento obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<Evento> crear(@Valid @RequestBody EventoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(req));
    }

    @PutMapping("/{id}")
    public Evento actualizar(@PathVariable Long id, @Valid @RequestBody EventoRequest req) {
        return service.actualizar(id, req);
    }
}
