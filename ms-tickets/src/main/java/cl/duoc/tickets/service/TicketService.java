package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.EstadisticaEvento;
import cl.duoc.tickets.dto.TicketMensaje;
import cl.duoc.tickets.dto.TicketRequest;
import cl.duoc.tickets.messaging.TicketProductor;
import cl.duoc.tickets.model.EstadoTicket;
import cl.duoc.tickets.model.Ticket;
import cl.duoc.tickets.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
@Service
public class TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository repo;
    private final S3Service s3Service;
    private final TicketProductor productor;

    public TicketService(TicketRepository repo, S3Service s3Service, TicketProductor productor) {
        this.repo = repo;
        this.s3Service = s3Service;
        this.productor = productor;
    }

    /**
     * Genera el ticket: lo guarda, sube su archivo a S3 automaticamente y
     * envia el mensaje a la cola 1 (o a la cola 2 si falla).
     */
    public Ticket crear(TicketRequest req, boolean simularError) {
        Ticket t = new Ticket();
        copiarDatos(req, t);
        t = repo.save(t);
        t = subirAS3SinFallar(t);
        t.setColaDestino(productor.publicar(TicketMensaje.de(t, "CREAR", simularError)));
        return t;
    }

    private Ticket subirAS3SinFallar(Ticket t) {
        try {
            return subirAS3(t.getId());
        } catch (ResponseStatusException e) {
            log.warn("No se pudo subir automaticamente el ticket {} a S3: {}", t.getId(), e.getReason());
            return t;
        }
    }

    public List<Ticket> listar(String usuario, String evento) {
        if (usuario != null && evento != null) return repo.findByUsuarioAndEvento(usuario, evento);
        if (usuario != null) return repo.findByUsuario(usuario);
        if (evento != null) return repo.findByEvento(evento);
        return repo.findAll();
    }

    public Ticket obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "NO SE ENCUENTRA EL TICKET NUMERO: " + id));
    }

    public Ticket actualizar(Long id, TicketRequest req) {
        Ticket t = obtener(id);
        copiarDatos(req, t);
        Ticket guardado = repo.save(t);
        guardado = subirAS3SinFallar(guardado);   // regenera el archivo en S3
        guardado.setColaDestino(productor.publicar(TicketMensaje.de(guardado, "ACTUALIZAR", false)));
        return guardado;
    }

    public void eliminar(Long id) {
        Ticket t = obtener(id);
        if (t.getS3Key() != null) {s3Service.eliminar(t.getS3Key());}
        productor.publicar(TicketMensaje.de(t, "ELIMINAR", false));
        repo.delete(t);
    }
    public Ticket subirAS3(Long id) {
        Ticket t = obtener(id);
        String nuevaKey = construirKey(t);
        s3Service.subir(nuevaKey, generarContenido(t), "text/plain; charset=utf-8");
        if (t.getS3Key() != null && !t.getS3Key().equals(nuevaKey)) {s3Service.eliminar(t.getS3Key());}
        t.setS3Key(nuevaKey);
        return repo.save(t);
    }

    public byte[] descargarDeS3(Long id) {
        Ticket t = obtener(id);
        if (t.getS3Key() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "AUN NO SE SUBE EL TICKET " +id);
        }
        return s3Service.descargar(t.getS3Key());
    }

    /** Descarga en un .zip todos los tickets de un usuario y/o evento desde S3. */
    public byte[] descargarZip(String usuario, String evento) {
        if (usuario == null && evento == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "DEBE INDICAR usuario Y/O evento");
        }
        List<Ticket> tickets = listar(usuario, evento);
        if (tickets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "NO HAY TICKETS PARA LOS FILTROS INDICADOS");
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Ticket t : tickets) {
                if (t.getS3Key() == null) {
                    t = subirAS3(t.getId());   // si aun no estaba en S3, se sube ahora
                }
                byte[] contenido = s3Service.descargar(t.getS3Key());
                zip.putNextEntry(new ZipEntry(t.getS3Key().replace("tickets/", "")));
                zip.write(contenido);
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR AL GENERAR EL ZIP");
        }
        return bytes.toByteArray();
    }

    public List<EstadisticaEvento> estadisticas(String evento) {
        List<Ticket> tickets = (evento != null) ? repo.findByEvento(evento) : repo.findAll();

        return tickets.stream()
                .collect(Collectors.groupingBy(Ticket::getEvento))
                .entrySet().stream()
                .map(e -> {
                    List<Ticket> lista = e.getValue();
                    long vendidos = lista.stream().filter(t -> t.getEstado() == EstadoTicket.VENDIDO).count();
                    long reservados = lista.stream().filter(t -> t.getEstado() == EstadoTicket.RESERVADO).count();
                    long monto = lista.stream()
                            .filter(t -> t.getEstado() == EstadoTicket.VENDIDO)
                            .mapToLong(Ticket::getPrecio).sum();
                    return new EstadisticaEvento(e.getKey(), lista.size(), vendidos, reservados, monto);
                })
                .toList();
        }


    private void copiarDatos(TicketRequest req, Ticket t) {
        t.setEvento(req.evento());
        t.setUsuario(req.usuario());
        t.setPrecio(req.precio());
        t.setEstado(req.estado());
        t.setAsiento(req.asiento());
    }
    private String construirKey(Ticket t) {
        String evento = Normalizer.normalize(t.getEvento(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return "tickets/" + evento + "/" + t.getUsuario() + "/ticket-" + t.getId() + ".txt";
    }
private byte[] generarContenido(Ticket t) {
        String texto = """
                -----------_________-------------
                TICKET #%d
                Evento:  %s
                Usuario: %s
                Asiento: %s
                Precio:  $%d
                Estado:  %s
                Fecha:   %s
                ------------___________------------
                """.formatted(t.getId(), t.getEvento(), t.getUsuario(),
                t.getAsiento() == null ? "-" : t.getAsiento(),
                t.getPrecio(), t.getEstado(), t.getFechaCreacion());
        return texto.getBytes(StandardCharsets.UTF_8);
    }

}