package com.organojudicial.systemopa.DTO;

import com.organojudicial.systemopa.Service.ValidadorAgenda.Hallazgo;

import java.util.List;

/** Respuesta de /api/audiencias/validar y cuerpo de los 409 de la agenda. */
public record ValidacionDTO(String mensaje, boolean valido, boolean bloqueante,
                            List<Hallazgo> errores, List<Hallazgo> advertencias) {}
