package cl.duoc.tickets.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * EFT: evento organizado por la empresa, con su nombre, fecha y precio de la entrada.
 * Tabla EVENTOS en Oracle Cloud.
 */
@Entity
@Table(name = "EVENTOS")
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false)
    private LocalDateTime fecha;

    /** Precio unitario de la entrada (CLP). */
    @Column(nullable = false)
    private Integer precio;

    @Column(length = 150)
    private String lugar;

    @Column(nullable = false)
    private Integer entradasDisponibles;

    private LocalDateTime fechaCreacion;

    @PrePersist
    void alCrear() {
        fechaCreacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer precio) { this.precio = precio; }
    public String getLugar() { return lugar; }
    public void setLugar(String lugar) { this.lugar = lugar; }
    public Integer getEntradasDisponibles() { return entradasDisponibles; }
    public void setEntradasDisponibles(Integer entradasDisponibles) { this.entradasDisponibles = entradasDisponibles; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}
