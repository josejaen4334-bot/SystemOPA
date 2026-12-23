package com.organojudicial.systemopa.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;

import java.util.Map;

/** Respuestas de error con el formato {"mensaje": "..."} que entiende el JavaScript. */
final class Respuestas {
    private Respuestas() {}

    static ResponseEntity<Object> error(int estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje));
    }

    static ResponseEntity<Object> invalido(BindingResult errores) {
        return error(400, errores.getAllErrors().get(0).getDefaultMessage());
    }
}
