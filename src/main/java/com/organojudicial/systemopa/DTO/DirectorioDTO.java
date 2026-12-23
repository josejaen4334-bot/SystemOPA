package com.organojudicial.systemopa.DTO;

/** Persona del directorio: sin datos de planilla ni de contacto personal. */
public record DirectorioDTO(String cedula, String nombre, String cargo, String rol, String tipoJuez,
                            String tipoAuxiliar, String despacho, String distritoJudicial, String idiomas,
                            String estadoLaboral) {}
