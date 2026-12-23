package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.Model.Bitacora;
import com.organojudicial.systemopa.Repository.BitacoraRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Registro de actividad. Solo ADMINISTRADOR (ver SecurityConfig). */
@RestController
public class BitacoraController {

    private final BitacoraRepository bitacora;

    public BitacoraController(BitacoraRepository bitacora) {
        this.bitacora = bitacora;
    }

    // últimos movimientos, tope de 1000
    @GetMapping("/api/bitacora")
    public List<Bitacora> listar(@RequestParam(name = "limite", defaultValue = "200") int limite) {
        int n = Math.max(1, Math.min(limite, 1000));
        return bitacora.findAll(PageRequest.of(0, n, Sort.by(Sort.Direction.DESC, "id"))).getContent();
    }
}
