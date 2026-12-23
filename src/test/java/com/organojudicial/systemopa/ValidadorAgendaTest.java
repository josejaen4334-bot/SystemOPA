package com.organojudicial.systemopa;

import com.organojudicial.systemopa.Catalogo.Catalogos.EstadoAudiencia;
import com.organojudicial.systemopa.Catalogo.Catalogos.TipoAudiencia;
import com.organojudicial.systemopa.Service.ValidadorAgenda;
import com.organojudicial.systemopa.Service.ValidadorAgenda.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas de las reglas anti-choques y de competencia (no necesitan Spring ni base de datos). */
class ValidadorAgendaTest {

    // Lunes 11 de enero de 2027 (no es feriado)
    static final LocalDate LUNES = LocalDate.of(2027, 1, 11);
    static final LocalDateTime AHORA = LocalDateTime.of(2027, 1, 4, 9, 0);

    static final Persona GARANTIAS1 = new Persona("1", "Juez Garantías Uno", "JUEZ", "JUEZ_GARANTIAS", null, "PRIMERO", true);
    static final Persona GARANTIAS2 = new Persona("2", "Juez Garantías Dos", "JUEZ", "JUEZ_GARANTIAS", null, "PRIMERO", true);
    static final Persona T1 = new Persona("t1", "Juez Juicio A", "JUEZ", "TRIBUNAL_JUICIO", null, "PRIMERO", true);
    static final Persona T2 = new Persona("t2", "Juez Juicio B", "JUEZ", "TRIBUNAL_JUICIO", null, "PRIMERO", true);
    static final Persona T3 = new Persona("t3", "Juez Juicio C", "JUEZ", "TRIBUNAL_JUICIO", null, "PRIMERO", true);
    static final Persona AUX_SALA1 = new Persona("a1", "Aux Sala Uno", "AUXILIAR", null, "AUXILIAR_SALA", "PRIMERO", true);
    static final Persona AUX_SALA2 = new Persona("a2", "Aux Sala Dos", "AUXILIAR", null, "AUXILIAR_SALA", "PRIMERO", true);
    static final Persona SEGURIDAD = new Persona("a3", "Agente Seguridad", "AUXILIAR", null, "AGENTE_SEGURIDAD", "PRIMERO", true);
    static final Persona INTERPRETE = new Persona("a4", "Intérprete", "AUXILIAR", null, "INTERPRETE", "PRIMERO", true);
    static final Persona DIRECTOR = new Persona("a5", "Director", "AUXILIAR", null, "DIRECTOR_OFICINA_JUDICIAL", "PRIMERO", true);
    static final Persona FISCAL = new Persona("f1", "Fiscal Uno", "FISCAL", null, null, "PRIMERO", true);
    static final Persona DEFENSOR = new Persona("d1", "Defensor Uno", "DEFENSOR", null, null, "PRIMERO", true);
    static final Persona JUBILADO = new Persona("j9", "Juez Jubilado", "JUEZ", "JUEZ_GARANTIAS", null, "PRIMERO", false);

    static final SalaInfo SALA1 = new SalaInfo(1L, "SALA-1", "SALA_AUDIENCIAS", "PRIMERO", true);
    static final SalaInfo SALA2 = new SalaInfo(2L, "SALA-2", "SALA_AUDIENCIAS", "PRIMERO", true);
    static final SalaInfo JURADOS = new SalaInfo(3L, "SALA-J", "SALA_JURADOS", "PRIMERO", true);
    static final CausaInfo CAUSA = new CausaInfo("2027-001", "ABIERTA", "PRIMERO", false, "f1", "d1");

    static Map<String, Persona> todos() {
        Map<String, Persona> m = new HashMap<>();
        for (Persona p : List.of(GARANTIAS1, GARANTIAS2, T1, T2, T3, AUX_SALA1, AUX_SALA2, SEGURIDAD, INTERPRETE,
                DIRECTOR, FISCAL, DEFENSOR, JUBILADO)) m.put(p.cedula(), p);
        return m;
    }

    static Propuesta propuesta(TipoAudiencia tipo, LocalTime hora, int dur, Long sala, List<String> jueces, List<String> aux) {
        return new Propuesta("2027-001", tipo, LUNES, hora, dur, sala, jueces, aux, "f1", "d1", false, null);
    }

    static Propuesta basica() {
        return propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, 1L, List.of("1"), List.of("a1"));
    }

    static Existente existente(long id, TipoAudiencia tipo, LocalTime hora, int dur, String sala, EstadoAudiencia estado,
                               Map<String, String> personas) {
        LocalDateTime ini = LocalDateTime.of(LUNES, hora);
        return new Existente(id, "2027-777", tipo, ini, ini.plusMinutes(dur), sala, estado, personas);
    }

    static Resultado validar(Propuesta p, SalaInfo sala, List<Existente> existentes, List<Existente> deLaCausa) {
        return validar(p, sala, CAUSA, existentes, deLaCausa, null);
    }

    static Resultado validar(Propuesta p, SalaInfo sala, CausaInfo causa, List<Existente> existentes,
                             List<Existente> deLaCausa, Long idActual) {
        return ValidadorAgenda.validar(new Contexto(p, idActual, true, AHORA, todos(), sala, causa, existentes, deLaCausa));
    }

    static boolean tiene(List<Hallazgo> l, String codigo) {
        return l.stream().anyMatch(h -> h.codigo().equals(codigo));
    }

    @Test
    void audienciaCorrectaNoTieneErroresNiAdvertencias() {
        Resultado r = validar(basica(), SALA1, List.of(), List.of());
        assertTrue(r.valido(), r.errores().toString());
        assertTrue(r.advertencias().isEmpty(), r.advertencias().toString());
    }

    @Test
    void salaOcupadaALaMismaHora() {
        Existente e = existente(10, TipoAudiencia.MEDIDAS_CAUTELARES, LocalTime.of(9, 30), 60, "sala-1",
                EstadoAudiencia.PENDIENTE, Map.of("2", "JUEZ_PRESIDENTE", "a2", "AUXILIAR"));
        Resultado r = validar(basica(), SALA1, List.of(e), List.of());
        assertTrue(tiene(r.errores(), "SALA_OCUPADA"));
        assertFalse(tiene(r.errores(), "JUEZ_OCUPADO"));
        assertEquals(10L, r.errores().get(0).audienciaId());
    }

    @Test
    void mismaHoraEnOtraSalaNoChoca() {
        Existente e = existente(10, TipoAudiencia.MEDIDAS_CAUTELARES, LocalTime.of(9, 0), 60, "SALA-2",
                EstadoAudiencia.PENDIENTE, Map.of("2", "JUEZ_PRESIDENTE", "a2", "AUXILIAR"));
        assertTrue(validar(basica(), SALA1, List.of(e), List.of()).valido());
    }

    @Test
    void juezAuxiliarFiscalYDefensorOcupadosEnOtraSala() {
        Existente e = existente(11, TipoAudiencia.MEDIDAS_CAUTELARES, LocalTime.of(9, 30), 60, "SALA-2",
                EstadoAudiencia.CONFIRMADA,
                Map.of("1", "JUEZ_PRESIDENTE", "a1", "AUXILIAR", "f1", "FISCAL", "d1", "DEFENSOR"));
        Resultado r = validar(basica(), SALA1, List.of(e), List.of());
        assertTrue(tiene(r.errores(), "JUEZ_OCUPADO"));
        assertTrue(tiene(r.errores(), "AUXILIAR_OCUPADO"));
        assertTrue(tiene(r.errores(), "FISCAL_OCUPADO"));
        assertTrue(tiene(r.errores(), "DEFENSOR_OCUPADO"));
        assertFalse(tiene(r.errores(), "SALA_OCUPADA"));
    }

    @Test
    void audienciasQueSoloSeTocanNoChocan() {
        // existente 08:15–09:00, nueva 09:00–09:45
        Existente e = existente(12, TipoAudiencia.MEDIDAS_CAUTELARES, LocalTime.of(8, 15), 45, "SALA-1",
                EstadoAudiencia.PENDIENTE, Map.of("1", "JUEZ_PRESIDENTE", "a1", "AUXILIAR"));
        assertTrue(validar(basica(), SALA1, List.of(e), List.of()).valido());
    }

    @Test
    void audienciaSuspendidaOCanceladaNoOcupa() {
        for (EstadoAudiencia est : new EstadoAudiencia[]{EstadoAudiencia.SUSPENDIDA, EstadoAudiencia.CANCELADA}) {
            Existente e = existente(13, TipoAudiencia.MEDIDAS_CAUTELARES, LocalTime.of(9, 0), 60, "SALA-1", est,
                    Map.of("1", "JUEZ_PRESIDENTE", "a1", "AUXILIAR"));
            assertTrue(validar(basica(), SALA1, List.of(e), List.of()).valido(), est.name());
        }
    }

    @Test
    void alEditarSeIgnoraLaPropiaAudiencia() {
        Existente yo = existente(14, TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, "SALA-1",
                EstadoAudiencia.PENDIENTE, Map.of("1", "JUEZ_PRESIDENTE", "a1", "AUXILIAR"));
        Resultado r = validar(basica(), SALA1, CAUSA, List.of(yo), List.of(), 14L);
        assertTrue(r.valido(), r.errores().toString());
    }

    @Test
    void cruceQueAtraviesaLaMedianoche() {
        // audiencia de la víspera 23:30 con 120 min -> termina 01:30 del lunes
        LocalDateTime ini = LocalDateTime.of(LUNES.minusDays(1), LocalTime.of(23, 30));
        Existente e = new Existente(15L, "2027-777", TipoAudiencia.HABEAS_CORPUS, ini, ini.plusMinutes(120), "SALA-1",
                EstadoAudiencia.PENDIENTE, Map.of("a1", "AUXILIAR"));
        Propuesta p = propuesta(TipoAudiencia.LEGALIZACION_APREHENSION, LocalTime.of(1, 0), 30, 1L, List.of("1"), List.of("a1"));
        Resultado r = validar(p, SALA1, List.of(e), List.of());
        assertTrue(tiene(r.errores(), "SALA_OCUPADA"));
        assertTrue(tiene(r.errores(), "AUXILIAR_OCUPADO"));
    }

    @Test
    void juezNoCompetente() {
        Propuesta p = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, 1L, List.of("t1"), List.of("a1"));
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of()).errores(), "JUEZ_NO_COMPETENTE"));
    }

    @Test
    void juicioOralExigeTresJueces() {
        Propuesta uno = propuesta(TipoAudiencia.JUICIO_ORAL, LocalTime.of(9, 0), 240, 1L, List.of("t1"), List.of("a1"));
        assertTrue(tiene(validar(uno, SALA1, List.of(), List.of()).errores(), "JUECES_INSUFICIENTES"));
        Propuesta tres = propuesta(TipoAudiencia.JUICIO_ORAL, LocalTime.of(9, 0), 240, 1L, List.of("t1", "t2", "t3"), List.of("a1"));
        Resultado r = validar(tres, SALA1, List.of(), List.of());
        assertTrue(r.valido(), r.errores().toString());
    }

    @Test
    void juezRepetidoEnElTribunal() {
        Propuesta p = propuesta(TipoAudiencia.JUICIO_ORAL, LocalTime.of(9, 0), 240, 1L, List.of("t1", "t1", "t2"), List.of("a1"));
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of()).errores(), "JUEZ_DUPLICADO"));
    }

    @Test
    void juicioConJuradosNecesitaSalaDeJurados() {
        Propuesta p = propuesta(TipoAudiencia.JUICIO_JURADOS, LocalTime.of(9, 0), 360, 1L, List.of("t1"), List.of("a1"));
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of()).errores(), "SALA_NO_APTA"));
        Propuesta ok = propuesta(TipoAudiencia.JUICIO_JURADOS, LocalTime.of(9, 0), 360, 3L, List.of("t1"), List.of("a1"));
        assertFalse(tiene(validar(ok, JURADOS, List.of(), List.of()).errores(), "SALA_NO_APTA"));
    }

    @Test
    void auxiliarDeSalaEsObligatorio() {
        Propuesta sin = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, 1L, List.of("1"), List.of());
        assertTrue(tiene(validar(sin, SALA1, List.of(), List.of()).errores(), "AUXILIAR_SALA_REQUERIDO"));
        Propuesta soloSeguridad = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, 1L, List.of("1"), List.of("a3"));
        assertTrue(tiene(validar(soloSeguridad, SALA1, List.of(), List.of()).errores(), "AUXILIAR_SALA_REQUERIDO"));
    }

    @Test
    void cargoNoAsignableYRolIncorrecto() {
        Propuesta p = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, 1L, List.of("1", "f1"), List.of("a1", "a5"));
        Resultado r = validar(p, SALA1, List.of(), List.of());
        assertTrue(tiene(r.errores(), "AUXILIAR_NO_ASIGNABLE"));
        assertTrue(tiene(r.errores(), "ROL_INCORRECTO"));
    }

    @Test
    void personalInactivoOInexistente() {
        Propuesta p = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, 1L, List.of("j9"), List.of("a1", "zzz"));
        Resultado r = validar(p, SALA1, List.of(), List.of());
        assertEquals(2L, r.errores().stream().filter(h -> h.codigo().equals("PERSONAL_NO_ACTIVO")).count());
    }

    @Test
    void interpreteRequerido() {
        Propuesta p = new Propuesta("2027-001", TipoAudiencia.FORMULACION_IMPUTACION, LUNES, LocalTime.of(9, 0), 45, 1L,
                List.of("1"), List.of("a1"), "f1", "d1", true, null);
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of()).errores(), "INTERPRETE_REQUERIDO"));
        Propuesta ok = new Propuesta("2027-001", TipoAudiencia.FORMULACION_IMPUTACION, LUNES, LocalTime.of(9, 0), 45, 1L,
                List.of("1"), List.of("a1", "a4"), "f1", "d1", true, null);
        assertTrue(validar(ok, SALA1, List.of(), List.of()).valido());
    }

    @Test
    void imparcialidadJuezDeInvestigacionNoPresideLaAcusacion() {
        Existente previa = existente(20, TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, "SALA-2",
                EstadoAudiencia.REALIZADA, Map.of("1", "JUEZ_PRESIDENTE"));
        Propuesta p = propuesta(TipoAudiencia.FORMULACION_ACUSACION, LocalTime.of(14, 0), 90, 1L, List.of("1"), List.of("a1"));
        Resultado r = validar(p, SALA1, List.of(), List.of(previa));
        assertTrue(tiene(r.errores(), "IMPARCIALIDAD"));
        // otro juez de garantías sí puede
        Propuesta otro = propuesta(TipoAudiencia.FORMULACION_ACUSACION, LocalTime.of(14, 0), 90, 1L, List.of("2"), List.of("a1"));
        assertFalse(tiene(validar(otro, SALA1, List.of(), List.of(previa)).errores(), "IMPARCIALIDAD"));
    }

    @Test
    void imparcialidadIgnoraAudienciasCanceladas() {
        Existente previa = existente(21, TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 45, "SALA-2",
                EstadoAudiencia.CANCELADA, Map.of("1", "JUEZ_PRESIDENTE"));
        Propuesta p = propuesta(TipoAudiencia.FORMULACION_ACUSACION, LocalTime.of(14, 0), 90, 1L, List.of("1"), List.of("a1"));
        assertFalse(tiene(validar(p, SALA1, List.of(), List.of(previa)).errores(), "IMPARCIALIDAD"));
    }

    @Test
    void juezDeJuicioNoPudoConocerLaIntermedia() {
        // un juez del tribunal de juicio que ya intervino en la intermedia no puede integrar el juicio
        Existente previa = existente(22, TipoAudiencia.FORMULACION_ACUSACION, LocalTime.of(9, 0), 90, "SALA-2",
                EstadoAudiencia.REALIZADA, Map.of("t1", "JUEZ_PRESIDENTE"));
        Propuesta p = propuesta(TipoAudiencia.JUICIO_ORAL, LocalTime.of(9, 0), 240, 1L, List.of("t1", "t2", "t3"), List.of("a1"));
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of(previa)).errores(), "IMPARCIALIDAD"));
    }

    @Test
    void causaCerradaOInexistenteYSalaInactiva() {
        CausaInfo cerrada = new CausaInfo("2027-001", "CERRADA", "PRIMERO", false, null, null);
        assertTrue(tiene(validar(basica(), SALA1, cerrada, List.of(), List.of(), null).errores(), "CAUSA_CERRADA"));
        assertTrue(tiene(validar(basica(), SALA1, null, List.of(), List.of(), null).errores(), "CAUSA_INEXISTENTE"));
        SalaInfo inactiva = new SalaInfo(9L, "SALA-9", "SALA_AUDIENCIAS", "PRIMERO", false);
        assertTrue(tiene(validar(basica(), inactiva, List.of(), List.of()).errores(), "SALA_INACTIVA"));
    }

    @Test
    void fechaPasadaSoloSeVerificaSiCambiaLaFecha() {
        Propuesta pasada = new Propuesta("2027-001", TipoAudiencia.FORMULACION_IMPUTACION, LocalDate.of(2027, 1, 3),
                LocalTime.of(9, 0), 45, 1L, List.of("1"), List.of("a1"), "f1", "d1", false, null);
        assertTrue(tiene(validar(pasada, SALA1, List.of(), List.of()).errores(), "FECHA_PASADA"));
        Resultado sinCambio = ValidadorAgenda.validar(new Contexto(pasada, 5L, false, AHORA, todos(), SALA1, CAUSA, List.of(), List.of()));
        assertFalse(tiene(sinCambio.errores(), "FECHA_PASADA"));
    }

    @Test
    void duracionInvalida() {
        Propuesta p = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 5, 1L, List.of("1"), List.of("a1"));
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of()).errores(), "DURACION_INVALIDA"));
        Propuesta larga = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 601, 1L, List.of("1"), List.of("a1"));
        assertTrue(tiene(validar(larga, SALA1, List.of(), List.of()).errores(), "DURACION_INVALIDA"));
    }

    @Test
    void advertenciasDeHorarioYFeriado() {
        Propuesta tarde = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(16, 30), 45, 1L, List.of("1"), List.of("a1"));
        assertTrue(tiene(validar(tarde, SALA1, List.of(), List.of()).advertencias(), "FUERA_DE_HORARIO"));
        // sábado
        Propuesta sab = new Propuesta("2027-001", TipoAudiencia.FORMULACION_IMPUTACION, LocalDate.of(2027, 1, 16),
                LocalTime.of(9, 0), 45, 1L, List.of("1"), List.of("a1"), "f1", "d1", false, null);
        assertTrue(tiene(validar(sab, SALA1, List.of(), List.of()).advertencias(), "FUERA_DE_HORARIO"));
        // 3 de noviembre: Separación de Panamá de Colombia (feriado nacional)
        Propuesta fer = new Propuesta("2027-001", TipoAudiencia.FORMULACION_IMPUTACION, LocalDate.of(2027, 11, 3),
                LocalTime.of(9, 0), 45, 1L, List.of("1"), List.of("a1"), "f1", "d1", false, null);
        assertTrue(tiene(validar(fer, SALA1, List.of(), List.of()).advertencias(), "DIA_FERIADO"));
    }

    @Test
    void audienciaUrgenteNoAdviertePorHorario() {
        Propuesta noche = propuesta(TipoAudiencia.LEGALIZACION_APREHENSION, LocalTime.of(22, 0), 30, 1L, List.of("1"), List.of("a1"));
        assertFalse(tiene(validar(noche, SALA1, List.of(), List.of()).advertencias(), "FUERA_DE_HORARIO"));
    }

    @Test
    void plazoLegalExcedido() {
        Propuesta p = new Propuesta("2027-001", TipoAudiencia.LEGALIZACION_APREHENSION, LUNES, LocalTime.of(9, 0), 30, 1L,
                List.of("1"), List.of("a1"), "f1", "d1", false, LUNES.minusDays(3));
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of()).advertencias(), "PLAZO_LEGAL_EXCEDIDO"));
    }

    @Test
    void sinFiscalSinDefensorYSinSeguridad() {
        CausaInfo detenido = new CausaInfo("2027-001", "ABIERTA", "PRIMERO", true, null, null);
        Propuesta p = new Propuesta("2027-001", TipoAudiencia.FORMULACION_IMPUTACION, LUNES, LocalTime.of(9, 0), 45, 1L,
                List.of("1"), List.of("a1"), null, null, false, null);
        List<Hallazgo> adv = validar(p, SALA1, detenido, List.of(), List.of(), null).advertencias();
        assertTrue(tiene(adv, "SIN_FISCAL"));
        assertTrue(tiene(adv, "SIN_DEFENSOR"));
        assertTrue(tiene(adv, "SIN_SEGURIDAD"));
    }

    @Test
    void duracionAtipicaYDistritoDistinto() {
        Propuesta p = propuesta(TipoAudiencia.FORMULACION_IMPUTACION, LocalTime.of(9, 0), 300, 1L, List.of("1"), List.of("a1"));
        assertTrue(tiene(validar(p, SALA1, List.of(), List.of()).advertencias(), "DURACION_ATIPICA"));
        SalaInfo otroDistrito = new SalaInfo(7L, "SALA-C", "SALA_AUDIENCIAS", "SEGUNDO", true);
        assertTrue(tiene(validar(basica(), otroDistrito, List.of(), List.of()).advertencias(), "DISTRITO_DISTINTO"));
    }

    @Test
    void solapeEsSimetricoYExcluyeExtremos() {
        LocalDateTime a = LocalDateTime.of(LUNES, LocalTime.of(9, 0));
        LocalDateTime b = a.plusMinutes(30);
        assertTrue(ValidadorAgenda.solapa(a, b, a.plusMinutes(29), b.plusMinutes(10)));
        assertTrue(ValidadorAgenda.solapa(a.plusMinutes(29), b.plusMinutes(10), a, b));
        assertFalse(ValidadorAgenda.solapa(a, b, b, b.plusMinutes(10)));
        assertTrue(ValidadorAgenda.solapa(a, b, a.minusMinutes(60), b.plusMinutes(60)));
    }
}
