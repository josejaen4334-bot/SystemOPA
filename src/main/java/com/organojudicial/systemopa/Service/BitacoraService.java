package com.organojudicial.systemopa.Service;

import com.organojudicial.systemopa.Model.Bitacora;
import com.organojudicial.systemopa.Repository.BitacoraRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** Registro de quién hizo qué (altas, cambios, bajas, cuentas e inicios de sesión). */
@Service
public class BitacoraService {

    private final BitacoraRepository bitacora;

    public BitacoraService(BitacoraRepository bitacora) {
        this.bitacora = bitacora;
    }

    /** Cédula de la sesión actual, o "sistema" si no hay sesión (seeders, tareas internas). */
    public static String usuarioActual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || "anonymousUser".equals(a.getPrincipal())) return "sistema";
        return a.getName();
    }

    public void registrar(String accion, String entidad, String referencia, String detalle) {
        registrar(usuarioActual(), accion, entidad, referencia, detalle);
    }

    public void registrar(String usuario, String accion, String entidad, String referencia, String detalle) {
        Bitacora b = new Bitacora();
        b.setFechaHora(LocalDateTime.now());
        b.setUsuario(usuario);
        b.setAccion(accion);
        b.setEntidad(entidad);
        b.setReferencia(referencia);
        if (detalle != null) b.setDetalle(detalle.length() > 1000 ? detalle.substring(0, 1000) : detalle);
        bitacora.save(b);
    }
}
