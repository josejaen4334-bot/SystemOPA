package com.organojudicial.systemopa.Config;

import com.organojudicial.systemopa.Model.Usuario;
import com.organojudicial.systemopa.Repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Cifra con BCrypt cualquier contraseña que siga en texto plano en la base (migración de bases antiguas). */
@Component
@Order(0)
public class DatabaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        int migrados = 0;
        for (Usuario u : usuarioRepository.findAll()) {
            if (!esHashBcrypt(u.getPassword())) {
                u.setPassword(passwordEncoder.encode(u.getPassword()));
                usuarioRepository.save(u);
                migrados++;
            }
        }
        if (migrados > 0) {
            log.info("Se cifraron {} contraseñas que estaban en texto plano.", migrados);
        }
    }

    private static boolean esHashBcrypt(String valor) {
        return valor != null && valor.matches("^\\$2[aby]\\$\\d{2}\\$.{53}$");
    }
}
