package com.organojudicial.systemopa.DTO;

import java.time.LocalDate;
import java.util.List;

/** Audiencia tal como la ve la interfaz (docs/API.md, sección 8.1). */
public record AudienciaDTO(
        Long id,
        String causa,
        String causaTitulo,
        String tipo,
        String tipoNombre,
        String etapa,
        String titulo,
        LocalDate fecha,
        String hora,
        Integer duracion,
        String fin,
        String estado,
        String motivoSuspension,
        String observaciones,
        LocalDate fechaSolicitud,
        Long salaId,
        String sala,
        String salaNombre,
        String juez,
        List<Juez> jueces,
        List<Auxiliar> auxiliares,
        Parte fiscal,
        Parte defensor,
        boolean requiereInterprete,
        String conflicto) {

    public record Juez(String cedula, String nombre, String tipoJuez, String funcion) {}

    public record Auxiliar(String cedula, String nombre, String tipoAuxiliar) {}

    public record Parte(String cedula, String nombre) {}
}
