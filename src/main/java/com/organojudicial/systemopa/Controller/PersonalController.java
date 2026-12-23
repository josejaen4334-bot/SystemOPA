package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.Catalogo.Catalogos;
import com.organojudicial.systemopa.Catalogo.Catalogos.*;
import com.organojudicial.systemopa.DTO.CuentaRequest;
import com.organojudicial.systemopa.Model.Personal;
import com.organojudicial.systemopa.Model.Usuario;
import com.organojudicial.systemopa.Repository.PersonalRepository;
import com.organojudicial.systemopa.Repository.UsuarioRepository;
import com.organojudicial.systemopa.Service.BitacoraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Gestión del personal y de sus cuentas de acceso. Solo ADMINISTRADOR (ver SecurityConfig). */
@RestController
@RequestMapping("/api/personal")
public class PersonalController {

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final SecureRandom AZAR = new SecureRandom();

    private final PersonalRepository personalRepository;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final BitacoraService bitacora;

    public PersonalController(PersonalRepository personalRepository, UsuarioRepository usuarios,
                              PasswordEncoder encoder, BitacoraService bitacora) {
        this.personalRepository = personalRepository;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.bitacora = bitacora;
    }

    // todo el personal
    @GetMapping
    public List<Personal> listar() {
        return personalRepository.findAll();
    }

    /** Cédulas que ya tienen cuenta de acceso. */
    @GetMapping("/cuentas")
    public List<String> cuentas() {
        return usuarios.findAll().stream().map(Usuario::getCedula).sorted().toList();
    }

    // busca por cédula
    @GetMapping("/{cedula}")
    public Personal obtener(@PathVariable("cedula") String cedula) {
        return personalRepository.findById(cedula)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Personal no encontrado"));
    }

    // guarda la persona, la cuenta de acceso se crea aparte
    @PostMapping
    public ResponseEntity<Personal> crear(@Valid @RequestBody Personal personal, Authentication auth) {
        personal.setCedula(personal.getCedula().trim());
        if (!personal.getCedula().matches("[A-Za-z0-9-]{5,20}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La cédula solo puede tener letras, números y guiones (por ejemplo 8-123-456).");
        }
        if (personalRepository.existsById(personal.getCedula())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe personal con esa cédula");
        }
        normalizar(personal);
        LocalDateTime ahora = LocalDateTime.now();
        personal.setUsuarioCreacion(auth.getName());
        personal.setFechaHoraCreacion(ahora);
        personal.setUsuarioModificacion(auth.getName());
        personal.setFechaHoraModificacion(ahora);
        Personal g = personalRepository.save(personal);
        bitacora.registrar("CREAR", "PERSONAL", g.getCedula(), g.getPrimerNombre() + " " + g.getPrimerApellido() + " · " + g.getRolSistema());
        return ResponseEntity.status(HttpStatus.CREATED).body(g);
    }

    // edita datos, no toca la contraseña
    @PutMapping("/{cedula}")
    public Personal actualizar(@PathVariable("cedula") String cedula,
                               @Valid @RequestBody Personal personal,
                               Authentication auth) {
        Personal existente = personalRepository.findById(cedula)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Personal no encontrado"));
        personal.setCedula(cedula);
        normalizar(personal);
        if (cedula.equals(auth.getName())
                && (!"ADMINISTRADOR".equals(personal.getRolSistema()) || !"ACTIVO".equals(personal.getEstadoLaboral()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No puede quitarse a sí mismo el rol de administrador ni desactivar su propio registro.");
        }
        personal.setUsuarioCreacion(existente.getUsuarioCreacion());
        personal.setFechaHoraCreacion(existente.getFechaHoraCreacion());
        personal.setUsuarioModificacion(auth.getName());
        personal.setFechaHoraModificacion(LocalDateTime.now());
        Personal g = personalRepository.save(personal);
        bitacora.registrar("MODIFICAR", "PERSONAL", g.getCedula(), g.getPrimerNombre() + " " + g.getPrimerApellido()
                + " · " + g.getRolSistema() + " · " + g.getEstadoLaboral());
        return g;
    }

    /** Crea la cuenta de acceso o restablece su clave. La clave temporal solo se devuelve aquí, una vez. */
    @PostMapping("/{cedula}/cuenta")
    public Map<String, Object> cuenta(@PathVariable("cedula") String cedula,
                                      @RequestBody(required = false) CuentaRequest cuerpo) {
        Personal p = personalRepository.findById(cedula)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Personal no encontrado"));
        if (!"ACTIVO".equalsIgnoreCase(p.getEstadoLaboral())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo el personal ACTIVO puede tener cuenta de acceso.");
        }
        String clave = cuerpo == null || cuerpo.password() == null || cuerpo.password().isBlank() ? null : cuerpo.password();
        if (clave == null) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 12; i++) sb.append(ALFABETO.charAt(AZAR.nextInt(ALFABETO.length())));
            clave = sb.toString();
        } else if (clave.length() < 8 || clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener entre 8 y 72 caracteres.");
        }
        Usuario u = usuarios.findByCedula(cedula).orElse(null);
        boolean creada = u == null;
        if (creada) {
            u = new Usuario();
            u.setCedula(cedula);
            u.setPersonal(p);
        }
        u.setPassword(encoder.encode(clave));
        u.setDebeCambiarClave(true);
        usuarios.save(u);
        bitacora.registrar(creada ? "CREAR_CUENTA" : "RESTABLECER_CLAVE", "CUENTA", cedula,
                p.getPrimerNombre() + " " + p.getPrimerApellido());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("cedula", cedula);
        r.put("creada", creada);
        r.put("passwordTemporal", clave);
        return r;
    }

    /** Valida los códigos del catálogo y borra los campos que no corresponden al rol. */
    private static void normalizar(Personal p) {
        Rol rol = Catalogos.buscar(Rol.class, p.getRolSistema());
        if (rol == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El rol no es válido. Use ADMINISTRADOR, COORDINADOR, JUEZ, AUXILIAR, FISCAL o DEFENSOR.");
        }
        p.setRolSistema(rol.name());

        if (rol == Rol.JUEZ) {
            TipoJuez t = Catalogos.buscar(TipoJuez.class, p.getTipoJuez());
            if (t == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elija el tipo de juez (Garantías, Tribunal de Juicio, Cumplimiento...).");
            p.setTipoJuez(t.name());
        } else {
            p.setTipoJuez(null);
        }
        if (rol == Rol.AUXILIAR) {
            TipoAuxiliar t = Catalogos.buscar(TipoAuxiliar.class, p.getTipoAuxiliar());
            if (t == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elija el cargo del auxiliar (Auxiliar de Sala, Agente de Seguridad...).");
            p.setTipoAuxiliar(t.name());
        } else {
            p.setTipoAuxiliar(null);
        }
        if (p.getDistritoJudicial() != null && !p.getDistritoJudicial().isBlank()) {
            DistritoJudicial d = Catalogos.buscar(DistritoJudicial.class, p.getDistritoJudicial());
            if (d == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El distrito judicial no es válido.");
            p.setDistritoJudicial(d.name());
        } else {
            p.setDistritoJudicial(null);
        }
        if (p.getEstadoLaboral() == null || p.getEstadoLaboral().isBlank()) {
            p.setEstadoLaboral("ACTIVO");
        } else {
            EstadoLaboral e = Catalogos.buscar(EstadoLaboral.class, p.getEstadoLaboral());
            if (e == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado laboral no es válido.");
            p.setEstadoLaboral(e.name());
        }
        if (p.getIdiomas() != null && p.getIdiomas().length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo de idiomas es demasiado largo.");
        }
        p.setPrimerNombre(p.getPrimerNombre().trim());
        p.setPrimerApellido(p.getPrimerApellido().trim());
    }
}
