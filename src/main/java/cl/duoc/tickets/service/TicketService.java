package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.EstadisticaEvento;
import cl.duoc.tickets.dto.TicketRequest;
import cl.duoc.tickets.model.EstadoTicket;
import cl.duoc.tickets.model.Ticket;
import cl.duoc.tickets.repository.TicketRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TicketService {

    private final TicketRepository repo;

    public TicketService(TicketRepository repo) {
        this.repo = repo;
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
                        HttpStatus.NOT_FOUND, "Ticket no encontrado: " + id));
    }

    public Ticket actualizar(Long id, TicketRequest req) {
        Ticket t = obtener(id);
        copiarDatos(req, t);
        return repo.save(t);
    }

    public void eliminar(Long id) {
        Ticket t = obtener(id);
        repo.delete(t);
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
}