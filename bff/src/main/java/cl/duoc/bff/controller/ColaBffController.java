package cl.duoc.bff.controller;

import cl.duoc.bff.client.TicketsClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

import static cl.duoc.bff.client.TicketsClient.params;

/**
 * Orquestacion de las colas RabbitMQ (solo Admin).
 * POST /api/colas/consumir es el endpoint CONSUMIDOR: procesa los mensajes de la cola 1
 * (los guarda en Oracle y confirma las compras) y luego consulta el estado de ambas colas,
 * devolviendo todo en una sola respuesta.
 */
@RestController
@RequestMapping("/api/colas")
public class ColaBffController {

    private final TicketsClient tickets;

    public ColaBffController(TicketsClient tickets) {
        this.tickets = tickets;
    }

    @PostMapping("/consumir")
    public ResponseEntity<?> consumir(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                      @RequestParam(required = false) String max) {
        ResponseEntity<byte[]> consumo = tickets.post("/cola/consumir", token, params("max", max), null);
        if (!consumo.getStatusCode().is2xxSuccessful()) {
            return consumo;
        }
        ResponseEntity<byte[]> estado = tickets.get("/cola/estado", token, null);
        String json = "{\"consumo\":" + texto(consumo)
                + ",\"estadoColas\":" + (estado.getStatusCode().is2xxSuccessful() ? texto(estado) : "null") + "}";
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json);
    }

    @GetMapping("/estado")
    public ResponseEntity<byte[]> estado(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
        return tickets.get("/cola/estado", token, null);
    }

    /** Mensajes ya consumidos y guardados en la tabla TICKETS_PROCESADOS de Oracle. */
    @GetMapping("/procesados")
    public ResponseEntity<byte[]> procesados(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
        return tickets.get("/cola/procesados", token, null);
    }

    private static String texto(ResponseEntity<byte[]> r) {
        return r.getBody() == null ? "null" : new String(r.getBody(), StandardCharsets.UTF_8);
    }
}
