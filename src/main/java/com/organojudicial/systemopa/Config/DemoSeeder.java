package com.organojudicial.systemopa.Config;

import com.organojudicial.systemopa.Catalogo.Catalogos;
import com.organojudicial.systemopa.Catalogo.Catalogos.DistritoJudicial;
import com.organojudicial.systemopa.Catalogo.Catalogos.MotivoSuspension;
import com.organojudicial.systemopa.Catalogo.Catalogos.TipoAudiencia;
import com.organojudicial.systemopa.Config.DemoDatos.*;
import com.organojudicial.systemopa.Model.*;
import com.organojudicial.systemopa.Repository.*;
import com.organojudicial.systemopa.Service.AudienciaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Datos de DEMOSTRACIÓN (app.seed-demo-users=true): personal de todos los roles y tipos, salas, causas, la agenda
 * de una semana y las cuentas de acceso. Solo agrega lo que falta; la agenda solo se crea si no hay causas ni audiencias.
 * Desactívelo en producción con SEED_DEMO_USERS=false.
 */
@Component
@Order(1)
public class DemoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);

    private final PersonalRepository personal;
    private final UsuarioRepository usuarios;
    private final SalaRepository salas;
    private final CausaRepository causas;
    private final AudienciaRepository audiencias;
    private final NotificacionRepository notificaciones;
    private final PasswordEncoder encoder;
    private final boolean seedDemo;

    public DemoSeeder(PersonalRepository personal, UsuarioRepository usuarios, SalaRepository salas,
                      CausaRepository causas, AudienciaRepository audiencias, NotificacionRepository notificaciones,
                      PasswordEncoder encoder, @Value("${app.seed-demo-users:false}") boolean seedDemo) {
        this.personal = personal;
        this.usuarios = usuarios;
        this.salas = salas;
        this.causas = causas;
        this.audiencias = audiencias;
        this.notificaciones = notificaciones;
        this.encoder = encoder;
        this.seedDemo = seedDemo;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedDemo) return;
        log.warn("app.seed-demo-users=true: se cargan datos y cuentas de DEMOSTRACIÓN. Desactívelo en producción.");
        sembrarSalas();
        Map<String, Personal> gente = sembrarPersonal();
        if (causas.count() == 0 && audiencias.count() == 0) {
            sembrarAgenda(gente);
        }
    }

    private void sembrarSalas() {
        for (SalaDemo d : DemoDatos.salas()) {
            if (salas.existsByCodigoIgnoreCase(d.codigo())) continue;
            Sala s = new Sala();
            s.setCodigo(d.codigo());
            s.setNombre(d.nombre());
            s.setSede(d.sede());
            s.setDistritoJudicial(d.distrito());
            s.setTipo(d.tipo());
            s.setCapacidad(d.capacidad());
            s.setVideoconferencia(d.video());
            s.setActiva(true);
            salas.save(s);
        }
    }

    private Map<String, Personal> sembrarPersonal() {
        Map<String, Personal> mapa = new HashMap<>();
        int nuevos = 0, cuentas = 0;
        for (PersonalDemo d : DemoDatos.personal()) {
            Personal p = personal.findById(d.cedula()).orElse(null);
            if (p == null) {
                p = new Personal();
                p.setCedula(d.cedula());
                p.setPrimerNombre(d.nombre());
                p.setPrimerApellido(d.apellido());
                p.setNacionalidad("PANAMEÑA");
                p.setCargo(d.cargo());
                p.setDespachoAsignado(d.despacho());
                p.setFechaIngreso(LocalDate.of(2018, 3, 1));
                p.setTipoContrato("CARRERA_JUDICIAL");
                p.setEstadoLaboral(d.estado());
                if ("JUBILADO".equals(d.estado())) p.setFechaSalida(LocalDate.of(2024, 6, 30));
                p.setRolSistema(d.rol());
                p.setUsuarioCreacion("demo");
                p.setFechaHoraCreacion(LocalDateTime.now());
                p.setUsuarioModificacion("demo");
                p.setFechaHoraModificacion(LocalDateTime.now());
                nuevos++;
            }
            // Completa la clasificación del SPA en registros que venían de una versión anterior
            if (p.getTipoJuez() == null && "JUEZ".equals(p.getRolSistema())) p.setTipoJuez(d.tipoJuez());
            if (p.getTipoAuxiliar() == null && "AUXILIAR".equals(p.getRolSistema())) p.setTipoAuxiliar(d.tipoAuxiliar());
            if (p.getDistritoJudicial() == null) p.setDistritoJudicial(d.distrito());
            if (p.getSedeRegional() == null) {
                DistritoJudicial dj = Catalogos.buscar(DistritoJudicial.class, d.distrito());
                p.setSedeRegional(dj == null ? null : dj.nombre);
            }
            if (p.getIdiomas() == null) p.setIdiomas(d.idiomas());
            p = personal.save(p);
            mapa.put(p.getCedula(), p);

            if (d.clave() != null && "ACTIVO".equalsIgnoreCase(p.getEstadoLaboral()) && usuarios.findByCedula(d.cedula()).isEmpty()) {
                Usuario u = new Usuario();
                u.setCedula(d.cedula());
                u.setPassword(encoder.encode(d.clave()));
                u.setDebeCambiarClave(false);
                u.setPersonal(p);
                usuarios.save(u);
                cuentas++;
            }
        }
        log.info("Demostración: {} personas nuevas, {} cuentas nuevas.", nuevos, cuentas);
        return mapa;
    }

    private void sembrarAgenda(Map<String, Personal> gente) {
        for (CausaDemo d : DemoDatos.causas()) {
            Causa c = new Causa();
            c.setNumero(d.numero());
            c.setTitulo(d.titulo());
            c.setMateria("Penal");
            c.setDelito(d.delito());
            c.setEtapa(d.etapa());
            c.setDistritoJudicial(d.distrito());
            c.setImputado(d.imputado());
            c.setVictima(d.victima());
            c.setImputadoDetenido(d.detenido());
            c.setFiscalCedula(d.fiscal());
            c.setDefensorCedula(d.defensor());
            c.setEstado("ACTIVA");
            causas.save(c);
        }
        Map<String, Sala> porCodigo = new HashMap<>();
        for (Sala s : salas.findAll()) porCodigo.put(s.getCodigo(), s);

        LocalDate lunes = DemoDatos.lunesDeReferencia(LocalDate.now());
        LocalDateTime ahora = LocalDateTime.now();
        int n = 0;
        for (AudienciaDemo d : DemoDatos.audiencias(lunes)) {
            TipoAudiencia tipo = Catalogos.buscar(TipoAudiencia.class, d.tipo());
            Sala sala = porCodigo.get(d.sala());
            LocalDate fecha = lunes.plusDays(d.dia());
            Audiencia a = new Audiencia();
            a.setCausa(d.causa());
            a.setTipo(tipo.name());
            a.setTitulo(tipo.nombre);
            a.setFecha(fecha);
            a.setHora(d.hora());
            a.setDuracion(d.duracion());
            a.setSalaId(sala.getId());
            a.setSala(sala.getCodigo());
            a.setJuez(AudienciaService.nombreCorto(gente.get(d.jueces().get(0))));
            a.setRequiereInterprete(d.interprete());
            a.setFechaSolicitud(fecha.minusDays(Math.min(tipo.plazoMaxDias == null ? 5 : tipo.plazoMaxDias, 5)));
            String estado = d.estado();
            if (!"REALIZADA".equals(estado) && !"SUSPENDIDA".equals(estado) && LocalDateTime.of(fecha, d.hora()).isBefore(ahora)) {
                estado = "REALIZADA"; // lo que ya pasó esta semana figura como realizado
            }
            a.setEstado(estado);
            if (d.motivo() != null) a.setMotivoSuspension(Catalogos.buscar(MotivoSuspension.class, d.motivo()).name());
            int orden = 0;
            for (int i = 0; i < d.jueces().size(); i++) a.agregar(d.jueces().get(i), i == 0 ? "JUEZ_PRESIDENTE" : "JUEZ_INTEGRANTE", orden++);
            for (String aux : d.auxiliares()) a.agregar(aux, "AUXILIAR", orden++);
            if (d.fiscal() != null) a.agregar(d.fiscal(), "FISCAL", orden++);
            if (d.defensor() != null) a.agregar(d.defensor(), "DEFENSOR", orden);
            audiencias.save(a);
            n++;
        }
        Notificacion aviso = new Notificacion();
        aviso.setTitulo("Datos de demostración cargados");
        aviso.setMensaje("Se cargaron " + DemoDatos.causas().size() + " causas y " + n + " audiencias de ejemplo, sin cruces de horario.");
        aviso.setTipo("INFO");
        aviso.setLeida(false);
        aviso.setFechaHora(LocalDateTime.now());
        notificaciones.save(aviso);
        log.info("Demostración: {} causas y {} audiencias.", DemoDatos.causas().size(), n);
    }
}
