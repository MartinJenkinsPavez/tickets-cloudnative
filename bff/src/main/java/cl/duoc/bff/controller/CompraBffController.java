package cl.duoc.bff.controller;

import cl.duoc.bff.client.TicketsClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static cl.duoc.bff.client.TicketsClient.params;

/**
 * Compra de entradas.
 * POST /api/compras es el endpoint PRODUCTOR: la compra se registra y su mensaje
 * se publica en la cola 1 de RabbitMQ. Responde con el resumen de la compra.
 */
@RestController
@RequestMapping("/api/compras")
public class CompraBffController {

    private final TicketsClient tickets;

    public CompraBffController(TicketsClient tickets) {
        this.tickets = tickets;
    }

    /** Body: { "eventoId": 1, "cantidad": 2, "usuario": "cliente@correo.cl" } */
    @PostMapping
    public ResponseEntity<byte[]> comprar(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                          @RequestBody String compra,
                                          @RequestParam(required = false) String simularError) {
        return tickets.post("/compras", token, params("simularError", simularError), compra);
    }

    @GetMapping
    public ResponseEntity<byte[]> listar(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                         @RequestParam(required = false) String usuario) {
        return tickets.get("/compras", token, params("usuario", usuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> obtener(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                          @PathVariable Long id) {
        return tickets.get("/compras/" + id, token, null);
    }

    /** Comprobante de la compra almacenado en Amazon S3. */
    @GetMapping("/{id}/comprobante")
    public ResponseEntity<byte[]> comprobante(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                              @PathVariable Long id) {
        return tickets.get("/compras/" + id + "/comprobante", token, null);
    }
}
