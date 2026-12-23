package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.DTO.AudienciaDTO;
import com.organojudicial.systemopa.Service.AudienciaService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

/** Las audiencias donde figura la persona con sesión (juez, auxiliar, fiscal o defensor). */
@RestController
public class MiAgendaController {

    private final AudienciaService servicio;

    public MiAgendaController(AudienciaService servicio) {
        this.servicio = servicio;
    }

    // solo las audiencias donde participa el usuario
    @GetMapping("/api/mi-agenda")
    public List<AudienciaDTO> miAgenda(@RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                       @RequestParam(name = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                       Authentication auth) {
        return servicio.miAgenda(auth.getName(), desde, hasta);
    }
}
