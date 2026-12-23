package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.Catalogo.Catalogos;
import com.organojudicial.systemopa.Catalogo.Catalogos.*;
import com.organojudicial.systemopa.Model.Audiencia;
import com.organojudicial.systemopa.Model.Causa;
import com.organojudicial.systemopa.Model.Personal;
import com.organojudicial.systemopa.Repository.AudienciaRepository;
import com.organojudicial.systemopa.Repository.CausaRepository;
import com.organojudicial.systemopa.Repository.PersonalRepository;
import com.organojudicial.systemopa.Service.BitacoraService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Expedientes (causas penales). Gestión: ADMINISTRADOR y COORDINADOR. */
@RestController
@RequestMapping("/api/causas")
public class CausaController {

    private final CausaRepository causas;
    private final AudienciaRepository audiencias;
    private final PersonalRepository personal;
    private final BitacoraService bitacora;

    public CausaController(CausaRepository causas, AudienciaRepository audiencias, PersonalRepository personal,
                           BitacoraService bitacora) {
        this.causas = causas;
        this.audiencias = audiencias;
        this.personal = personal;
        this.bitacora = bitacora;
    }

    // por ahora trae todas, si crecen mucho toca paginar
    @GetMapping
    public List<Causa> listar() {
        return causas.findAll();
    }

    // el número de expediente no se puede repetir
    @PostMapping
    public ResponseEntity<Object> crear(@Valid @RequestBody Causa causa, BindingResult errores) {
        if (errores.hasErrors()) return Respuestas.invalido(errores);
        causa.setId(null);
        causa.setNumero(causa.getNumero().trim());
        if (!causa.getNumero().matches("[A-Za-z0-9./-]{3,40}")) {
            return Respuestas.error(400, "El número de expediente solo puede tener letras, números y . / - (de 3 a 40 caracteres).");
        }
        if (causas.existsByNumero(causa.getNumero())) {
            return Respuestas.error(409, "Ya existe una causa con ese número de expediente.");
        }
        String error = normalizar(causa);
        if (error != null) return Respuestas.error(400, error);
        Causa g = causas.save(causa);
        bitacora.registrar("CREAR", "CAUSA", g.getNumero(), g.getTitulo());
        return ResponseEntity.status(201).body(g);
    }

    // el número de expediente no se cambia; no deja cerrarla con audiencias por celebrarse
    @PutMapping("/{id}")
    public ResponseEntity<Object> actualizar(@PathVariable("id") Long id,
                                             @Valid @RequestBody Causa causa, BindingResult errores) {
        if (errores.hasErrors()) return Respuestas.invalido(errores);
        Causa existente = causas.findById(id).orElse(null);
        if (existente == null) return Respuestas.error(404, "Causa no encontrada.");
        causa.setId(id);
        causa.setNumero(existente.getNumero()); // el número no cambia: las audiencias lo usan
        String error = normalizar(causa);
        if (error != null) return Respuestas.error(400, error);
        if ("CERRADA".equals(causa.getEstado()) && !"CERRADA".equals(existente.getEstado())) {
            LocalDateTime ahora = LocalDateTime.now();
            boolean pendientes = audiencias.findByCausa(causa.getNumero()).stream().anyMatch(a ->
                    ("PENDIENTE".equals(a.getEstado()) || "CONFIRMADA".equals(a.getEstado()))
                            && !LocalDateTime.of(a.getFecha(), a.getHora() == null ? LocalTime.MIN : a.getHora()).isBefore(ahora));
            if (pendientes) {
                return Respuestas.error(409, "La causa tiene audiencias pendientes o confirmadas por celebrarse. Cancélelas antes de cerrarla.");
            }
        }
        Causa g = causas.save(causa);
        bitacora.registrar("MODIFICAR", "CAUSA", g.getNumero(), g.getTitulo() + " · " + g.getEtapa() + " · " + g.getEstado());
        return ResponseEntity.ok(g);
    }

    // no deja borrar si ya tiene audiencias
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminar(@PathVariable("id") Long id) {
        Causa causa = causas.findById(id).orElse(null);
        if (causa == null) return Respuestas.error(404, "Causa no encontrada.");
        if (audiencias.existsByCausa(causa.getNumero())) {
            return Respuestas.error(409, "La causa tiene audiencias en la agenda. Elimínelas primero o márquela como cerrada.");
        }
        causas.delete(causa);
        bitacora.registrar("ELIMINAR", "CAUSA", causa.getNumero(), causa.getTitulo());
        return ResponseEntity.noContent().build();
    }

    /** Aplica valores por omisión y valida códigos y roles. Devuelve el mensaje de error o null. */
    private String normalizar(Causa c) {
        c.setTitulo(c.getTitulo().trim());
        if (c.getMateria() == null || c.getMateria().isBlank()) c.setMateria("Penal");
        Etapa etapa = c.getEtapa() == null || c.getEtapa().isBlank() ? Etapa.INVESTIGACION : Catalogos.buscar(Etapa.class, c.getEtapa());
        if (etapa == null) return "La etapa del proceso no es válida.";
        c.setEtapa(etapa.name());
        EstadoCausa estado = Catalogos.buscar(EstadoCausa.class, c.getEstado());
        if (estado == null) return "El estado de la causa no es válido (Activa, En espera o Cerrada).";
        c.setEstado(estado.name());
        if (c.getDistritoJudicial() != null && !c.getDistritoJudicial().isBlank()) {
            DistritoJudicial d = Catalogos.buscar(DistritoJudicial.class, c.getDistritoJudicial());
            if (d == null) return "El distrito judicial no es válido.";
            c.setDistritoJudicial(d.name());
        } else {
            c.setDistritoJudicial(null);
        }
        String e = verificarRol(c.getFiscalCedula(), "FISCAL", "fiscal");
        if (e == null) e = verificarRol(c.getDefensorCedula(), "DEFENSOR", "defensor");
        if (e != null) return e;
        if (c.getFiscalCedula() != null && c.getFiscalCedula().isBlank()) c.setFiscalCedula(null);
        if (c.getDefensorCedula() != null && c.getDefensorCedula().isBlank()) c.setDefensorCedula(null);
        return null;
    }

    private String verificarRol(String cedula, String rolEsperado, String etiqueta) {
        if (cedula == null || cedula.isBlank()) return null;
        Personal p = personal.findById(cedula.trim()).orElse(null);
        if (p == null) return "No existe personal con la cédula " + cedula + " (" + etiqueta + ").";
        if (!rolEsperado.equalsIgnoreCase(p.getRolSistema())) return "La cédula " + cedula + " no pertenece a un " + etiqueta + ".";
        return null;
    }
}
