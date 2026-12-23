package com.organojudicial.systemopa.Model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Persona que trabaja en el Órgano Judicial. El perfil de acceso al sistema
 * está en el campo {@code rolSistema} (ADMINISTRADOR, COORDINADOR, JUEZ, AUXILIAR, FISCAL, DEFENSOR).
 */
@Entity
@Table(name = "Personal")
public class Personal {


    // 1. DATOS DE IDENTIFICACIÓN PERSONAL
    @Id
    @NotBlank(message = "La cédula es obligatoria")
    private String cedula;
    @NotBlank(message = "El primer nombre es obligatorio")
    private String primerNombre;
    private String segundoNombre;
    @NotBlank(message = "El primer apellido es obligatorio")
    private String primerApellido;
    private String segundoApellido;
    private LocalDate fechaNacimiento;
    private String genero;
    private String nacionalidad;
    private String estadoCivil;

    // 2. DATOS DE CONTACTO Y UBICACIÓN
    @Email(message = "Correo institucional inválido")
    private String correoInstitucional;
    @Email(message = "Correo personal inválido")
    private String correoPersonal;
    private String telefonoCelular;
    private String telefonoResidencial;
    private String direccionResidencia;
    private String provinciaResidencia;
    private String distritoResidencia;

    // 3. DATOS INSTITUCIONALES / LABORALES
    private String cargo;
    private String despachoAsignado;
    private String sedeRegional;
    private LocalDate fechaIngreso;
    private LocalDate fechaSalida;
    private String tipoContrato;
    private String estadoLaboral;

    // 4. DATOS FINANCIEROS Y DE PLANILLA
    private BigDecimal salarioBase;
    private String entidadBancaria;
    private String numeroCuentaBancaria;
    private String tipoCuenta;
    private String seguroSocial;

    // 5. PERMISOS Y SEGURIDAD
    @NotBlank(message = "El rol del sistema es obligatorio")
    private String rolSistema;
    private boolean requiereFirmaDigital;
    private String numeroCarnetInstitucional;

    // 5.1 PERFIL EN EL SJA (ver Catalogo/Catalogos.java)
    /** Distrito judicial: PRIMERO, SEGUNDO, TERCERO o CUARTO. */
    private String distritoJudicial;
    /** Solo si rolSistema = JUEZ (por ejemplo JUEZ_GARANTIAS). */
    private String tipoJuez;
    /** Solo si rolSistema = AUXILIAR (por ejemplo AUXILIAR_SALA). */
    private String tipoAuxiliar;
    /** Idiomas o lenguas (útil para intérpretes). */
    private String idiomas;

    // 6. AUDITORÍA (los llena el servidor, no el cliente)
    private String usuarioCreacion;
    private LocalDateTime fechaHoraCreacion;
    private String usuarioModificacion;
    private LocalDateTime fechaHoraModificacion;

    // --- Getters y setters ---
    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public String getPrimerNombre() { return primerNombre; }
    public void setPrimerNombre(String primerNombre) { this.primerNombre = primerNombre; }

    public String getSegundoNombre() { return segundoNombre; }
    public void setSegundoNombre(String segundoNombre) { this.segundoNombre = segundoNombre; }

    public String getPrimerApellido() { return primerApellido; }
    public void setPrimerApellido(String primerApellido) { this.primerApellido = primerApellido; }

    public String getSegundoApellido() { return segundoApellido; }
    public void setSegundoApellido(String segundoApellido) { this.segundoApellido = segundoApellido; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public String getNacionalidad() { return nacionalidad; }
    public void setNacionalidad(String nacionalidad) { this.nacionalidad = nacionalidad; }

    public String getEstadoCivil() { return estadoCivil; }
    public void setEstadoCivil(String estadoCivil) { this.estadoCivil = estadoCivil; }

    public String getCorreoInstitucional() { return correoInstitucional; }
    public void setCorreoInstitucional(String correoInstitucional) { this.correoInstitucional = correoInstitucional; }

    public String getCorreoPersonal() { return correoPersonal; }
    public void setCorreoPersonal(String correoPersonal) { this.correoPersonal = correoPersonal; }

    public String getTelefonoCelular() { return telefonoCelular; }
    public void setTelefonoCelular(String telefonoCelular) { this.telefonoCelular = telefonoCelular; }

    public String getTelefonoResidencial() { return telefonoResidencial; }
    public void setTelefonoResidencial(String telefonoResidencial) { this.telefonoResidencial = telefonoResidencial; }

    public String getDireccionResidencia() { return direccionResidencia; }
    public void setDireccionResidencia(String direccionResidencia) { this.direccionResidencia = direccionResidencia; }

    public String getProvinciaResidencia() { return provinciaResidencia; }
    public void setProvinciaResidencia(String provinciaResidencia) { this.provinciaResidencia = provinciaResidencia; }

    public String getDistritoResidencia() { return distritoResidencia; }
    public void setDistritoResidencia(String distritoResidencia) { this.distritoResidencia = distritoResidencia; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public String getDespachoAsignado() { return despachoAsignado; }
    public void setDespachoAsignado(String despachoAsignado) { this.despachoAsignado = despachoAsignado; }

    public String getSedeRegional() { return sedeRegional; }
    public void setSedeRegional(String sedeRegional) { this.sedeRegional = sedeRegional; }

    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(LocalDate fechaIngreso) { this.fechaIngreso = fechaIngreso; }

    public LocalDate getFechaSalida() { return fechaSalida; }
    public void setFechaSalida(LocalDate fechaSalida) { this.fechaSalida = fechaSalida; }

    public String getTipoContrato() { return tipoContrato; }
    public void setTipoContrato(String tipoContrato) { this.tipoContrato = tipoContrato; }

    public String getEstadoLaboral() { return estadoLaboral; }
    public void setEstadoLaboral(String estadoLaboral) { this.estadoLaboral = estadoLaboral; }

    public BigDecimal getSalarioBase() { return salarioBase; }
    public void setSalarioBase(BigDecimal salarioBase) { this.salarioBase = salarioBase; }

    public String getEntidadBancaria() { return entidadBancaria; }
    public void setEntidadBancaria(String entidadBancaria) { this.entidadBancaria = entidadBancaria; }

    public String getNumeroCuentaBancaria() { return numeroCuentaBancaria; }
    public void setNumeroCuentaBancaria(String numeroCuentaBancaria) { this.numeroCuentaBancaria = numeroCuentaBancaria; }

    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String tipoCuenta) { this.tipoCuenta = tipoCuenta; }

    public String getSeguroSocial() { return seguroSocial; }
    public void setSeguroSocial(String seguroSocial) { this.seguroSocial = seguroSocial; }

    public String getRolSistema() { return rolSistema; }
    public void setRolSistema(String rolSistema) { this.rolSistema = rolSistema; }

    public boolean isRequiereFirmaDigital() { return requiereFirmaDigital; }
    public void setRequiereFirmaDigital(boolean requiereFirmaDigital) { this.requiereFirmaDigital = requiereFirmaDigital; }

    public String getNumeroCarnetInstitucional() { return numeroCarnetInstitucional; }
    public void setNumeroCarnetInstitucional(String numeroCarnetInstitucional) { this.numeroCarnetInstitucional = numeroCarnetInstitucional; }

    public String getUsuarioCreacion() { return usuarioCreacion; }
    public void setUsuarioCreacion(String usuarioCreacion) { this.usuarioCreacion = usuarioCreacion; }

    public LocalDateTime getFechaHoraCreacion() { return fechaHoraCreacion; }
    public void setFechaHoraCreacion(LocalDateTime fechaHoraCreacion) { this.fechaHoraCreacion = fechaHoraCreacion; }

    public String getUsuarioModificacion() { return usuarioModificacion; }
    public void setUsuarioModificacion(String usuarioModificacion) { this.usuarioModificacion = usuarioModificacion; }

    public LocalDateTime getFechaHoraModificacion() { return fechaHoraModificacion; }
    public void setFechaHoraModificacion(LocalDateTime fechaHoraModificacion) { this.fechaHoraModificacion = fechaHoraModificacion; }

    public String getDistritoJudicial() { return distritoJudicial; }
    public void setDistritoJudicial(String distritoJudicial) { this.distritoJudicial = distritoJudicial; }
    public String getTipoJuez() { return tipoJuez; }
    public void setTipoJuez(String tipoJuez) { this.tipoJuez = tipoJuez; }
    public String getTipoAuxiliar() { return tipoAuxiliar; }
    public void setTipoAuxiliar(String tipoAuxiliar) { this.tipoAuxiliar = tipoAuxiliar; }
    public String getIdiomas() { return idiomas; }
    public void setIdiomas(String idiomas) { this.idiomas = idiomas; }
}
