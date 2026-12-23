package com.organojudicial.systemopa.Security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bloquea temporalmente una cédula tras demasiados intentos fallidos
 * (protección básica contra fuerza bruta). Guarda el estado en memoria.
 */
@Service
public class LoginAttemptService {

    private record Estado(int fallos, Instant bloqueadoHasta) {}

    private final ConcurrentHashMap<String, Estado> intentos = new ConcurrentHashMap<>();
    private final int maxIntentos;
    private final Duration bloqueo;

    public LoginAttemptService(@Value("${app.login.max-attempts:5}") int maxIntentos,
                               @Value("${app.login.lock-minutes:15}") long minutosBloqueo) {
        this.maxIntentos = maxIntentos;
        this.bloqueo = Duration.ofMinutes(minutosBloqueo);
    }

    public boolean estaBloqueado(String cedula) {
        Estado e = intentos.get(clave(cedula));
        if (e == null || e.bloqueadoHasta() == null) return false;
        if (Instant.now().isAfter(e.bloqueadoHasta())) {
            intentos.remove(clave(cedula));
            return false;
        }
        return true;
    }

    public void registrarFallo(String cedula) {
        depurar();
        intentos.merge(clave(cedula), new Estado(1, null), (viejo, nuevo) -> {
            int fallos = viejo.fallos() + 1;
            return fallos >= maxIntentos
                    ? new Estado(fallos, Instant.now().plus(bloqueo))
                    : new Estado(fallos, null);
        });
        if (maxIntentos <= 1) {
            intentos.put(clave(cedula), new Estado(1, Instant.now().plus(bloqueo)));
        }
    }

    /** Quita bloqueos vencidos y, si alguien prueba miles de cédulas inventadas, recorta el mapa para no llenar la memoria. */
    private void depurar() {
        if (intentos.size() < 5000) return;
        Instant ahora = Instant.now();
        intentos.entrySet().removeIf(e -> e.getValue().bloqueadoHasta() == null
                || ahora.isAfter(e.getValue().bloqueadoHasta()));
    }

    public void registrarExito(String cedula) {
        intentos.remove(clave(cedula));
    }

    private String clave(String cedula) {
        return cedula == null ? "" : cedula.trim();
    }
}
