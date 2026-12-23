package com.organojudicial.systemopa.Service;

import com.organojudicial.systemopa.Catalogo.Catalogos.*;
import com.organojudicial.systemopa.Catalogo.Feriados;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reglas de la agenda del SPA (Anti-Choques y competencia). Es Java puro, sin Spring ni base de datos:
 * el servicio le entrega los datos ya cargados y aquí solo se decide qué es error y qué es advertencia.
 * Los códigos y mensajes están documentados en docs/API.md (sección 8.4).
 */
public final class ValidadorAgenda {

    private ValidadorAgenda() {}

    public static final LocalTime INICIO_HABIL = LocalTime.of(8, 0);
    public static final LocalTime FIN_HABIL = LocalTime.of(17, 0);
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    // ── Datos de entrada ────────────────────────────────────────────
    public record Hallazgo(String codigo, String nivel, String campo, String mensaje, Long audienciaId) {}

    public record Resultado(List<Hallazgo> errores, List<Hallazgo> advertencias) {
        public boolean valido() { return errores.isEmpty(); }
    }

    public record Persona(String cedula, String nombre, String rol, String tipoJuez, String tipoAuxiliar,
                          String distrito, boolean activo) {}

    public record SalaInfo(Long id, String codigo, String tipo, String distrito, boolean activa) {}

    public record CausaInfo(String numero, String estado, String distrito, boolean detenido,
                            String fiscalCedula, String defensorCedula) {}

    /** Audiencia ya guardada; personas = cédula → función (JUEZ_PRESIDENTE, AUXILIAR, ...). */
    public record Existente(Long id, String causa, TipoAudiencia tipo, LocalDateTime inicio, LocalDateTime fin,
                            String salaCodigo, EstadoAudiencia estado, Map<String, String> personas) {}

    public record Propuesta(String causa, TipoAudiencia tipo, LocalDate fecha, LocalTime hora, Integer duracion,
                            Long salaId, List<String> jueces, List<String> auxiliares, String fiscal,
                            String defensor, boolean requiereInterprete, LocalDate fechaSolicitud) {}

    /**
     * @param idActual       id de la audiencia que se edita (null si es nueva); se ignora en los cruces
     * @param fechaCambiada  true si es nueva o cambió la fecha/hora (activa FECHA_PASADA y anticipación)
     * @param existentes     audiencias de la víspera, el día y el día siguiente (cualquier causa)
     * @param deLaCausa      todas las audiencias de la misma causa (para la imparcialidad)
     */
    public record Contexto(Propuesta propuesta, Long idActual, boolean fechaCambiada, LocalDateTime ahora,
                           Map<String, Persona> personas, SalaInfo sala, CausaInfo causa,
                           List<Existente> existentes, List<Existente> deLaCausa) {}

    // ── Utilidades que también usa el servicio ───────────────────────
    public static boolean solapa(LocalDateTime inicioA, LocalDateTime finA, LocalDateTime inicioB, LocalDateTime finB) {
        return inicioA.isBefore(finB) && inicioB.isBefore(finA);
    }

    public static String rango(Existente e, LocalDate referencia) {
        boolean mismoDia = e.inicio().toLocalDate().equals(referencia);
        String ini = (mismoDia ? HM : DM).format(e.inicio());
        return "de " + ini + " a " + HM.format(e.fin());
    }

    /**
     * Imparcialidad (CPP): quien conoció la investigación no preside la audiencia de acusación, y quien conoció
     * la investigación o la fase intermedia no integra el tribunal de juicio. Devuelve la audiencia previa que
     * lo impide, o null si no hay problema. Las suspendidas y canceladas no cuentan.
     */
    public static Existente audienciaPreviaIncompatible(TipoAudiencia tipo, String cedula, List<Existente> deLaCausa, Long idActual) {
        if (tipo != TipoAudiencia.FORMULACION_ACUSACION && tipo != TipoAudiencia.JUICIO_ORAL
                && tipo != TipoAudiencia.JUICIO_JURADOS) return null;
        for (Existente e : deLaCausa) {
            if (e.id() != null && e.id().equals(idActual)) continue;
            if (e.tipo() == null || e.estado() == EstadoAudiencia.CANCELADA || e.estado() == EstadoAudiencia.SUSPENDIDA) continue;
            String f = e.personas().get(cedula);
            if (f == null || !f.startsWith("JUEZ")) continue;
            boolean previa = e.tipo().etapa == Etapa.INVESTIGACION
                    || (tipo != TipoAudiencia.FORMULACION_ACUSACION && e.tipo().etapa == Etapa.INTERMEDIA);
            if (previa) return e;
        }
        return null;
    }

    // ── Validación ──────────────────────────────────────────────────
    public static Resultado validar(Contexto c) {
        List<Hallazgo> err = new ArrayList<>();
        List<Hallazgo> adv = new ArrayList<>();
        Propuesta p = c.propuesta();
        TipoAudiencia tipo = p.tipo();

        if (tipo == null) error(err, "TIPO_INVALIDO", "tipo", "Elija un tipo de audiencia del catálogo.");
        int dur = p.duracion() == null ? 0 : p.duracion();
        if (dur < 10 || dur > 600) error(err, "DURACION_INVALIDA", "duracion", "La duración debe estar entre 10 y 600 minutos.");
        LocalDateTime inicio = LocalDateTime.of(p.fecha(), p.hora());
        LocalDateTime fin = inicio.plusMinutes(Math.max(dur, 0));

        if (c.fechaCambiada() && inicio.isBefore(c.ahora())) {
            error(err, "FECHA_PASADA", "fecha", "La fecha y la hora ya pasaron. Elija un momento futuro.");
        }

        // Causa
        CausaInfo causa = c.causa();
        if (causa == null) {
            error(err, "CAUSA_INEXISTENTE", "causa", "El expediente indicado no existe.");
        } else if ("CERRADA".equalsIgnoreCase(causa.estado())) {
            error(err, "CAUSA_CERRADA", "causa", "La causa " + causa.numero() + " está cerrada: no se pueden agendar audiencias.");
        }

        // Sala
        SalaInfo sala = c.sala();
        if (sala == null || !sala.activa()) {
            error(err, "SALA_INACTIVA", "salaId", "La sala no existe o está inactiva.");
        } else if (tipo != null && tipo.requiereSalaJurados && !"SALA_JURADOS".equals(sala.tipo())) {
            error(err, "SALA_NO_APTA", "salaId", "El juicio con Tribunal de Jurados necesita una sala de jurados; la sala "
                    + sala.codigo() + " no lo es.");
        }

        List<String> jueces = sinRepetidos(p.jueces(), err, "JUEZ_DUPLICADO", "juezCedulas", c);
        List<String> auxiliares = new ArrayList<>(new LinkedHashSet<>(p.auxiliares()));

        // Jueces: rol, estado, competencia y cantidad
        if (tipo != null) {
            if (jueces.size() != tipo.juecesRequeridos) {
                String msg = tipo.juecesRequeridos == 1
                        ? "Esta audiencia la preside un solo juez (hay " + jueces.size() + " asignados)."
                        : "Esta audiencia la celebra un tribunal de " + tipo.juecesRequeridos + " jueces (hay " + jueces.size() + " asignados).";
                error(err, "JUECES_INSUFICIENTES", "juezCedulas", msg);
            }
        } else if (jueces.isEmpty()) {
            error(err, "JUECES_INSUFICIENTES", "juezCedulas", "Asigne al menos un juez.");
        }
        for (String cedula : jueces) {
            Persona per = c.personas().get(cedula);
            if (!existeYActiva(per, cedula, "juezCedulas", err)) continue;
            if (!"JUEZ".equals(per.rol())) {
                error(err, "ROL_INCORRECTO", "juezCedulas", per.nombre() + " no es juez (su rol es " + per.rol() + ").");
                continue;
            }
            TipoJuez tj = Catalogos_buscar(TipoJuez.class, per.tipoJuez());
            if (tipo != null && (tj == null || !tipo.tiposJuez.contains(tj))) {
                error(err, "JUEZ_NO_COMPETENTE", "juezCedulas", per.nombre() + " (" + (tj == null ? "sin tipo de juez" : tj.nombre)
                        + ") no es competente para: " + tipo.nombre + ".");
            }
        }

        // Auxiliares: rol, estado, cargo asignable y auxiliar de sala obligatorio
        boolean haySala = false, hayInterprete = false, haySeguridad = false;
        for (String cedula : auxiliares) {
            Persona per = c.personas().get(cedula);
            if (!existeYActiva(per, cedula, "auxiliarCedulas", err)) continue;
            if (!"AUXILIAR".equals(per.rol())) {
                error(err, "ROL_INCORRECTO", "auxiliarCedulas", per.nombre() + " no es auxiliar judicial (su rol es " + per.rol() + ").");
                continue;
            }
            TipoAuxiliar ta = Catalogos_buscar(TipoAuxiliar.class, per.tipoAuxiliar());
            if (ta == null || !ta.asignable) {
                error(err, "AUXILIAR_NO_ASIGNABLE", "auxiliarCedulas", per.nombre() + " ("
                        + (ta == null ? "sin cargo definido" : ta.nombre) + ") no asiste a las audiencias.");
                continue;
            }
            haySala |= ta.cubreSala;
            hayInterprete |= ta == TipoAuxiliar.INTERPRETE;
            haySeguridad |= ta == TipoAuxiliar.AGENTE_SEGURIDAD;
        }
        if (!haySala) {
            error(err, "AUXILIAR_SALA_REQUERIDO", "auxiliarCedulas",
                    "Toda audiencia necesita al menos un Auxiliar de Sala (en las comarcas, un Oficial Mayor o Escribiente).");
        }
        if (p.requiereInterprete() && !hayInterprete) {
            error(err, "INTERPRETE_REQUERIDO", "auxiliarCedulas", "Se marcó que requiere intérprete: asigne uno.");
        }

        // Fiscal y defensor
        String fiscal = vacio(p.fiscal()) ? null : p.fiscal();
        String defensor = vacio(p.defensor()) ? null : p.defensor();
        verificarParte(fiscal, "FISCAL", "fiscalCedula", "fiscal", c, err);
        verificarParte(defensor, "DEFENSOR", "defensorCedula", "defensor", c, err);

        // Cruces de horario (sala, jueces, auxiliares, fiscal, defensor)
        Set<String> avisados = new HashSet<>();
        for (Existente e : c.existentes()) {
            if (!e.estado().bloquea || e.id() != null && e.id().equals(c.idActual())) continue;
            if (!solapa(inicio, fin, e.inicio(), e.fin())) continue;
            String donde = e.causa() + " " + rango(e, p.fecha());
            if (sala != null && e.salaCodigo() != null && e.salaCodigo().trim().equalsIgnoreCase(sala.codigo().trim())
                    && avisados.add("sala")) {
                error(err, "SALA_OCUPADA", "salaId", "La sala " + sala.codigo() + " ya tiene la audiencia " + donde + ".", e.id());
            }
            for (String cedula : jueces) cruce(e, cedula, "el juez", "JUEZ_OCUPADO", "juezCedulas", donde, c, err, avisados);
            for (String cedula : auxiliares) cruce(e, cedula, "el auxiliar", "AUXILIAR_OCUPADO", "auxiliarCedulas", donde, c, err, avisados);
            if (fiscal != null) cruce(e, fiscal, "el fiscal", "FISCAL_OCUPADO", "fiscalCedula", donde, c, err, avisados);
            if (defensor != null) cruce(e, defensor, "el defensor", "DEFENSOR_OCUPADO", "defensorCedula", donde, c, err, avisados);
        }

        // Imparcialidad: el juez que ya conoció la causa no preside la acusación ni integra el tribunal de juicio
        for (String cedula : jueces) {
            Existente previa = audienciaPreviaIncompatible(tipo, cedula, c.deLaCausa(), c.idActual());
            if (previa != null) {
                Persona per = c.personas().get(cedula);
                error(err, "IMPARCIALIDAD", "juezCedulas", (per == null ? cedula : per.nombre())
                        + " ya conoció esta causa en una etapa anterior (" + previa.tipo().nombre
                        + "); no puede intervenir en: " + tipo.nombre + ".", previa.id());
            }
        }

        // ── Advertencias ──
        if (tipo != null && !tipo.urgente) {
            DayOfWeek dia = p.fecha().getDayOfWeek();
            String feriado = Feriados.nombre(p.fecha());
            if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
                aviso(adv, "FUERA_DE_HORARIO", "fecha", "Cae en fin de semana: solo se atienden audiencias urgentes en turno de disponibilidad.");
            } else if (feriado != null) {
                aviso(adv, "DIA_FERIADO", "fecha", "Es feriado nacional (" + feriado + ").");
            } else if (p.hora().isBefore(INICIO_HABIL) || fin.isAfter(LocalDateTime.of(p.fecha(), FIN_HABIL))) {
                aviso(adv, "FUERA_DE_HORARIO", "hora", "Queda fuera del horario de audiencias (08:00 a 17:00).");
            }
        }
        if (tipo != null) {
            if (tipo.plazoMaxDias != null && p.fechaSolicitud() != null
                    && ChronoUnit.DAYS.between(p.fechaSolicitud(), p.fecha()) > tipo.plazoMaxDias) {
                aviso(adv, "PLAZO_LEGAL_EXCEDIDO", "fecha", "Pasa del plazo de " + tipo.plazoMaxDias
                        + (tipo.plazoMaxDias == 1 ? " día" : " días") + " que se da a «" + tipo.nombre
                        + "» contado desde la solicitud (" + p.fechaSolicitud() + ").");
            }
            if (tipo.anticipacionMinDias != null && c.fechaCambiada()
                    && ChronoUnit.DAYS.between(c.ahora().toLocalDate(), p.fecha()) < tipo.anticipacionMinDias) {
                aviso(adv, "ANTICIPACION_INSUFICIENTE", "fecha", "Esta audiencia se agenda con al menos " + tipo.anticipacionMinDias
                        + " días de anticipación.");
            }
            if (tipo.requiereFiscal && fiscal == null) aviso(adv, "SIN_FISCAL", "fiscalCedula", "No hay fiscal asignado.");
            if (tipo.requiereDefensor && defensor == null) aviso(adv, "SIN_DEFENSOR", "defensorCedula", "No hay defensor asignado.");
            if (dur >= 10 && (dur > 3 * tipo.duracionMin || dur * 4 < tipo.duracionMin)) {
                aviso(adv, "DURACION_ATIPICA", "duracion", "La duración (" + dur + " min) se aleja de lo habitual para este tipo (unos "
                        + tipo.duracionMin + " min).");
            }
            if (causa != null && causa.detenido() && !haySeguridad
                    && (tipo.etapa == Etapa.INVESTIGACION || tipo.etapa == Etapa.INTERMEDIA || tipo.etapa == Etapa.JUICIO)) {
                aviso(adv, "SIN_SEGURIDAD", "auxiliarCedulas", "La causa tiene un imputado detenido: se recomienda asignar un Agente de Seguridad.");
            }
        }
        List<String> otros = new ArrayList<>();
        if (sala != null && sala.distrito() != null) {
            if (causa != null && causa.distrito() != null && !causa.distrito().equals(sala.distrito()))
                otros.add("la causa es del distrito " + causa.distrito());
            for (String cedula : concat(jueces, auxiliares)) {
                Persona per = c.personas().get(cedula);
                if (per != null && per.distrito() != null && !per.distrito().equals(sala.distrito()))
                    otros.add(per.nombre() + " es del distrito " + per.distrito());
            }
            if (!otros.isEmpty()) {
                aviso(adv, "DISTRITO_DISTINTO", "salaId", "La sala es del distrito " + sala.distrito() + " pero "
                        + String.join("; ", otros) + ".");
            }
        }
        return new Resultado(err, adv);
    }

    // ── Piezas internas ─────────────────────────────────────────────
    private static <E extends Enum<E>> E Catalogos_buscar(Class<E> tipo, String codigo) {
        return com.organojudicial.systemopa.Catalogo.Catalogos.buscar(tipo, codigo);
    }

    private static boolean vacio(String s) { return s == null || s.isBlank(); }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> r = new ArrayList<>(a);
        r.addAll(b);
        return r;
    }

    private static List<String> sinRepetidos(List<String> original, List<Hallazgo> err, String codigo, String campo, Contexto c) {
        List<String> r = new ArrayList<>();
        for (String s : original) {
            if (r.contains(s)) {
                Persona per = c.personas().get(s);
                error(err, codigo, campo, (per == null ? s : per.nombre()) + " está repetido en la lista de jueces.");
            } else {
                r.add(s);
            }
        }
        return r;
    }

    private static boolean existeYActiva(Persona per, String cedula, String campo, List<Hallazgo> err) {
        if (per == null) {
            error(err, "PERSONAL_NO_ACTIVO", campo, "No existe personal con la cédula " + cedula + ".");
            return false;
        }
        if (!per.activo()) {
            error(err, "PERSONAL_NO_ACTIVO", campo, per.nombre() + " no está activo (jubilado, suspendido o con licencia).");
            return false;
        }
        return true;
    }

    private static void verificarParte(String cedula, String rolEsperado, String campo, String etiqueta,
                                       Contexto c, List<Hallazgo> err) {
        if (cedula == null) return;
        Persona per = c.personas().get(cedula);
        if (!existeYActiva(per, cedula, campo, err)) return;
        if (!rolEsperado.equals(per.rol())) {
            error(err, "ROL_INCORRECTO", campo, per.nombre() + " no es " + etiqueta + " (su rol es " + per.rol() + ").");
        }
    }

    private static void cruce(Existente e, String cedula, String etiqueta, String codigo, String campo, String donde,
                              Contexto c, List<Hallazgo> err, Set<String> avisados) {
        if (!e.personas().containsKey(cedula) || !avisados.add(codigo + cedula)) return;
        Persona per = c.personas().get(cedula);
        String nombre = per == null ? cedula : per.nombre();
        error(err, codigo, campo, "Cruce de horario: " + etiqueta + " " + nombre + " ya tiene la audiencia " + donde + ".", e.id());
    }

    private static void error(List<Hallazgo> lista, String codigo, String campo, String mensaje) {
        lista.add(new Hallazgo(codigo, "ERROR", campo, mensaje, null));
    }

    private static void error(List<Hallazgo> lista, String codigo, String campo, String mensaje, Long audienciaId) {
        lista.add(new Hallazgo(codigo, "ERROR", campo, mensaje, audienciaId));
    }

    private static void aviso(List<Hallazgo> lista, String codigo, String campo, String mensaje) {
        lista.add(new Hallazgo(codigo, "ADVERTENCIA", campo, mensaje, null));
    }

    /** Pone el nombre en minúsculas para comparar sin tildes ni mayúsculas (uso interno de pruebas). */
    static String normalizar(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }
}
