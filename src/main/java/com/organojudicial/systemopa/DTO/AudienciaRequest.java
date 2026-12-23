package com.organojudicial.systemopa.DTO;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Cuerpo de POST/PUT /api/audiencias y de /validar (ver docs/API.md, sección 8.3). */
public record AudienciaRequest(
        String causa,
        String tipo,
        String titulo,
        LocalDate fecha,
        LocalTime hora,
        Integer duracion,
        Long salaId,
        List<String> juezCedulas,
        List<String> auxiliarCedulas,
        String fiscalCedula,
        String defensorCedula,
        Boolean requiereInterprete,
        String estado,
        LocalDate fechaSolicitud,
        String observaciones) {
}
