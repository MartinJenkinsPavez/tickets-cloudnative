package cl.duoc.tickets.dto;
import cl.duoc.tickets.model.EstadoTicket;
import jakarta.validation.constraints.*;

public record TicketRequest 
        (
        @NotBlank String evento,
        @NotBlank @Email String usuario,
        @NotNull @PositiveOrZero Integer precio,
        @NotNull EstadoTicket estado,
        String asiento
        )
{}
