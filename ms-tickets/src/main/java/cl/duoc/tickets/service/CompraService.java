package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.CompraRequest;
import cl.duoc.tickets.dto.ResumenCompra;
import cl.duoc.tickets.dto.TicketMensaje;
import cl.duoc.tickets.messaging.TicketProductor;
import cl.duoc.tickets.model.Compra;
import cl.duoc.tickets.model.EstadoCompra;
import cl.duoc.tickets.model.Evento;
import cl.duoc.tickets.repository.CompraRepository;
import cl.duoc.tickets.util.Textos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * EFT: compra de entradas.
 *  1. Valida el evento y las entradas disponibles.
 *  2. Guarda la compra en Oracle (estado PENDIENTE) con precio unitario y total.
 *  3. Sube el comprobante a Amazon S3.
 *  4. Publica el mensaje en la cola 1 (si falla, queda en la cola 2).
 */
@Service
public class CompraService {

    private static final Logger log = LoggerFactory.getLogger(CompraService.class);
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final CompraRepository repo;
    private final EventoService eventos;
    private final S3Service s3Service;
    private final TicketProductor productor;

    public CompraService(CompraRepository repo, EventoService eventos,
                         S3Service s3Service, TicketProductor productor) {
        this.repo = repo;
        this.eventos = eventos;
        this.s3Service = s3Service;
        this.productor = productor;
    }

    @Transactional
    public ResumenCompra comprar(CompraRequest req, boolean simularError) {
        Evento evento = eventos.obtener(req.eventoId());
        if (evento.getFecha().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "EL EVENTO " + evento.getNombre() + " YA SE REALIZO");
        }
        if (evento.getEntradasDisponibles() < req.cantidad()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "SOLO QUEDAN " + evento.getEntradasDisponibles() + " ENTRADAS PARA " + evento.getNombre());
        }
        evento.setEntradasDisponibles(evento.getEntradasDisponibles() - req.cantidad());
        eventos.guardar(evento);

        Compra c = new Compra();
        c.setEvento(evento);
        c.setUsuario(req.usuario());
        c.setCantidad(req.cantidad());
        c.setPrecioUnitario(evento.getPrecio());
        c.setTotal((long) evento.getPrecio() * req.cantidad());
        c.setEstado(EstadoCompra.PENDIENTE);
        c = repo.save(c);

        subirComprobanteSinFallar(c);

        String cola = productor.publicar(TicketMensaje.deCompra(c, simularError));
        if (!"cola1".equals(cola)) {
            c.setEstado(EstadoCompra.RECHAZADA);
        }
        c = repo.save(c);
        return ResumenCompra.de(c, cola);
    }

    public List<ResumenCompra> listar(String usuario) {
        List<Compra> compras = (usuario != null)
                ? repo.findByUsuarioOrderByIdDesc(usuario)
                : repo.findAllByOrderByIdDesc();
        return compras.stream().map(c -> ResumenCompra.de(c, null)).toList();
    }

    public ResumenCompra resumen(Long id) {
        return ResumenCompra.de(obtener(id), null);
    }

    public Compra obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "NO SE ENCUENTRA LA COMPRA NUMERO: " + id));
    }

    /** Descarga el comprobante desde S3 (si no estaba subido, lo sube primero). */
    public byte[] descargarComprobante(Long id) {
        Compra c = obtener(id);
        if (c.getS3Key() == null) {
            subirComprobante(c);
            repo.save(c);
        }
        return s3Service.descargar(c.getS3Key());
    }

    private void subirComprobanteSinFallar(Compra c) {
        try {
            subirComprobante(c);
        } catch (ResponseStatusException e) {
            log.warn("No se pudo subir el comprobante de la compra {} a S3: {}", c.getId(), e.getReason());
        }
    }

    private void subirComprobante(Compra c) {
        String key = "compras/" + Textos.slug(c.getEvento().getNombre()) + "/" + c.getUsuario()
                + "/compra-" + c.getId() + ".txt";
        s3Service.subir(key, generarComprobante(c), "text/plain; charset=utf-8");
        c.setS3Key(key);
    }

    private byte[] generarComprobante(Compra c) {
        Evento e = c.getEvento();
        String texto = """
                ==========================================
                         COMPROBANTE DE COMPRA #%d
                ==========================================
                Evento:          %s
                Fecha evento:    %s
                Lugar:           %s
                ------------------------------------------
                Cliente:         %s
                Entradas:        %d
                Precio unitario: $%,d
                TOTAL:           $%,d
                ------------------------------------------
                Fecha compra:    %s
                ==========================================
                """.formatted(c.getId(), e.getNombre(), e.getFecha().format(FORMATO),
                e.getLugar() == null ? "-" : e.getLugar(),
                c.getUsuario(), c.getCantidad(), c.getPrecioUnitario(), c.getTotal(),
                c.getFechaCompra() == null ? "-" : c.getFechaCompra().format(FORMATO));
        return texto.getBytes(StandardCharsets.UTF_8);
    }
}
