package cl.duoc.bff.controller;

import cl.duoc.bff.client.TicketsClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static cl.duoc.bff.client.TicketsClient.params;

/** Eventos disponibles: listar (Cliente/Admin) y agregar o modificar (Admin). */
@RestController
@RequestMapping("/api/eventos")
public class EventoBffController {

    private final TicketsClient tickets;

    public EventoBffController(TicketsClient tickets) {
        this.tickets = tickets;
    }

    @GetMapping
    public ResponseEntity<byte[]> listar(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                         @RequestParam(required = false) String soloDisponibles) {
        return tickets.get("/eventos", token, params("soloDisponibles", soloDisponibles));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> obtener(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                          @PathVariable Long id) {
        return tickets.get("/eventos/" + id, token, null);
    }

    @PostMapping
    public ResponseEntity<byte[]> crear(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                        @RequestBody String evento) {
        return tickets.post("/eventos", token, null, evento);
    }

    @PutMapping("/{id}")
    public ResponseEntity<byte[]> actualizar(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                             @PathVariable Long id, @RequestBody String evento) {
        return tickets.put("/eventos/" + id, token, evento);
    }
}
