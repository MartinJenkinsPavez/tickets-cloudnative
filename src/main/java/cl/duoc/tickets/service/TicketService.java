package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.EstadisticaEvento;
import cl.duoc.tickets.dto.TicketRequest;
import cl.duoc.tickets.model.EstadoTicket;
import cl.duoc.tickets.model.Ticket;
import cl.duoc.tickets.repository.TicketRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.stream.Collectors;
@Service
public class TicketService {

    private final TicketRepository repo;
    private final S3Service s3Service;

    public TicketService(TicketRepository repo, S3Service s3Service) {
        this.repo = repo;
        this.s3Service = s3Service;
    }

    public Ticket crear(TicketRequest req) {
        Ticket t = new Ticket();
        copiarDatos(req, t);
        return repo.save(t);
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
        if (guardado.getS3Key() != null) {return subirAS3(guardado.getId());}
        return repo.save(t);
    }

    public void eliminar(Long id) {
        Ticket t = obtener(id);
        if (t.getS3Key() != null) {s3Service.eliminar(t.getS3Key());}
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