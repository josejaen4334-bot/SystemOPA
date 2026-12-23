package com.organojudicial.systemopa.Exception;

import com.organojudicial.systemopa.DTO.ValidacionDTO;
import com.organojudicial.systemopa.Service.ValidadorAgenda.Resultado;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Todos los errores de la API salen con el formato {"mensaje": "..."} que entiende comun.js. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static ResponseEntity<Object> mensaje(int estado, String texto) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", texto));
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<Object> negocio(NegocioException e) {
        return mensaje(e.getEstado(), e.getMessage());
    }

    @ExceptionHandler(AgendaException.class)
    public ResponseEntity<Object> agenda(AgendaException e) {
        Resultado r = e.getResultado();
        boolean bloqueante = !r.errores().isEmpty();
        return ResponseEntity.status(409).body(new ValidacionDTO(e.getMessage(), false, bloqueante,
                r.errores(), r.advertencias()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Object> estado(ResponseStatusException e) {
        String texto = e.getReason() != null ? e.getReason() : "No se pudo completar la operación.";
        return mensaje(e.getStatusCode().value(), texto);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> invalido(MethodArgumentNotValidException e) {
        String texto = e.getBindingResult().getAllErrors().isEmpty()
                ? "Datos inválidos."
                : e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return mensaje(400, texto);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Object> ilegible(HttpMessageNotReadableException e) {
        return mensaje(400, "No se pudo leer la solicitud: revise las fechas (AAAA-MM-DD), las horas (HH:mm) y los números.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> integridad(DataIntegrityViolationException e) {
        return mensaje(409, "La operación choca con datos existentes (un valor repetido o un dato relacionado).");
    }
}
