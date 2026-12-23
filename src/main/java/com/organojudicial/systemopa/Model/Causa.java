package com.organojudicial.systemopa.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/** Expediente (carpeta) del Sistema Penal Acusatorio. */
@Entity
@Table(name = "Causas")
public class Causa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El número de expediente es obligatorio")
    @Column(unique = true, nullable = false)
    private String numero;

    @NotBlank(message = "El título es obligatorio")
    private String titulo;

    /** Siempre "Penal" en el SPA; se conserva por compatibilidad con la versión anterior. */
    private String materia;

    private String delito;
    /** INVESTIGACION, INTERMEDIA, JUICIO, RECURSOS o CUMPLIMIENTO. */
    private String etapa;
    /** PRIMERO, SEGUNDO, TERCERO o CUARTO. */
    private String distritoJudicial;
    private String imputado;
    private String victima;
    private boolean imputadoDetenido;
    private String fiscalCedula;
    private String defensorCedula;

    @NotBlank(message = "El estado es obligatorio")
    private String estado;

    // --- Getters y setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getMateria() { return materia; }
    public void setMateria(String materia) { this.materia = materia; }
    public String getDelito() { return delito; }
    public void setDelito(String delito) { this.delito = delito; }
    public String getEtapa() { return etapa; }
    public void setEtapa(String etapa) { this.etapa = etapa; }
    public String getDistritoJudicial() { return distritoJudicial; }
    public void setDistritoJudicial(String distritoJudicial) { this.distritoJudicial = distritoJudicial; }
    public String getImputado() { return imputado; }
    public void setImputado(String imputado) { this.imputado = imputado; }
    public String getVictima() { return victima; }
    public void setVictima(String victima) { this.victima = victima; }
    public boolean isImputadoDetenido() { return imputadoDetenido; }
    public void setImputadoDetenido(boolean imputadoDetenido) { this.imputadoDetenido = imputadoDetenido; }
    public String getFiscalCedula() { return fiscalCedula; }
    public void setFiscalCedula(String fiscalCedula) { this.fiscalCedula = fiscalCedula; }
    public String getDefensorCedula() { return defensorCedula; }
    public void setDefensorCedula(String defensorCedula) { this.defensorCedula = defensorCedula; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
