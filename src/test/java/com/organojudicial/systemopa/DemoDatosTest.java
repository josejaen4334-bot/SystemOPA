package com.organojudicial.systemopa;

import com.organojudicial.systemopa.Catalogo.Catalogos;
import com.organojudicial.systemopa.Catalogo.Catalogos.EstadoAudiencia;
import com.organojudicial.systemopa.Catalogo.Catalogos.TipoAudiencia;
import com.organojudicial.systemopa.Config.DemoDatos;
import com.organojudicial.systemopa.Config.DemoDatos.*;
import com.organojudicial.systemopa.Service.ValidadorAgenda;
import com.organojudicial.systemopa.Service.ValidadorAgenda.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La agenda de demostración tiene que cumplir las mismas reglas que exige la aplicación. */
class DemoDatosTest {

    @Test
    void laAgendaDeDemostracionNoTieneChoquesNiErrores() {
        for (LocalDate hoy : new LocalDate[]{LocalDate.of(2027, 1, 13), LocalDate.of(2027, 1, 16), LocalDate.of(2027, 3, 1)}) {
            verificar(DemoDatos.lunesDeReferencia(hoy));
        }
    }

    @Test
    void elVolumenDeDatosEsAlto() {
        LocalDate lunes = DemoDatos.lunesDeReferencia(LocalDate.of(2026, 12, 19));
        Set<String> cedulas = new HashSet<>();
        for (PersonalDemo p : DemoDatos.personal()) assertTrue(cedulas.add(p.cedula()), "cédula repetida " + p.cedula());
        Set<String> salas = new HashSet<>();
        for (SalaDemo s : DemoDatos.salas()) assertTrue(salas.add(s.codigo()), "sala repetida " + s.codigo());
        Set<String> causas = new HashSet<>();
        for (CausaDemo c : DemoDatos.causas()) assertTrue(causas.add(c.numero()), "causa repetida " + c.numero());
        assertTrue(cedulas.size() >= 250, "personal: " + cedulas.size());
        assertTrue(salas.size() >= 25, "salas: " + salas.size());
        assertTrue(causas.size() >= 60, "causas: " + causas.size());
        int audiencias = DemoDatos.audiencias(lunes).size();
        assertTrue(audiencias >= 500, "audiencias: " + audiencias);
        System.out.println("personal=" + cedulas.size() + " salas=" + salas.size() + " causas=" + causas.size() + " audiencias=" + audiencias);
    }

    private void verificar(LocalDate lunes) {
        Map<String, ValidadorAgenda.Persona> personas = new HashMap<>();
        for (PersonalDemo p : DemoDatos.personal()) {
            personas.put(p.cedula(), new ValidadorAgenda.Persona(p.cedula(), p.nombre() + " " + p.apellido(), p.rol(), p.tipoJuez(),
                    p.tipoAuxiliar(), p.distrito(), "ACTIVO".equals(p.estado())));
        }
        Map<String, SalaInfo> salas = new HashMap<>();
        long id = 1;
        for (SalaDemo s : DemoDatos.salas()) salas.put(s.codigo(), new SalaInfo(id++, s.codigo(), s.tipo(), s.distrito(), true));
        Map<String, CausaInfo> causas = new HashMap<>();
        for (CausaDemo c : DemoDatos.causas()) {
            causas.put(c.numero(), new CausaInfo(c.numero(), "ACTIVA", c.distrito(), c.detenido(), c.fiscal(), c.defensor()));
            assertTrue(personas.containsKey(c.fiscal()) && "FISCAL".equals(personas.get(c.fiscal()).rol()), c.numero());
            assertTrue(personas.containsKey(c.defensor()) && "DEFENSOR".equals(personas.get(c.defensor()).rol()), c.numero());
        }
        List<Existente> aceptadas = new ArrayList<>();
        List<String> avisos = new ArrayList<>();
        long n = 100;
        for (AudienciaDemo d : DemoDatos.audiencias(lunes)) {
            TipoAudiencia tipo = Catalogos.buscar(TipoAudiencia.class, d.tipo());
            assertTrue(tipo != null, d.tipo());
            LocalDate fecha = lunes.plusDays(d.dia());
            assertTrue(fecha.getDayOfWeek().getValue() <= 5, "día hábil: " + d);
            SalaInfo sala = salas.get(d.sala());
            Propuesta p = new Propuesta(d.causa(), tipo, fecha, d.hora(), d.duracion(), sala.id(), d.jueces(), d.auxiliares(),
                    d.fiscal(), d.defensor(), d.interprete(), null);
            List<Existente> deLaCausa = aceptadas.stream().filter(e -> e.causa().equals(d.causa())).toList();
            Resultado r = ValidadorAgenda.validar(new Contexto(p, null, false, LocalDateTime.of(2000, 1, 1, 0, 0), personas, sala,
                    causas.get(d.causa()), aceptadas, deLaCausa));
            assertTrue(r.errores().isEmpty(), d + " -> " + r.errores());
            r.advertencias().forEach(a -> avisos.add(d.causa() + " " + d.tipo() + ": " + a.codigo()));
            EstadoAudiencia estado = Catalogos.buscar(EstadoAudiencia.class, d.estado());
            Map<String, String> quien = new HashMap<>();
            for (int i = 0; i < d.jueces().size(); i++) quien.put(d.jueces().get(i), i == 0 ? "JUEZ_PRESIDENTE" : "JUEZ_INTEGRANTE");
            for (String a : d.auxiliares()) quien.put(a, "AUXILIAR");
            if (d.fiscal() != null) quien.put(d.fiscal(), "FISCAL");
            if (d.defensor() != null) quien.put(d.defensor(), "DEFENSOR");
            LocalDateTime ini = LocalDateTime.of(fecha, d.hora());
            aceptadas.add(new Existente(n++, d.causa(), tipo, ini, ini.plusMinutes(d.duracion()), d.sala(), estado, quien));
        }
        assertEquals(List.of(), avisos, "La agenda de demostración no debería generar advertencias");
    }
}
