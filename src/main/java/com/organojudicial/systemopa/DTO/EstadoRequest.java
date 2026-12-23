package com.organojudicial.systemopa.DTO;

/** Cuerpo de PUT /api/audiencias/{id}/estado. */
public record EstadoRequest(String estado, String motivo, String observaciones) {}
