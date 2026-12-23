package com.organojudicial.systemopa.Model;

import jakarta.persistence.*;

/** Una persona (juez, auxiliar, fiscal o defensor) asignada a una audiencia. */
@Entity
@Table(name = "AudienciaParticipantes", indexes = {@Index(name = "idx_participantes_cedula", columnList = "cedula")})
public class AudienciaParticipante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "audiencia_id", nullable = false)
    private Audiencia audiencia;

    @Column(nullable = false, length = 30)
    private String cedula;

    /** JUEZ_PRESIDENTE, JUEZ_INTEGRANTE, AUXILIAR, FISCAL o DEFENSOR. */
    @Column(nullable = false, length = 30)
    private String funcion;

    /** Posición dentro de su función (0 = presidente). */
    private int orden;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Audiencia getAudiencia() { return audiencia; }
    public void setAudiencia(Audiencia audiencia) { this.audiencia = audiencia; }
    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }
    public String getFuncion() { return funcion; }
    public void setFuncion(String funcion) { this.funcion = funcion; }
    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }
}
