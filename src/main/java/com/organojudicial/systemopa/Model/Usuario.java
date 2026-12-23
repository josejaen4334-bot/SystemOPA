package com.organojudicial.systemopa.Model;

import jakarta.persistence.*;

/** Cuenta de acceso. La contraseña se guarda siempre como hash BCrypt. */
@Entity
@Table(name = "Usuarios")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long idUsuario;

    @Column(unique = true, nullable = false)
    private String cedula;

    /** Hash BCrypt (60 caracteres). Nunca texto plano. */
    @Column(nullable = false)
    private String password;

    /** true mientras la clave sea temporal (creada o restablecida por un administrador). */
    @Column(name = "debe_cambiar_clave")
    private boolean debeCambiarClave;

    @OneToOne
    @JoinColumn(name = "cedula_usuario_fk", referencedColumnName = "cedula")
    private Personal personal;

    public long getIdUsuario() { return idUsuario; }
    public void setIdUsuario(long idUsuario) { this.idUsuario = idUsuario; }
    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isDebeCambiarClave() { return debeCambiarClave; }
    public void setDebeCambiarClave(boolean debeCambiarClave) { this.debeCambiarClave = debeCambiarClave; }
    public Personal getPersonal() { return personal; }
    public void setPersonal(Personal personal) { this.personal = personal; }
}
