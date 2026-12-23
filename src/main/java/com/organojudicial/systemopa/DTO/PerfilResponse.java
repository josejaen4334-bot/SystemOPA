package com.organojudicial.systemopa.DTO;

/** Datos mínimos de la persona con sesión iniciada. */
public record PerfilResponse(String cedula, String nombre, String cargo, String rol, String tipo,
                             String distritoJudicial, boolean debeCambiarClave) {
}
