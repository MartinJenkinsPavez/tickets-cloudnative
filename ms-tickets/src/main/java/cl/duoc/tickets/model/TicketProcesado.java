package cl.duoc.tickets.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Tabla nueva en Oracle Cloud (distinta a la tabla TICKETS):
 * guarda cada mensaje consumido desde la cola 1.
 */
@Entity
@Table(name = "TICKETS_PROCESADOS")
public class TicketProcesado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String messageId;

    @Column(nullable = false, length = 20)
    private String operacion;

    private Long ticketId;
    private String evento;
    private String usuario;
    private Integer precio;
    @Column(length = 20)
    private String estado;
    private String asiento;
    private String s3Key;
    private LocalDateTime fechaMensaje;
    private LocalDateTime fechaProcesado;

    // EFT: datos de la compra de entradas (operacion COMPRA)
    private Long compraId;
    private Integer cantidad;
    private Long total;

    @PrePersist
    void alGuardar() {
        fechaProcesado = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public String getOperacion() { return operacion; }
    public void setOperacion(String operacion) { this.operacion = operacion; }
    public Long getTicketId() { return ticketId; }
    public void setTicketId(Long ticketId) { this.ticketId = ticketId; }
    public String getEvento() { return evento; }
    public void setEvento(String evento) { this.evento = evento; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer precio) { this.precio = precio; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getAsiento() { return asiento; }
    public void setAsiento(String asiento) { this.asiento = asiento; }
    public String getS3Key() { return s3Key; }
    public void setS3Key(String s3Key) { this.s3Key = s3Key; }
    public LocalDateTime getFechaMensaje() { return fechaMensaje; }
    public void setFechaMensaje(LocalDateTime fechaMensaje) { this.fechaMensaje = fechaMensaje; }
    public LocalDateTime getFechaProcesado() { return fechaProcesado; }
    public Long getCompraId() { return compraId; }
    public void setCompraId(Long compraId) { this.compraId = compraId; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public Long getTotal() { return total; }
    public void setTotal(Long total) { this.total = total; }
}
