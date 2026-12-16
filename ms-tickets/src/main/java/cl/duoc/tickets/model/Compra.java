package cl.duoc.tickets.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** EFT: compra de entradas para un evento. Tabla COMPRAS en Oracle Cloud. */
@Entity
@Table(name = "COMPRAS")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "EVENTO_ID", nullable = false)
    private Evento evento;

    @Column(nullable = false)
    private String usuario;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private Integer precioUnitario;

    @Column(nullable = false)
    private Long total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCompra estado;

    private LocalDateTime fechaCompra;

    /** Ruta del comprobante en el bucket S3. */
    private String s3Key;

    @PrePersist
    void alCrear() {
        fechaCompra = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public Integer getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(Integer precioUnitario) { this.precioUnitario = precioUnitario; }
    public Long getTotal() { return total; }
    public void setTotal(Long total) { this.total = total; }
    public EstadoCompra getEstado() { return estado; }
    public void setEstado(EstadoCompra estado) { this.estado = estado; }
    public LocalDateTime getFechaCompra() { return fechaCompra; }
    public String getS3Key() { return s3Key; }
    public void setS3Key(String s3Key) { this.s3Key = s3Key; }
}
