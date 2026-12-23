package com.organojudicial.systemopa.DTO;

import java.util.List;

/** Propuesta de asignación automática (docs/API.md, sección 8.5). */
public record SugerenciaDTO(Long salaId, List<String> juezCedulas, List<String> auxiliarCedulas,
                            String fiscalCedula, String defensorCedula, List<String> notas) {}
