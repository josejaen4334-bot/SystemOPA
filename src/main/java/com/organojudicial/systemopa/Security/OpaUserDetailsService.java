package com.organojudicial.systemopa.Security;

import com.organojudicial.systemopa.Repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class OpaUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public OpaUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String cedula) throws UsernameNotFoundException {
        return usuarioRepository.findByCedula(cedula == null ? "" : cedula.trim())
                .map(OpaUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }
}
