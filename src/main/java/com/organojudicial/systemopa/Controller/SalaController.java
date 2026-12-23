package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.Catalogo.Catalogos;
import com.organojudicial.systemopa.Catalogo.Catalogos.DistritoJudicial;
import com.organojudicial.systemopa.Catalogo.Catalogos.TipoSala;
import com.organojudicial.systemopa.Model.Sala;
import com.organojudicial.systemopa.Repository.AudienciaRepository;
import com.organojudicial.systemopa.Repository.SalaRepository;
import com.organojudicial.systemopa.Service.BitacoraService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Salas de audiencia. Cualquier sesión las consulta; solo gestión las modifica (ver SecurityConfig). */
@RestController
@RequestMapping("/api/salas")
public class SalaController {

    private final SalaRepository salas;
    private final AudienciaRepository audiencias;
    private final BitacoraService bitacora;

    public SalaController(SalaRepository salas, AudienciaRepository audiencias, BitacoraService bitacora) {
        this.salas = salas;
        this.audiencias = audiencias;
        this.bitacora = bitacora;
    }

    // ?activas=true para el selector de la agenda
    @GetMapping
    public List<Sala> listar(@RequestParam(name = "activas", defaultValue = "false") boolean soloActivas) {
        return salas.findAll().stream()
                .filter(s -> !soloActivas || s.isActiva())
                .sorted(Comparator.comparing(Sala::getCodigo))
                .toList();
    }

    // valida y normaliza el código antes de guardar
    @PostMapping
    public ResponseEntity<Object> crear(@RequestBody Sala sala) {
        String error = normalizar(sala);
        if (error != null) return Respuestas.error(400, error);
        if (salas.existsByCodigoIgnoreCase(sala.getCodigo())) {
            return Respuestas.error(409, "Ya existe una sala con el código " + sala.getCodigo() + ".");
        }
        sala.setId(null);
        Sala g = salas.save(sala);
        bitacora.registrar("CREAR", "SALA", g.getCodigo(), g.getNombre());
        return ResponseEntity.status(201).body(g);
    }

    // edita datos de la sala
    @PutMapping("/{id}")
    public ResponseEntity<Object> actualizar(@PathVariable("id") Long id, @RequestBody Sala sala) {
        Sala actual = salas.findById(id).orElse(null);
        if (actual == null) return Respuestas.error(404, "Sala no encontrada.");
        String error = normalizar(sala);
        if (error != null) return Respuestas.error(400, error);
        boolean cambioCodigo = !actual.getCodigo().equalsIgnoreCase(sala.getCodigo());
        if (cambioCodigo) {
            // La agenda guarda el código de la sala como texto, así que no puede cambiar si ya tiene audiencias.
            if (audiencias.existsBySalaIgnoreCase(actual.getCodigo())) {
                return Respuestas.error(409, "La sala ya tiene audiencias en la agenda: no se puede cambiar su código.");
            }
            if (salas.existsByCodigoIgnoreCase(sala.getCodigo())) {
                return Respuestas.error(409, "Ya existe una sala con el código " + sala.getCodigo() + ".");
            }
        } else {
            sala.setCodigo(actual.getCodigo());
        }
        sala.setId(id);
        Sala g = salas.save(sala);
        bitacora.registrar("MODIFICAR", "SALA", g.getCodigo(), g.getNombre() + (g.isActiva() ? "" : " (inactiva)"));
        return ResponseEntity.ok(g);
    }

    // no se borra si tiene audiencias
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminar(@PathVariable("id") Long id) {
        Sala sala = salas.findById(id).orElse(null);
        if (sala == null) return Respuestas.error(404, "Sala no encontrada.");
        if (audiencias.existsBySalaIgnoreCase(sala.getCodigo())) {
            return Respuestas.error(409, "La sala tiene audiencias en la agenda. Márquela como inactiva en vez de eliminarla.");
        }
        salas.delete(sala);
        bitacora.registrar("ELIMINAR", "SALA", sala.getCodigo(), sala.getNombre());
        return ResponseEntity.noContent().build();
    }

    /** Limpia y valida; devuelve el mensaje de error o null. */
    private static String normalizar(Sala s) {
        if (s.getCodigo() == null || s.getCodigo().isBlank()) return "El código de la sala es obligatorio.";
        if (s.getNombre() == null || s.getNombre().isBlank()) return "El nombre de la sala es obligatorio.";
        s.setCodigo(s.getCodigo().trim().toUpperCase(Locale.ROOT));
        s.setNombre(s.getNombre().trim());
        if (s.getCodigo().length() > 30 || !s.getCodigo().matches("[A-Z0-9ÁÉÍÓÚÑ._/-]+")) {
            return "El código solo puede tener letras, números y . _ / - (máximo 30).";
        }
        if (s.getNombre().length() > 120) return "El nombre es demasiado largo (máximo 120).";
        TipoSala tipo = Catalogos.buscar(TipoSala.class, s.getTipo());
        if (tipo == null) return "Elija un tipo de sala del catálogo.";
        s.setTipo(tipo.name());
        if (s.getDistritoJudicial() != null && !s.getDistritoJudicial().isBlank()) {
            DistritoJudicial d = Catalogos.buscar(DistritoJudicial.class, s.getDistritoJudicial());
            if (d == null) return "El distrito judicial no es válido.";
            s.setDistritoJudicial(d.name());
        } else {
            s.setDistritoJudicial(null);
        }
        if (s.getCapacidad() != null && (s.getCapacidad() < 1 || s.getCapacidad() > 500)) {
            return "La capacidad debe estar entre 1 y 500 personas.";
        }
        if (s.getSede() != null && s.getSede().length() > 150) return "La sede es demasiado larga.";
        return null;
    }
}
