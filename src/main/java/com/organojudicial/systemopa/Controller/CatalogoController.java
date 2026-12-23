package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.Catalogo.Catalogos;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Catálogos del Sistema Penal Acusatorio: roles, jueces, auxiliares, audiencias, etapas, distritos... */
@RestController
public class CatalogoController {

    // tipos de audiencia, jueces, auxiliares, etc.
    @GetMapping("/api/catalogos")
    public Map<String, Object> catalogos() {
        return Catalogos.json();
    }
}
