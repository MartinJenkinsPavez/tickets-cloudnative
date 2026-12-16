package cl.duoc.tickets.dto;

public record EstadisticaEvento (
    String evento,
    long totalTickets,
    long vendidos,
    long reservados,
    long montoVentas
)
    
{}
