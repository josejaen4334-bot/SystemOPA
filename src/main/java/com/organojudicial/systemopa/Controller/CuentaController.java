package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.Model.Usuario;
import com.organojudicial.systemopa.Repository.UsuarioRepository;
import com.organojudicial.systemopa.Service.BitacoraService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Cambio de contraseña de la persona con sesión iniciada. */
@RestController
@RequestMapping("/api/cuenta")
public class CuentaController {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final BitacoraService bitacora;

    public CuentaController(UsuarioRepository usuarios, PasswordEncoder encoder, BitacoraService bitacora) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.bitacora = bitacora;
    }

    // cambio de contraseña propio
    @PutMapping("/password")
    public ResponseEntity<Object> cambiar(@RequestBody Map<String, String> datos, Authentication auth) {
        Usuario usuario = usuarios.findByCedula(auth.getName()).orElse(null);
        String actual = datos.getOrDefault("actual", "");
        String nueva = datos.getOrDefault("nueva", "");
        if (usuario == null || actual == null || !encoder.matches(actual, usuario.getPassword())) {
            return Respuestas.error(400, "La contraseña actual no es correcta.");
        }
        // BCrypt admite como máximo 72 bytes
        if (nueva == null || nueva.length() < 8 || nueva.getBytes(StandardCharsets.UTF_8).length > 72) {
            return Respuestas.error(400, "La contraseña nueva debe tener entre 8 y 72 caracteres.");
        }
        if (nueva.equals(actual)) {
            return Respuestas.error(400, "La contraseña nueva debe ser distinta de la actual.");
        }
        usuario.setPassword(encoder.encode(nueva));
        usuario.setDebeCambiarClave(false);
        usuarios.save(usuario);
        bitacora.registrar("CAMBIAR_CLAVE", "CUENTA", auth.getName(), "Cambio de contraseña");
        return ResponseEntity.noContent().build();
    }
}
