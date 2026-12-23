package com.organojudicial.systemopa.Config;

import com.organojudicial.systemopa.Security.CsrfCookieFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class SecurityConfig {

    private static final String PAGINA = "/Frontend/Login/";
    private static final String LOGIN_PAGE = PAGINA + "login.html";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SecurityContextRepository contextRepository) throws Exception {
        http
            .securityContext(sc -> sc.securityContextRepository(contextRepository))
            // CSRF: token en cookie legible por JS, enviado en X-XSRF-TOKEN
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                // Público: página y recursos del login
                .requestMatchers("/", "/error", "/favicon.ico",
                        LOGIN_PAGE,
                        "/Frontend/Login/login.css",
                        "/Frontend/Login/login.js",
                        "/manifest.webmanifest",
                        "/Imagenes/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/login").permitAll()
                // Cualquier usuario con sesión puede consultar las salas; modificarlas es de gestión
                .requestMatchers(HttpMethod.GET, "/api/salas", "/api/salas/**").authenticated()
                // Solo ADMINISTRADOR: personal, cuentas y bitácora
                .requestMatchers(PAGINA + "participantes.html",
                        "/api/personal", "/api/personal/**",
                        "/api/bitacora").hasRole("ADMINISTRADOR")
                // Gestión de la agenda: ADMINISTRADOR y COORDINADOR
                .requestMatchers(PAGINA + "panel.html", PAGINA + "administradores.html", PAGINA + "causas.html",
                        PAGINA + "jueces.html", PAGINA + "auxiliares.html", PAGINA + "salas.html",
                        PAGINA + "notificaciones.html", PAGINA + "reportes.html",
                        "/api/causas", "/api/causas/**",
                        "/api/audiencias", "/api/audiencias/**",
                        "/api/notificaciones", "/api/notificaciones/**",
                        "/api/directorio", "/api/salas", "/api/salas/**").hasAnyRole("ADMINISTRADOR", "COORDINADOR")
                // Todo lo demás exige sesión iniciada
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        response.sendError(401, "No autenticado");
                    } else {
                        response.sendRedirect(request.getContextPath() + LOGIN_PAGE);
                    }
                })
                // Sin permiso: la API responde 403 con mensaje; una página manda a la persona a su inicio
                .accessDeniedHandler((request, response, denegado) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        String texto = denegado instanceof CsrfException
                                ? "La sesión de seguridad caducó. Recargue la página e inténtelo de nuevo."
                                : "No tiene permiso para esta operación.";
                        response.setStatus(403);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"mensaje\":\"" + texto + "\"}");
                        return;
                    }
                    Authentication a = SecurityContextHolder.getContext().getAuthentication();
                    boolean gestion = a != null && a.getAuthorities().stream().anyMatch(g ->
                            g.getAuthority().equals("ROLE_ADMINISTRADOR") || g.getAuthority().equals("ROLE_COORDINADOR"));
                    response.sendRedirect(request.getContextPath() + PAGINA + (gestion ? "panel.html" : "mi-agenda.html"));
                }))
            .logout(logout -> logout
                .logoutUrl("/api/logout")
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) -> response.setStatus(200)));
        return http.build();
    }
}
