package com.organojudicial.systemopa.Security;

import com.organojudicial.systemopa.Model.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Adapta un Usuario del sistema al modelo de Spring Security. */
public class OpaUserDetails implements UserDetails {

    private final String cedula;
    private final String passwordHash;
    private final String rol;
    private final boolean activo;

    public OpaUserDetails(Usuario usuario) {
        this.cedula = usuario.getCedula();
        this.passwordHash = usuario.getPassword();
        String rolSistema = usuario.getPersonal() != null ? usuario.getPersonal().getRolSistema() : null;
        this.rol = rolSistema == null ? "SIN_ROL" : rolSistema.trim().toUpperCase(Locale.ROOT);
        // Solo el personal ACTIVO puede entrar (jubilados, suspendidos, etc. no).
        this.activo = usuario.getPersonal() != null
                && "ACTIVO".equalsIgnoreCase(usuario.getPersonal().getEstadoLaboral());
    }

    public String getRol() { return rol; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return cedula; }
    @Override public boolean isEnabled() { return activo; }
}
