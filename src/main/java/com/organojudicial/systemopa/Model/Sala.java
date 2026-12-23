package com.organojudicial.systemopa.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/** Sala de audiencias. */
@Entity
@Table(name = "Salas")
public class Sala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El código de la sala es obligatorio")
    @Column(unique = true, nullable = false)
    private String codigo;

    @NotBlank(message = "El nombre de la sala es obligatorio")
    @Column(nullable = false)
    private String nombre;

    private String sede;
    private String distritoJudicial;

    /** SALA_AUDIENCIA, SALA_JUICIO_ORAL o SALA_JURADOS. */
    private String tipo;
    private Integer capacidad;
    private boolean videoconferencia;
    private boolean activa = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getSede() { return sede; }
    public void setSede(String sede) { this.sede = sede; }
    public String getDistritoJudicial() { return distritoJudicial; }
    public void setDistritoJudicial(String distritoJudicial) { this.distritoJudicial = distritoJudicial; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public boolean isVideoconferencia() { return videoconferencia; }
    public void setVideoconferencia(boolean videoconferencia) { this.videoconferencia = videoconferencia; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
