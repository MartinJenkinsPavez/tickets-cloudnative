package cl.duoc.tickets.repository;

import cl.duoc.tickets.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByUsuario(String usuario);
    List<Ticket> findByEvento(String evento);
    List<Ticket> findByUsuarioAndEvento(String usuario, String evento);
}