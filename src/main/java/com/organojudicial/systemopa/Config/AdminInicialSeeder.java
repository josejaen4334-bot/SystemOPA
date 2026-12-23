package com.organojudicial.systemopa.Config;

import com.organojudicial.systemopa.Model.Personal;
import com.organojudicial.systemopa.Model.Usuario;
import com.organojudicial.systemopa.Repository.PersonalRepository;
import com.organojudicial.systemopa.Repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Producción: si no existe ningún ADMINISTRADOR, crea el primero con las variables de entorno
 * ADMIN_CEDULA, ADMIN_PASSWORD (mínimo 8 caracteres), ADMIN_NOMBRE y ADMIN_APELLIDO. La clave debe cambiarse al entrar.
 */
@Component
@Order(2)
public class AdminInicialSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicialSeeder.class);

    private final PersonalRepository personal;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String cedula, password, nombre, apellido;

    public AdminInicialSeeder(PersonalRepository personal, UsuarioRepository usuarios, PasswordEncoder encoder,
                              @Value("${app.admin.cedula:}") String cedula,
                              @Value("${app.admin.password:}") String password,
                              @Value("${app.admin.nombre:Administrador}") String nombre,
                              @Value("${app.admin.apellido:del Sistema}") String apellido) {
        this.personal = personal;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.cedula = cedula.trim();
        this.password = password;
        this.nombre = nombre;
        this.apellido = apellido;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean hayAdmin = personal.findAll().stream().anyMatch(p ->
                "ADMINISTRADOR".equalsIgnoreCase(p.getRolSistema()) && "ACTIVO".equalsIgnoreCase(p.getEstadoLaboral())
                        && usuarios.findByCedula(p.getCedula()).isPresent());
        if (hayAdmin) return;
        if (cedula.isEmpty() || password.isEmpty()) {
            log.warn("No hay ningún administrador con cuenta. Defina ADMIN_CEDULA y ADMIN_PASSWORD para crear el primero.");
            return;
        }
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            log.error("ADMIN_PASSWORD debe tener entre 8 y 72 caracteres: no se creó el administrador inicial.");
            return;
        }
        Personal p = personal.findById(cedula).orElseGet(() -> {
            Personal n = new Personal();
            n.setCedula(cedula);
            n.setPrimerNombre(nombre);
            n.setPrimerApellido(apellido);
            n.setNacionalidad("PANAMEÑA");
            n.setCargo("Administrador del sistema");
            n.setFechaIngreso(LocalDate.now());
            n.setTipoContrato("PERMANENTE");
            n.setUsuarioCreacion("sistema");
            n.setFechaHoraCreacion(LocalDateTime.now());
            return n;
        });
        p.setRolSistema("ADMINISTRADOR");
        p.setTipoJuez(null);
        p.setTipoAuxiliar(null);
        p.setEstadoLaboral("ACTIVO");
        p.setUsuarioModificacion("sistema");
        p.setFechaHoraModificacion(LocalDateTime.now());
        p = personal.save(p);

        Usuario u = usuarios.findByCedula(cedula).orElseGet(Usuario::new);
        u.setCedula(cedula);
        u.setPassword(encoder.encode(password));
        u.setDebeCambiarClave(true);
        u.setPersonal(p);
        usuarios.save(u);
        log.info("Se creó el administrador inicial {}. Deberá cambiar la clave al entrar.", cedula.replaceAll("[\\r\\n]", "_"));
    }
}
