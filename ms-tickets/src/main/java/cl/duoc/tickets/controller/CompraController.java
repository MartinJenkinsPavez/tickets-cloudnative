package cl.duoc.tickets.controller;

import cl.duoc.tickets.dto.CompraRequest;
import cl.duoc.tickets.dto.ResumenCompra;
import cl.duoc.tickets.service.CompraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** EFT: el cliente selecciona un evento, la cantidad de entradas y recibe el resumen de su compra. */
@RestController
@RequestMapping("/compras")
public class CompraController {

    private final CompraService service;

    public CompraController(CompraService service) {
        this.service = service;
    }

    /** Compra entradas. ?simularError=true fuerza un fallo al consumir el mensaje (para probar la cola 2). */
    @PostMapping
    public ResponseEntity<ResumenCompra> comprar(@Valid @RequestBody CompraRequest req,
                                                 @RequestParam(defaultValue = "false") boolean simularError) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.comprar(req, simularError));
    }

    @GetMapping
    public List<ResumenCompra> listar(@RequestParam(required = false) String usuario) {
        return service.listar(usuario);
    }

    @GetMapping("/{id}")
    public ResumenCompra obtener(@PathVariable Long id) {
        return service.resumen(id);
    }

    /** Descarga el comprobante de la compra guardado en Amazon S3. */
    @GetMapping("/{id}/comprobante")
    public ResponseEntity<byte[]> comprobante(@PathVariable Long id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"compra-" + id + ".txt\"")
                .contentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8))
                .body(service.descargarComprobante(id));
    }
}
