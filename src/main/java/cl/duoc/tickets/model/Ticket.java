package cl.duoc.tickets.model;
import jakarta.persistence.*; //¿Por que usar Jakarta Persistence?
import java.time.LocalDateTime;
@Entity                     //¿Que era el Entity?
@Table (name ="tickets") //¿Table?
public class Ticket {
    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String evento;
    @Column(nullable = false)
    private String usuario;
    @Column(nullable = false)
    private Integer precio;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoTicket estado;
    private String asiento;
    private LocalDateTime fechaCreacion;
    private String s3Key; //¿¿??

    @PrePersist
    void alCrear() {
        fechaCreacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getEvento() { return evento; }
    public void setEvento(String evento) { this.evento = evento; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer precio) { this.precio = precio; }
    public EstadoTicket getEstado() { return estado; }
    public void setEstado(EstadoTicket estado) { this.estado = estado; }
    public String getAsiento() { return asiento; }
    public void setAsiento(String asiento) { this.asiento = asiento; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public String getS3Key() { return s3Key; }
    public void setS3Key(String s3Key) { this.s3Key = s3Key; }
}
