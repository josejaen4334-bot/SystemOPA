package com.organojudicial.systemopa;

import com.organojudicial.systemopa.Security.LoginAttemptService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAttemptServiceTest {

    @Test
    void bloqueaTrasLosIntentosMaximos() {
        LoginAttemptService s = new LoginAttemptService(3, 15);
        s.registrarFallo("8-123-456");
        s.registrarFallo("8-123-456");
        assertFalse(s.estaBloqueado("8-123-456"));
        s.registrarFallo("8-123-456");
        assertTrue(s.estaBloqueado("8-123-456"));
        assertFalse(s.estaBloqueado("4-789-012")); // otra cédula no se ve afectada
    }

    @Test
    void unLoginExitosoReiniciaElContador() {
        LoginAttemptService s = new LoginAttemptService(3, 15);
        s.registrarFallo("8-123-456");
        s.registrarFallo("8-123-456");
        s.registrarExito("8-123-456");
        s.registrarFallo("8-123-456");
        assertFalse(s.estaBloqueado("8-123-456"));
    }
}
