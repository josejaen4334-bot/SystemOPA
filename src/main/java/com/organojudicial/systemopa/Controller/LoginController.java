package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.DTO.LoginRequest;
import com.organojudicial.systemopa.DTO.PerfilResponse;
import com.organojudicial.systemopa.Model.Personal;
import com.organojudicial.systemopa.Repository.UsuarioRepository;
import com.organojudicial.systemopa.Service.BitacoraService;
import com.organojudicial.systemopa.Security.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final LoginAttemptService loginAttempts;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacora;

    public LoginController(AuthenticationManager authenticationManager,
                           SecurityContextRepository securityContextRepository,
                           LoginAttemptService loginAttempts,
                           UsuarioRepository usuarioRepository,
                           BitacoraService bitacora) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.loginAttempts = loginAttempts;
        this.usuarioRepository = usuarioRepository;
        this.bitacora = bitacora;
    }

    // valida credenciales y abre la sesión
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody(required = false) LoginRequest body,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {
        String cedula = body == null || body.getCedula() == null ? "" : body.getCedula().trim();
        String password = body == null ? null : body.getPassword();

        if (cedula.isEmpty() || password == null || password.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Cédula y contraseña son obligatorias."));
        }

        if (loginAttempts.estaBloqueado(cedula)) {
            return ResponseEntity.status(429)
                    .body(Map.of("mensaje", "Demasiados intentos fallidos. Intente de nuevo más tarde."));
        }

        try {
            Authentication auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(cedula, password));
            loginAttempts.registrarExito(cedula);

            // Evita "session fixation": nuevo id de sesión al autenticarse
            if (request.getSession(false) != null) {
                request.changeSessionId();
            }
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            bitacora.registrar(auth.getName(), "LOGIN", "SESION", auth.getName(), "Inicio de sesión");
            return ResponseEntity.ok(perfil(auth.getName()));
        } catch (AuthenticationException e) {
            loginAttempts.registrarFallo(cedula);
            log.warn("Intento de login fallido para cédula: {}", cedula.replaceAll("[\\r\\n]", "_"));
            return ResponseEntity.status(401).body(Map.of("mensaje", "Credenciales no válidas."));
        }
    }

    /** Devuelve quién tiene la sesión iniciada (401 si nadie). */
    // datos del usuario con sesión abierta
    @GetMapping("/me")
    public PerfilResponse me(Authentication authentication) {
        return perfil(authentication.getName());
    }

    private PerfilResponse perfil(String cedula) {
        var usuario = usuarioRepository.findByCedula(cedula).orElse(null);
        Personal p = usuario == null ? null : usuario.getPersonal();
        if (p == null) {
            return new PerfilResponse(cedula, cedula, "", "SIN_ROL", null, null, false);
        }
        String nombre = (p.getPrimerNombre() + " " + p.getPrimerApellido()).trim();
        String tipo = "JUEZ".equalsIgnoreCase(p.getRolSistema()) ? p.getTipoJuez()
                : "AUXILIAR".equalsIgnoreCase(p.getRolSistema()) ? p.getTipoAuxiliar() : null;
        return new PerfilResponse(cedula, nombre, p.getCargo(), p.getRolSistema(), tipo,
                p.getDistritoJudicial(), usuario.isDebeCambiarClave());
    }
}
