package cl.duoc.tickets.service;

import cl.duoc.tickets.dto.EventoRequest;
import cl.duoc.tickets.model.Evento;
import cl.duoc.tickets.repository.EventoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventoService {

    private final EventoRepository repo;

    public EventoService(EventoRepository repo) {
        this.repo = repo;
    }

    /** Lista los eventos ordenados por fecha. Con soloDisponibles=true muestra solo los proximos. */
    public List<Evento> listar(boolean soloDisponibles) {
        return soloDisponibles
                ? repo.findByFechaAfterOrderByFechaAsc(LocalDateTime.now())
                : repo.findAllByOrderByFechaAsc();
    }

    public Evento obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "NO SE ENCUENTRA EL EVENTO NUMERO: " + id));
    }

    public Evento crear(EventoRequest req) {
        Evento e = new Evento();
        copiarDatos(req, e);
        return repo.save(e);
    }

    public Evento actualizar(Long id, EventoRequest req) {
        Evento e = obtener(id);
        copiarDatos(req, e);
        return repo.save(e);
    }

    public Evento guardar(Evento e) {
        return repo.save(e);
    }

    private void copiarDatos(EventoRequest req, Evento e) {
        e.setNombre(req.nombre().trim());
        e.setFecha(req.fecha());
        e.setPrecio(req.precio());
        e.setLugar(req.lugar());
        e.setEntradasDisponibles(req.entradasDisponibles());
    }
}
