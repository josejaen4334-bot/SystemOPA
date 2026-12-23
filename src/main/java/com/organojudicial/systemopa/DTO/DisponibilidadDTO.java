package com.organojudicial.systemopa.DTO;

import java.util.List;

/** Quién y qué está libre en un horario. */
public record DisponibilidadDTO(List<SalaDisp> salas, List<PersonaDisp> jueces, List<PersonaDisp> auxiliares,
                                List<PersonaDisp> fiscales, List<PersonaDisp> defensores) {

    public record SalaDisp(Long id, String codigo, String nombre, String tipo, String distritoJudicial,
                           boolean libre, String ocupadaCon) {}

    public record PersonaDisp(String cedula, String nombre, String tipoJuez, String tipoAuxiliar,
                              String distritoJudicial, boolean competente, boolean libre, int carga,
                              String ocupadoCon) {}
}
