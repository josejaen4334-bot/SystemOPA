package com.organojudicial.systemopa.Model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Audiencia programada. Las personas que participan (jueces, auxiliares, fiscal y defensor) están en
 * {@link AudienciaParticipante}. Los campos {@code juez} y {@code sala} guardan el texto para mostrar
 * (juez presidente y código de sala) y los llena siempre el servidor.
 * Esta entidad no se envía tal cual al navegador: se usa {@code DTO.AudienciaDTO}.
 */
@Entity
@Table(name = "Audiencias", indexes = {@Index(name = "idx_audiencias_fecha", columnList = "fecha")})
public class Audiencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Número de expediente (Causa.numero). */
    @Column(nullable = false)
    private String causa;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Column(nullable = false)
    private Integer duracion;

    /** Juez presidente (texto para mostrar). */
    @Column(nullable = false)
    private String juez;

    /** Código de la sala (texto para mostrar y para detectar choques en datos antiguos). */
    @Column(nullable = false)
    private String sala;

    @Column(nullable = false)
    private String estado;

    // --- Campos del SPA (nulos en audiencias creadas con la versión anterior) ---
    private String tipo;
    private Long salaId;
    private String motivoSuspension;
    @Column(length = 1000)
    private String observaciones;
    private LocalDate fechaSolicitud;
    private boolean requiereInterprete;

    // Se cargan por lotes de 200 audiencias: evita una consulta por cada audiencia al listar
    @org.hibernate.annotations.BatchSize(size = 200)
    @OneToMany(mappedBy = "audiencia", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AudienciaParticipante> participantes = new ArrayList<>();

    /** No se guarda: el servidor lo calcula al listar (Anti-Choques). */
    @Transient
    private String conflicto;

    // --- Getters y setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCausa() { return causa; }
    public void setCausa(String causa) { this.causa = causa; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }
    public Integer getDuracion() { return duracion; }
    public void setDuracion(Integer duracion) { this.duracion = duracion; }
    public String getJuez() { return juez; }
    public void setJuez(String juez) { this.juez = juez; }
    public String getSala() { return sala; }
    public void setSala(String sala) { this.sala = sala; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Long getSalaId() { return salaId; }
    public void setSalaId(Long salaId) { this.salaId = salaId; }
    public String getMotivoSuspension() { return motivoSuspension; }
    public void setMotivoSuspension(String motivoSuspension) { this.motivoSuspension = motivoSuspension; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDate getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDate fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public boolean isRequiereInterprete() { return requiereInterprete; }
    public void setRequiereInterprete(boolean requiereInterprete) { this.requiereInterprete = requiereInterprete; }
    public List<AudienciaParticipante> getParticipantes() { return participantes; }
    public void setParticipantes(List<AudienciaParticipante> participantes) { this.participantes = participantes; }
    public String getConflicto() { return conflicto; }
    public void setConflicto(String conflicto) { this.conflicto = conflicto; }

    /** Agrega una persona a la audiencia. */
    public void agregar(String cedula, String funcion, int orden) {
        AudienciaParticipante p = new AudienciaParticipante();
        p.setAudiencia(this);
        p.setCedula(cedula);
        p.setFuncion(funcion);
        p.setOrden(orden);
        participantes.add(p);
    }
}
