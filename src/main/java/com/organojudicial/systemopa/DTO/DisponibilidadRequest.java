package com.organojudicial.systemopa.DTO;

import java.time.LocalDate;
import java.time.LocalTime;

/** Entrada de /disponibilidad y /sugerir (docs/API.md, sección 8.5). */
public record DisponibilidadRequest(
        LocalDate fecha,
        LocalTime hora,
        Integer duracion,
        String tipo,
        String causa,
        String distritoJudicial,
        Long excluirAudienciaId) {
}
