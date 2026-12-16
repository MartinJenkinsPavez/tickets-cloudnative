package cl.duoc.tickets.repository;

import cl.duoc.tickets.model.Evento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Long> {
    List<Evento> findAllByOrderByFechaAsc();
    List<Evento> findByFechaAfterOrderByFechaAsc(LocalDateTime fecha);
}
