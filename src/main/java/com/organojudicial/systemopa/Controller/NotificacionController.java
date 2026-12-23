package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.Model.Notificacion;
import com.organojudicial.systemopa.Repository.NotificacionRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final NotificacionRepository notificaciones;

    public NotificacionController(NotificacionRepository notificaciones) {
        this.notificaciones = notificaciones;
    }

    // las más recientes primero
    @GetMapping
    public List<Notificacion> listar() {
        return notificaciones.findAll().stream()
                .sorted(Comparator.comparing(Notificacion::getId).reversed())
                .toList();
    }

    // aviso manual
    @PostMapping
    public ResponseEntity<Object> crear(@Valid @RequestBody Notificacion aviso, BindingResult errores) {
        if (errores.hasErrors()) return Respuestas.invalido(errores);
        aviso.setId(null);
        aviso.setLeida(false);
        aviso.setFechaHora(LocalDateTime.now());
        return ResponseEntity.status(201).body(notificaciones.save(aviso));
    }

    // marca un aviso como leído
    @PutMapping("/{id}/leida")
    public ResponseEntity<Object> marcarLeida(@PathVariable("id") Long id) {
        Notificacion aviso = notificaciones.findById(id).orElse(null);
        if (aviso == null) return Respuestas.error(404, "Aviso no encontrado.");
        aviso.setLeida(true);
        return ResponseEntity.ok(notificaciones.save(aviso));
    }

    // botón de "marcar todas"
    @PutMapping("/leidas")
    public ResponseEntity<Object> marcarTodas() {
        List<Notificacion> todas = notificaciones.findAll();
        todas.forEach(n -> n.setLeida(true));
        notificaciones.saveAll(todas);
        return ResponseEntity.noContent().build();
    }

    // quita un aviso
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminar(@PathVariable("id") Long id) {
        if (!notificaciones.existsById(id)) return Respuestas.error(404, "Aviso no encontrado.");
        notificaciones.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
