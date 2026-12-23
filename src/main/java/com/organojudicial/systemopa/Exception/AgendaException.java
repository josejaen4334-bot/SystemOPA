package com.organojudicial.systemopa.Exception;

import com.organojudicial.systemopa.Service.ValidadorAgenda.Resultado;

/** La agenda rechazó (errores) o pide confirmar (solo advertencias) una audiencia. Se responde con 409. */
public class AgendaException extends RuntimeException {
    private final transient Resultado resultado;

    public AgendaException(Resultado resultado) {
        super(resultado.errores().isEmpty()
                ? resultado.advertencias().get(0).mensaje()
                : resultado.errores().get(0).mensaje());
        this.resultado = resultado;
    }

    public Resultado getResultado() { return resultado; }
}
