package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.DTO.*;
import com.organojudicial.systemopa.Service.AudienciaService;
import com.organojudicial.systemopa.Service.ValidadorAgenda.Resultado;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

/** Agenda de audiencias. Toda la lógica (anti-choques, competencia, estados) vive en AudienciaService. */
@RestController
@RequestMapping("/api/audiencias")
public class AudienciaController {

    private final AudienciaService servicio;

    public AudienciaController(AudienciaService servicio) {
        this.servicio = servicio;
    }

    // filtros opcionales: fechas, persona, sala y causa
    @GetMapping
    public List<AudienciaDTO> listar(@RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                     @RequestParam(name = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                     @RequestParam(name = "persona", required = false) String persona,
                                     @RequestParam(name = "sala", required = false) String sala,
                                     @RequestParam(name = "causa", required = false) String causa) {
        return servicio.listar(desde, hasta, persona, sala, causa);
    }

    // una audiencia por id
    @GetMapping("/{id}")
    public AudienciaDTO obtener(@PathVariable("id") Long id) {
        return servicio.obtener(id);
    }

    // los errores bloquean; las advertencias se aceptan con ?confirmar=true
    @PostMapping
    public ResponseEntity<AudienciaDTO> crear(@RequestBody AudienciaRequest cuerpo,
                                              @RequestParam(name = "confirmar", defaultValue = "false") boolean confirmar) {
        return ResponseEntity.status(201).body(servicio.crear(cuerpo, confirmar));
    }

    // misma lógica que crear pero ignorando la propia audiencia
    @PutMapping("/{id}")
    public AudienciaDTO actualizar(@PathVariable("id") Long id, @RequestBody AudienciaRequest cuerpo,
                                   @RequestParam(name = "confirmar", defaultValue = "false") boolean confirmar) {
        return servicio.actualizar(id, cuerpo, confirmar);
    }

    // confirmar, suspender, cancelar, realizar...
    @PutMapping("/{id}/estado")
    public AudienciaDTO estado(@PathVariable("id") Long id, @RequestBody EstadoRequest cuerpo) {
        return servicio.cambiarEstado(id, cuerpo);
    }

    // solo pendientes o canceladas (lo valida el servicio)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    /** Solo valida: nunca guarda. Devuelve 200 con los errores y advertencias. */
    // solo revisa choques, no guarda nada
    @PostMapping("/validar")
    public ValidacionDTO validar(@RequestBody AudienciaRequest cuerpo,
                                 @RequestParam(name = "excluir", required = false) Long excluir) {
        Resultado r = servicio.validar(cuerpo, excluir);
        String mensaje = !r.errores().isEmpty() ? r.errores().get(0).mensaje()
                : !r.advertencias().isEmpty() ? r.advertencias().get(0).mensaje() : "Sin observaciones.";
        return new ValidacionDTO(mensaje, r.valido(), !r.errores().isEmpty(), r.errores(), r.advertencias());
    }

    // quién está libre en ese horario
    @PostMapping("/disponibilidad")
    public DisponibilidadDTO disponibilidad(@RequestBody DisponibilidadRequest cuerpo) {
        return servicio.disponibilidad(cuerpo);
    }

    // busca el próximo hueco libre
    @PostMapping("/sugerir")
    public SugerenciaDTO sugerir(@RequestBody DisponibilidadRequest cuerpo) {
        return servicio.sugerir(cuerpo);
    }
}
