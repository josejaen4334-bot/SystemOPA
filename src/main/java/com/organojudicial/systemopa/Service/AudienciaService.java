package com.organojudicial.systemopa.Service;

import com.organojudicial.systemopa.Catalogo.Catalogos;
import com.organojudicial.systemopa.Catalogo.Catalogos.*;
import com.organojudicial.systemopa.DTO.*;
import com.organojudicial.systemopa.Exception.AgendaException;
import com.organojudicial.systemopa.Exception.NegocioException;
import com.organojudicial.systemopa.Model.*;
import com.organojudicial.systemopa.Repository.*;
import com.organojudicial.systemopa.Service.ValidadorAgenda.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * Agenda de audiencias: arma el contexto para {@link ValidadorAgenda}, guarda, cambia estados, calcula la
 * disponibilidad y propone asignaciones. Las operaciones que escriben se serializan con un cerrojo para que dos
 * personas no puedan agendar a la vez la misma sala o el mismo juez (la aplicación corre en un solo servidor).
 */
@Service
public class AudienciaService {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final AudienciaRepository audiencias;
    private final CausaRepository causas;
    private final PersonalRepository personal;
    private final SalaRepository salas;
    private final NotificacionRepository notificaciones;
    private final BitacoraService bitacora;
    private final TransactionTemplate tx;
    private final ReentrantLock cerrojo = new ReentrantLock();
    private final Random azar = new Random();

    public AudienciaService(AudienciaRepository audiencias, CausaRepository causas, PersonalRepository personal,
                            SalaRepository salas, NotificacionRepository notificaciones, BitacoraService bitacora,
                            PlatformTransactionManager transactionManager) {
        this.audiencias = audiencias;
        this.causas = causas;
        this.personal = personal;
        this.salas = salas;
        this.notificaciones = notificaciones;
        this.bitacora = bitacora;
        this.tx = new TransactionTemplate(transactionManager);
    }

    // ═════════════════════════ Utilidades ═════════════════════════

    public static String nombreCorto(Personal p) {
        return (p.getPrimerNombre() + " " + p.getPrimerApellido()).trim();
    }

    public static boolean estaActivo(Personal p) {
        return p != null && "ACTIVO".equalsIgnoreCase(p.getEstadoLaboral());
    }

    static ValidadorAgenda.Persona aPersona(Personal p) {
        return new ValidadorAgenda.Persona(p.getCedula(), nombreCorto(p), mayus(p.getRolSistema()), mayus(p.getTipoJuez()),
                mayus(p.getTipoAuxiliar()), mayus(p.getDistritoJudicial()), estaActivo(p));
    }

    private static String mayus(String s) { return s == null ? null : s.trim().toUpperCase(Locale.ROOT); }

    private static boolean vacio(String s) { return s == null || s.isBlank(); }

    private static EstadoAudiencia estadoDe(String s) {
        EstadoAudiencia e = Catalogos.buscar(EstadoAudiencia.class, s);
        return e == null ? EstadoAudiencia.PENDIENTE : e;
    }

    private Existente aExistente(Audiencia a) {
        LocalDateTime ini = LocalDateTime.of(a.getFecha(), a.getHora());
        Map<String, String> personas = new HashMap<>();
        for (AudienciaParticipante p : a.getParticipantes()) personas.put(p.getCedula(), p.getFuncion());
        return new Existente(a.getId(), a.getCausa(), Catalogos.buscar(TipoAudiencia.class, a.getTipo()), ini,
                ini.plusMinutes(a.getDuracion() == null ? 60 : a.getDuracion()), a.getSala(), estadoDe(a.getEstado()), personas);
    }

    private SalaInfo aSalaInfo(Sala s) {
        return s == null ? null : new SalaInfo(s.getId(), s.getCodigo(), mayus(s.getTipo()), mayus(s.getDistritoJudicial()), s.isActiva());
    }

    private CausaInfo aCausaInfo(Causa c) {
        return c == null ? null : new CausaInfo(c.getNumero(), mayus(c.getEstado()), mayus(c.getDistritoJudicial()),
                c.isImputadoDetenido(), c.getFiscalCedula(), c.getDefensorCedula());
    }

    private List<Audiencia> alrededorDe(LocalDate fecha) {
        return audiencias.findByFechaBetween(fecha.minusDays(1), fecha.plusDays(1));
    }

    private static List<String> lista(List<String> l) {
        if (l == null) return new ArrayList<>();
        return l.stream().filter(s -> s != null && !s.isBlank()).map(String::trim).collect(Collectors.toCollection(ArrayList::new));
    }

    private void notificar(String titulo, String mensaje, String tipo) {
        Notificacion n = new Notificacion();
        n.setTitulo(titulo);
        n.setMensaje(mensaje);
        n.setTipo(tipo);
        n.setLeida(false);
        n.setFechaHora(LocalDateTime.now());
        notificaciones.save(n);
    }

    private static String resumen(Audiencia a) {
        return a.getCausa() + " — " + a.getTitulo() + " (" + a.getFecha() + " " + a.getHora().format(HM) + ", sala " + a.getSala() + ")";
    }

    // ═════════════════════════ Validación ═════════════════════════

    /** Evalúa una solicitud sin guardar nada. {@code excluirId}: audiencia que se está editando (no choca consigo misma). */
    @Transactional(readOnly = true)
    public Resultado validar(AudienciaRequest r, Long excluirId) {
        boolean cambiada = true;
        if (excluirId != null) {
            Audiencia a = audiencias.findById(excluirId).orElse(null);
            if (a != null) {
                cambiada = !Objects.equals(r.fecha(), a.getFecha()) || !Objects.equals(r.hora(), a.getHora())
                        || estadoDe(a.getEstado()) == EstadoAudiencia.SUSPENDIDA;
            }
        }
        return evaluar(r, excluirId, cambiada);
    }

    private Resultado evaluar(AudienciaRequest r, Long idActual, boolean fechaCambiada) {
        if (vacio(r.causa())) throw new NegocioException(400, "Indique el expediente de la causa.");
        if (r.fecha() == null) throw new NegocioException(400, "Indique la fecha de la audiencia (AAAA-MM-DD).");
        if (r.hora() == null) throw new NegocioException(400, "Indique la hora de la audiencia (HH:mm).");

        TipoAudiencia tipo = Catalogos.buscar(TipoAudiencia.class, r.tipo());
        Causa causa = causas.findByNumero(r.causa().trim()).orElse(null);
        Sala sala = r.salaId() == null ? null : salas.findById(r.salaId()).orElse(null);

        List<String> jueces = lista(r.juezCedulas());
        List<String> auxiliares = lista(r.auxiliarCedulas());
        String fiscal = vacio(r.fiscalCedula()) ? (causa == null ? null : causa.getFiscalCedula()) : r.fiscalCedula().trim();
        String defensor = vacio(r.defensorCedula()) ? (causa == null ? null : causa.getDefensorCedula()) : r.defensorCedula().trim();
        int duracion = r.duracion() != null ? r.duracion() : (tipo != null ? tipo.duracionMin : 60);
        LocalDate solicitud = r.fechaSolicitud() != null ? r.fechaSolicitud() : LocalDate.now();

        Set<String> cedulas = new LinkedHashSet<>();
        cedulas.addAll(jueces);
        cedulas.addAll(auxiliares);
        if (fiscal != null) cedulas.add(fiscal);
        if (defensor != null) cedulas.add(defensor);
        Map<String, ValidadorAgenda.Persona> personas = new HashMap<>();
        for (Personal p : personal.findAllById(cedulas)) personas.put(p.getCedula(), aPersona(p));

        List<Existente> existentes = alrededorDe(r.fecha()).stream().map(this::aExistente).toList();
        List<Existente> deLaCausa = audiencias.findByCausa(r.causa().trim()).stream().map(this::aExistente).toList();

        Propuesta p = new Propuesta(r.causa().trim(), tipo, r.fecha(), r.hora(), duracion, r.salaId(), jueces, auxiliares,
                fiscal, defensor, Boolean.TRUE.equals(r.requiereInterprete()), solicitud);
        Contexto c = new Contexto(p, idActual, fechaCambiada, LocalDateTime.now(), personas, aSalaInfo(sala),
                aCausaInfo(causa), existentes, deLaCausa);
        Resultado res = ValidadorAgenda.validar(c);

        // Estado solicitado al crear o editar: solo PENDIENTE o CONFIRMADA
        if (!vacio(r.estado())) {
            EstadoAudiencia e = Catalogos.buscar(EstadoAudiencia.class, r.estado());
            if (e != EstadoAudiencia.PENDIENTE && e != EstadoAudiencia.CONFIRMADA) {
                List<Hallazgo> errores = new ArrayList<>(res.errores());
                errores.add(new Hallazgo("ESTADO_INVALIDO", "ERROR", null,
                        "Al agendar solo puede elegir Pendiente o Confirmada; para suspender, cancelar o cerrar use las acciones de la audiencia.", null));
                res = new Resultado(errores, res.advertencias());
            }
        }
        return res;
    }

    private static void exigirValida(Resultado res, boolean confirmar) {
        if (!res.errores().isEmpty()) throw new AgendaException(res);
        if (!res.advertencias().isEmpty() && !confirmar) throw new AgendaException(res);
    }

    // ═════════════════════════ Altas, cambios y bajas ═════════════════════════

    public AudienciaDTO crear(AudienciaRequest r, boolean confirmar) {
        cerrojo.lock();
        try {
            return tx.execute(status -> {
                exigirValida(evaluar(r, null, true), confirmar);
                Audiencia a = new Audiencia();
                a.setEstado(vacio(r.estado()) ? "PENDIENTE" : r.estado().trim().toUpperCase(Locale.ROOT));
                volcar(a, r);
                Audiencia g = audiencias.save(a);
                notificar("Audiencia agendada", resumen(g), "INFO");
                bitacora.registrar("CREAR", "AUDIENCIA", String.valueOf(g.getId()), resumen(g));
                return aDTO(g, cargarContexto());
            });
        } finally {
            cerrojo.unlock();
        }
    }

    public AudienciaDTO actualizar(Long id, AudienciaRequest r, boolean confirmar) {
        cerrojo.lock();
        try {
            return tx.execute(status -> {
                Audiencia a = audiencias.findById(id).orElseThrow(() -> new NegocioException(404, "Audiencia no encontrada."));
                EstadoAudiencia actual = estadoDe(a.getEstado());
                if (actual == EstadoAudiencia.REALIZADA || actual == EstadoAudiencia.CANCELADA) {
                    throw new NegocioException(409, "Una audiencia " + actual.nombre.toLowerCase(Locale.ROOT) + " ya no se puede modificar.");
                }
                boolean cambio = !Objects.equals(r.fecha(), a.getFecha()) || !Objects.equals(r.hora(), a.getHora());
                exigirValida(evaluar(r, id, cambio || actual == EstadoAudiencia.SUSPENDIDA), confirmar);
                if (!vacio(r.estado())) a.setEstado(r.estado().trim().toUpperCase(Locale.ROOT));
                else a.setEstado(actual == EstadoAudiencia.SUSPENDIDA ? "PENDIENTE" : a.getEstado());
                if (actual == EstadoAudiencia.SUSPENDIDA) a.setMotivoSuspension(null); // reprogramada
                volcar(a, r);
                Audiencia g = audiencias.save(a);
                notificar("Audiencia modificada", resumen(g), "INFO");
                bitacora.registrar("MODIFICAR", "AUDIENCIA", String.valueOf(g.getId()), resumen(g));
                return aDTO(g, cargarContexto());
            });
        } finally {
            cerrojo.unlock();
        }
    }

    /** Copia la solicitud (ya validada) a la entidad. */
    private void volcar(Audiencia a, AudienciaRequest r) {
        TipoAudiencia tipo = Catalogos.buscar(TipoAudiencia.class, r.tipo());
        Causa causa = causas.findByNumero(r.causa().trim()).orElseThrow();
        Sala sala = salas.findById(r.salaId()).orElseThrow();
        List<String> jueces = new ArrayList<>(new LinkedHashSet<>(lista(r.juezCedulas())));
        List<String> auxiliares = new ArrayList<>(new LinkedHashSet<>(lista(r.auxiliarCedulas())));
        String fiscal = vacio(r.fiscalCedula()) ? causa.getFiscalCedula() : r.fiscalCedula().trim();
        String defensor = vacio(r.defensorCedula()) ? causa.getDefensorCedula() : r.defensorCedula().trim();

        a.setCausa(causa.getNumero());
        a.setTipo(tipo.name());
        a.setTitulo(vacio(r.titulo()) ? tipo.nombre : r.titulo().trim());
        a.setFecha(r.fecha());
        a.setHora(r.hora());
        a.setDuracion(r.duracion() != null ? r.duracion() : tipo.duracionMin);
        a.setSalaId(sala.getId());
        a.setSala(sala.getCodigo());
        a.setRequiereInterprete(Boolean.TRUE.equals(r.requiereInterprete()));
        a.setFechaSolicitud(r.fechaSolicitud() != null ? r.fechaSolicitud() : (a.getFechaSolicitud() != null ? a.getFechaSolicitud() : LocalDate.now()));
        a.setObservaciones(vacio(r.observaciones()) ? null : r.observaciones().trim());
        Personal presidente = personal.findById(jueces.get(0)).orElseThrow();
        a.setJuez(nombreCorto(presidente));

        a.getParticipantes().clear(); // orphanRemoval borra las filas anteriores
        int orden = 0;
        for (int i = 0; i < jueces.size(); i++) a.agregar(jueces.get(i), i == 0 ? "JUEZ_PRESIDENTE" : "JUEZ_INTEGRANTE", orden++);
        for (String cedula : auxiliares) a.agregar(cedula, "AUXILIAR", orden++);
        if (fiscal != null) a.agregar(fiscal, "FISCAL", orden++);
        if (defensor != null) a.agregar(defensor, "DEFENSOR", orden);
    }

    private static final Map<EstadoAudiencia, Set<EstadoAudiencia>> TRANSICIONES = Map.of(
            EstadoAudiencia.PENDIENTE, EnumSet.of(EstadoAudiencia.CONFIRMADA, EstadoAudiencia.REALIZADA, EstadoAudiencia.SUSPENDIDA, EstadoAudiencia.CANCELADA),
            EstadoAudiencia.CONFIRMADA, EnumSet.of(EstadoAudiencia.REALIZADA, EstadoAudiencia.SUSPENDIDA, EstadoAudiencia.CANCELADA),
            EstadoAudiencia.SUSPENDIDA, EnumSet.of(EstadoAudiencia.PENDIENTE, EstadoAudiencia.CONFIRMADA, EstadoAudiencia.CANCELADA),
            EstadoAudiencia.REALIZADA, EnumSet.noneOf(EstadoAudiencia.class),
            EstadoAudiencia.CANCELADA, EnumSet.noneOf(EstadoAudiencia.class));

    public AudienciaDTO cambiarEstado(Long id, EstadoRequest req) {
        cerrojo.lock();
        try {
            return tx.execute(status -> {
                Audiencia a = audiencias.findById(id).orElseThrow(() -> new NegocioException(404, "Audiencia no encontrada."));
                EstadoAudiencia nuevo = Catalogos.buscar(EstadoAudiencia.class, req.estado());
                if (nuevo == null) throw new NegocioException(400, "Estado desconocido. Use PENDIENTE, CONFIRMADA, REALIZADA, SUSPENDIDA o CANCELADA.");
                EstadoAudiencia actual = estadoDe(a.getEstado());
                if (!TRANSICIONES.get(actual).contains(nuevo)) {
                    throw rechazo("ESTADO_INVALIDO", "No se puede pasar una audiencia de " + actual.nombre.toLowerCase(Locale.ROOT)
                            + " a " + nuevo.nombre.toLowerCase(Locale.ROOT) + ".");
                }
                LocalDateTime inicio = LocalDateTime.of(a.getFecha(), a.getHora());
                if (nuevo == EstadoAudiencia.REALIZADA && inicio.isAfter(LocalDateTime.now())) {
                    throw rechazo("ESTADO_INVALIDO", "No se puede marcar como realizada una audiencia que todavía no ha comenzado.");
                }
                if (nuevo == EstadoAudiencia.SUSPENDIDA || nuevo == EstadoAudiencia.CANCELADA) {
                    MotivoSuspension m = Catalogos.buscar(MotivoSuspension.class, req.motivo());
                    if (m == null) throw new NegocioException(400, "Indique el motivo de la " + (nuevo == EstadoAudiencia.SUSPENDIDA ? "suspensión" : "cancelación") + ".");
                    a.setMotivoSuspension(m.name());
                } else if (actual == EstadoAudiencia.SUSPENDIDA) {
                    // Se reactiva: vuelve a ocupar sala y personas, así que no puede chocar con nada.
                    Resultado res = evaluar(aSolicitud(a, nuevo), a.getId(), false);
                    if (!res.errores().isEmpty()) throw new AgendaException(res);
                    a.setMotivoSuspension(null);
                }
                a.setEstado(nuevo.name());
                if (!vacio(req.observaciones())) a.setObservaciones(req.observaciones().trim());
                Audiencia g = audiencias.save(a);
                notificar("Audiencia " + nuevo.nombre.toLowerCase(Locale.ROOT), resumen(g)
                        + (g.getMotivoSuspension() != null ? ". Motivo: " + Catalogos.buscar(MotivoSuspension.class, g.getMotivoSuspension()).nombre : ""),
                        nuevo == EstadoAudiencia.SUSPENDIDA || nuevo == EstadoAudiencia.CANCELADA ? "ALERTA" : "INFO");
                bitacora.registrar("ESTADO", "AUDIENCIA", String.valueOf(g.getId()), actual.name() + " → " + nuevo.name() + " · " + resumen(g));
                return aDTO(g, cargarContexto());
            });
        } finally {
            cerrojo.unlock();
        }
    }

    private static AgendaException rechazo(String codigo, String mensaje) {
        return new AgendaException(new Resultado(List.of(new Hallazgo(codigo, "ERROR", null, mensaje, null)), List.of()));
    }

    /** Reconstruye la solicitud a partir de lo guardado (para revalidar al reactivar). */
    private AudienciaRequest aSolicitud(Audiencia a, EstadoAudiencia estado) {
        List<String> jueces = new ArrayList<>(), aux = new ArrayList<>();
        String fiscal = null, defensor = null;
        List<AudienciaParticipante> orden = new ArrayList<>(a.getParticipantes());
        orden.sort(Comparator.comparingInt(AudienciaParticipante::getOrden));
        for (AudienciaParticipante p : orden) {
            switch (p.getFuncion()) {
                case "JUEZ_PRESIDENTE", "JUEZ_INTEGRANTE" -> jueces.add(p.getCedula());
                case "AUXILIAR" -> aux.add(p.getCedula());
                case "FISCAL" -> fiscal = p.getCedula();
                case "DEFENSOR" -> defensor = p.getCedula();
                default -> { }
            }
        }
        return new AudienciaRequest(a.getCausa(), a.getTipo(), a.getTitulo(), a.getFecha(), a.getHora(), a.getDuracion(),
                a.getSalaId(), jueces, aux, fiscal, defensor, a.isRequiereInterprete(), estado.name(),
                a.getFechaSolicitud(), a.getObservaciones());
    }

    public void eliminar(Long id) {
        cerrojo.lock();
        try {
            tx.executeWithoutResult(status -> {
                Audiencia a = audiencias.findById(id).orElseThrow(() -> new NegocioException(404, "Audiencia no encontrada."));
                EstadoAudiencia e = estadoDe(a.getEstado());
                if (e != EstadoAudiencia.PENDIENTE && e != EstadoAudiencia.CANCELADA) {
                    throw new NegocioException(409, "Solo se pueden eliminar audiencias pendientes o canceladas. Esta está " + e.nombre.toLowerCase(Locale.ROOT) + ".");
                }
                String r = resumen(a);
                audiencias.delete(a);
                bitacora.registrar("ELIMINAR", "AUDIENCIA", String.valueOf(id), r);
            });
        } finally {
            cerrojo.unlock();
        }
    }

    // ═════════════════════════ Consultas ═════════════════════════

    /** Datos que se cargan una vez por consulta para armar los DTO sin ir a la base por cada fila. */
    private record Ctx(Map<String, Personal> personas, Map<Long, Sala> salas, Map<String, Causa> causas,
                       List<Audiencia> bloqueantes) {}

    private Ctx cargarContexto() {
        Map<String, Personal> ps = new HashMap<>();
        for (Personal p : personal.findAll()) ps.put(p.getCedula(), p);
        Map<Long, Sala> ss = new HashMap<>();
        for (Sala s : salas.findAll()) ss.put(s.getId(), s);
        Map<String, Causa> cs = new HashMap<>();
        for (Causa c : causas.findAll()) cs.put(c.getNumero(), c);
        return new Ctx(ps, ss, cs, List.of());
    }

    @Transactional(readOnly = true)
    public List<AudienciaDTO> listar(LocalDate desde, LocalDate hasta, String persona, String sala, String causa) {
        Ctx ctx = cargarContexto();
        List<Audiencia> base = (desde == null && hasta == null)
                ? audiencias.findAll()
                : audiencias.findByFechaBetween(desde != null ? desde : LocalDate.of(2000, 1, 1),
                                                hasta != null ? hasta : LocalDate.of(2100, 12, 31));
        // Los choques se buscan contra todo lo agendado esos días, aunque el filtro luego oculte a la otra parte.
        Map<Long, String> conflictos = detectarConflictos(base, ctx);
        List<AudienciaDTO> res = new ArrayList<>();
        for (Audiencia a : base) {
            if (!vacio(causa) && !a.getCausa().equalsIgnoreCase(causa.trim())) continue;
            if (!vacio(sala) && (a.getSala() == null || !a.getSala().trim().equalsIgnoreCase(sala.trim()))) continue;
            if (!vacio(persona) && a.getParticipantes().stream().noneMatch(p -> p.getCedula().equals(persona.trim()))) continue;
            res.add(aDTO(a, ctx, conflictos.get(a.getId())));
        }
        res.sort(Comparator.comparing(AudienciaDTO::fecha).thenComparing(AudienciaDTO::hora));
        return res;
    }

    @Transactional(readOnly = true)
    public AudienciaDTO obtener(Long id) {
        Audiencia a = audiencias.findById(id).orElseThrow(() -> new NegocioException(404, "Audiencia no encontrada."));
        Ctx ctx = cargarContexto();
        return aDTO(a, ctx, detectarConflictos(alrededorDe(a.getFecha()), ctx).get(a.getId()));
    }

    @Transactional(readOnly = true)
    public List<AudienciaDTO> miAgenda(String cedula, LocalDate desde, LocalDate hasta) {
        LocalDate d = desde != null ? desde : LocalDate.now().minusDays(7);
        LocalDate h = hasta != null ? hasta : LocalDate.now().plusDays(90);
        return listar(d, h, cedula, null, null);
    }

    /** Marca las audiencias que hoy se cruzan (solo puede pasar con datos viejos o si cambió la sala o el personal). */
    private Map<Long, String> detectarConflictos(List<Audiencia> lista, Ctx ctx) {
        List<Audiencia> activas = lista.stream().filter(a -> estadoDe(a.getEstado()).bloquea).toList();
        List<Existente> ex = activas.stream().map(this::aExistente).toList();
        Map<Long, String> res = new HashMap<>();
        // Solo se comparan audiencias del mismo día: con miles de audiencias no se vuelve lento
        Map<LocalDate, List<Existente>> porDia = new HashMap<>();
        for (Existente e : ex) porDia.computeIfAbsent(e.inicio().toLocalDate(), d -> new ArrayList<>()).add(e);
        for (List<Existente> delDia : porDia.values()) {
        for (int i = 0; i < delDia.size(); i++) {
            for (int j = i + 1; j < delDia.size(); j++) {
                Existente a = delDia.get(i), b = delDia.get(j);
                if (!ValidadorAgenda.solapa(a.inicio(), a.fin(), b.inicio(), b.fin())) continue;
                String causa = null;
                if (a.salaCodigo() != null && b.salaCodigo() != null && a.salaCodigo().trim().equalsIgnoreCase(b.salaCodigo().trim())) {
                    causa = "la sala " + a.salaCodigo();
                } else {
                    for (String ced : a.personas().keySet()) {
                        if (b.personas().containsKey(ced)) {
                            Personal p = ctx.personas().get(ced);
                            causa = (p == null ? ced : nombreCorto(p));
                            break;
                        }
                    }
                }
                if (causa == null) continue;
                res.putIfAbsent(a.id(), "Cruce de horario con " + b.causa() + " " + ValidadorAgenda.rango(b, a.inicio().toLocalDate()) + ": " + causa + ".");
                res.putIfAbsent(b.id(), "Cruce de horario con " + a.causa() + " " + ValidadorAgenda.rango(a, b.inicio().toLocalDate()) + ": " + causa + ".");
            }
        }
        }
        return res;
    }

    private AudienciaDTO aDTO(Audiencia a, Ctx ctx) {
        return aDTO(a, ctx, null);
    }

    private AudienciaDTO aDTO(Audiencia a, Ctx ctx, String conflicto) {
        TipoAudiencia tipo = Catalogos.buscar(TipoAudiencia.class, a.getTipo());
        Causa causa = ctx.causas().get(a.getCausa());
        Sala sala = a.getSalaId() == null ? null : ctx.salas().get(a.getSalaId());
        List<AudienciaParticipante> orden = new ArrayList<>(a.getParticipantes());
        orden.sort(Comparator.comparingInt(AudienciaParticipante::getOrden));
        List<AudienciaDTO.Juez> jueces = new ArrayList<>();
        List<AudienciaDTO.Auxiliar> aux = new ArrayList<>();
        AudienciaDTO.Parte fiscal = null, defensor = null;
        for (AudienciaParticipante p : orden) {
            Personal per = ctx.personas().get(p.getCedula());
            String nombre = per == null ? p.getCedula() : nombreCorto(per);
            switch (p.getFuncion()) {
                case "JUEZ_PRESIDENTE", "JUEZ_INTEGRANTE" -> jueces.add(new AudienciaDTO.Juez(p.getCedula(), nombre,
                        per == null ? null : per.getTipoJuez(), p.getFuncion()));
                case "AUXILIAR" -> aux.add(new AudienciaDTO.Auxiliar(p.getCedula(), nombre, per == null ? null : per.getTipoAuxiliar()));
                case "FISCAL" -> fiscal = new AudienciaDTO.Parte(p.getCedula(), nombre);
                case "DEFENSOR" -> defensor = new AudienciaDTO.Parte(p.getCedula(), nombre);
                default -> { }
            }
        }
        int dur = a.getDuracion() == null ? 60 : a.getDuracion();
        return new AudienciaDTO(a.getId(), a.getCausa(), causa == null ? null : causa.getTitulo(),
                a.getTipo(), tipo == null ? null : tipo.nombre, tipo == null ? null : tipo.etapa.name(),
                a.getTitulo(), a.getFecha(), a.getHora().format(HM), dur,
                a.getHora().plusMinutes(dur).format(HM), a.getEstado(), a.getMotivoSuspension(), a.getObservaciones(),
                a.getFechaSolicitud(), a.getSalaId(), a.getSala(), sala == null ? null : sala.getNombre(),
                a.getJuez(), jueces, aux, fiscal, defensor, a.isRequiereInterprete(),
                conflicto != null ? conflicto : a.getConflicto());
    }

    // ═════════════════════════ Disponibilidad y sugerencias ═════════════════════════

    @Transactional(readOnly = true)
    public DisponibilidadDTO disponibilidad(DisponibilidadRequest r) {
        if (r.fecha() == null || r.hora() == null) throw new NegocioException(400, "Indique la fecha y la hora para consultar la disponibilidad.");
        TipoAudiencia tipo = Catalogos.buscar(TipoAudiencia.class, r.tipo());
        int dur = r.duracion() != null ? r.duracion() : (tipo != null ? tipo.duracionMin : 60);
        if (dur < 10 || dur > 600) throw new NegocioException(400, "La duración debe estar entre 10 y 600 minutos.");
        LocalDateTime ini = LocalDateTime.of(r.fecha(), r.hora()), fin = ini.plusMinutes(dur);
        String distrito = mayus(r.distritoJudicial());

        LocalDate lunes = r.fecha().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate domingo = lunes.plusDays(6);
        List<Audiencia> semana = audiencias.findByFechaBetween(lunes.minusDays(1), domingo.plusDays(1)).stream()
                .filter(a -> estadoDe(a.getEstado()).bloquea)
                .filter(a -> !Objects.equals(a.getId(), r.excluirAudienciaId()))
                .toList();
        Map<String, Integer> carga = new HashMap<>();
        Map<String, String> ocupado = new HashMap<>();
        Map<String, String> salaOcupada = new HashMap<>();
        for (Audiencia a : semana) {
            Existente e = aExistente(a);
            boolean enSemana = !a.getFecha().isBefore(lunes) && !a.getFecha().isAfter(domingo);
            boolean cruza = ValidadorAgenda.solapa(ini, fin, e.inicio(), e.fin());
            String donde = a.getCausa() + " (" + e.inicio().format(HM) + "–" + e.fin().format(HM) + ")";
            for (String ced : e.personas().keySet()) {
                if (enSemana) carga.merge(ced, 1, Integer::sum);
                if (cruza) ocupado.putIfAbsent(ced, donde);
            }
            if (cruza && a.getSala() != null) salaOcupada.putIfAbsent(a.getSala().trim().toLowerCase(Locale.ROOT), donde);
        }

        List<DisponibilidadDTO.SalaDisp> ls = new ArrayList<>();
        for (Sala s : salas.findAll()) {
            if (!s.isActiva()) continue;
            if (distrito != null && s.getDistritoJudicial() != null && !distrito.equalsIgnoreCase(s.getDistritoJudicial())) continue;
            String oc = salaOcupada.get(s.getCodigo().trim().toLowerCase(Locale.ROOT));
            ls.add(new DisponibilidadDTO.SalaDisp(s.getId(), s.getCodigo(), s.getNombre(), s.getTipo(), s.getDistritoJudicial(), oc == null, oc));
        }
        ls.sort(Comparator.comparing(DisponibilidadDTO.SalaDisp::codigo));

        List<DisponibilidadDTO.PersonaDisp> jueces = new ArrayList<>(), auxs = new ArrayList<>(),
                fiscales = new ArrayList<>(), defensores = new ArrayList<>();
        for (Personal p : personal.findAll()) {
            if (!estaActivo(p)) continue;
            if (distrito != null && p.getDistritoJudicial() != null && !distrito.equalsIgnoreCase(p.getDistritoJudicial())) continue;
            String rol = mayus(p.getRolSistema());
            if (rol == null) continue;
            String oc = ocupado.get(p.getCedula());
            int c = carga.getOrDefault(p.getCedula(), 0);
            switch (rol) {
                case "JUEZ" -> {
                    TipoJuez tj = Catalogos.buscar(TipoJuez.class, p.getTipoJuez());
                    boolean comp = tipo == null || (tj != null && tipo.tiposJuez.contains(tj));
                    jueces.add(new DisponibilidadDTO.PersonaDisp(p.getCedula(), nombreCorto(p), p.getTipoJuez(), null,
                            p.getDistritoJudicial(), comp, oc == null, c, oc));
                }
                case "AUXILIAR" -> {
                    TipoAuxiliar ta = Catalogos.buscar(TipoAuxiliar.class, p.getTipoAuxiliar());
                    if (ta != null && ta.asignable) {
                        auxs.add(new DisponibilidadDTO.PersonaDisp(p.getCedula(), nombreCorto(p), null, p.getTipoAuxiliar(),
                                p.getDistritoJudicial(), true, oc == null, c, oc));
                    }
                }
                case "FISCAL" -> fiscales.add(new DisponibilidadDTO.PersonaDisp(p.getCedula(), nombreCorto(p), null, null,
                        p.getDistritoJudicial(), true, oc == null, c, oc));
                case "DEFENSOR" -> defensores.add(new DisponibilidadDTO.PersonaDisp(p.getCedula(), nombreCorto(p), null, null,
                        p.getDistritoJudicial(), true, oc == null, c, oc));
                default -> { }
            }
        }
        Comparator<DisponibilidadDTO.PersonaDisp> porNombre = Comparator.comparing(DisponibilidadDTO.PersonaDisp::nombre);
        jueces.sort(porNombre); auxs.sort(porNombre); fiscales.sort(porNombre); defensores.sort(porNombre);
        return new DisponibilidadDTO(ls, jueces, auxs, fiscales, defensores);
    }

    /** Reparto "equitativo y aleatorio" del Modelo de gestión: entre los libres, el de menos carga; empate al azar. */
    @Transactional(readOnly = true)
    public SugerenciaDTO sugerir(DisponibilidadRequest r) {
        TipoAudiencia tipo = Catalogos.buscar(TipoAudiencia.class, r.tipo());
        if (tipo == null) throw new NegocioException(400, "Elija primero el tipo de audiencia para poder sugerir la asignación.");
        Causa causa = vacio(r.causa()) ? null : causas.findByNumero(r.causa().trim()).orElse(null);
        String distrito = vacio(r.distritoJudicial()) && causa != null ? causa.getDistritoJudicial() : r.distritoJudicial();
        DisponibilidadDTO d = disponibilidad(new DisponibilidadRequest(r.fecha(), r.hora(), r.duracion(), r.tipo(), r.causa(),
                distrito, r.excluirAudienciaId()));
        List<String> notas = new ArrayList<>();

        // Sala
        List<DisponibilidadDTO.SalaDisp> libres = d.salas().stream().filter(DisponibilidadDTO.SalaDisp::libre)
                .filter(s -> tipo.requiereSalaJurados == "SALA_JURADOS".equalsIgnoreCase(s.tipo()))
                .collect(Collectors.toCollection(ArrayList::new));
        if (libres.isEmpty()) {
            throw new NegocioException(409, tipo.requiereSalaJurados
                    ? "No hay una sala de jurados libre a esa hora."
                    : "No hay salas libres a esa hora.");
        }
        Collections.shuffle(libres, azar);
        if (tipo == TipoAudiencia.JUICIO_ORAL) {
            libres.sort(Comparator.comparing(s -> !"SALA_JUICIO_ORAL".equalsIgnoreCase(s.tipo())));
        }
        DisponibilidadDTO.SalaDisp sala = libres.get(0);

        // Jueces: libres, competentes y sin impedimento de imparcialidad
        List<Existente> deLaCausa = causa == null ? List.of()
                : audiencias.findByCausa(causa.getNumero()).stream().map(this::aExistente).toList();
        List<DisponibilidadDTO.PersonaDisp> candidatos = d.jueces().stream()
                .filter(j -> j.libre() && j.competente())
                .filter(j -> ValidadorAgenda.audienciaPreviaIncompatible(tipo, j.cedula(), deLaCausa, r.excluirAudienciaId()) == null)
                .collect(Collectors.toCollection(ArrayList::new));
        if (candidatos.size() < tipo.juecesRequeridos) {
            throw new NegocioException(409, tipo.juecesRequeridos == 1
                    ? "No hay jueces competentes libres a esa hora."
                    : "No hay suficientes jueces competentes libres a esa hora (se necesitan " + tipo.juecesRequeridos + ").");
        }
        List<String> jueces = elegir(candidatos, tipo.juecesRequeridos);
        notas.add(tipo.juecesRequeridos == 1 ? "Se eligió al juez con menos audiencias esta semana."
                : "Se eligió a los " + tipo.juecesRequeridos + " jueces con menos audiencias esta semana.");

        // Auxiliar de sala
        Set<String> cubren = new HashSet<>();
        Set<String> seguridad = new HashSet<>();
        for (Personal p : personal.findAll()) {
            TipoAuxiliar ta = Catalogos.buscar(TipoAuxiliar.class, p.getTipoAuxiliar());
            if (ta == null) continue;
            if (ta.cubreSala) cubren.add(p.getCedula());
            if (ta == TipoAuxiliar.AGENTE_SEGURIDAD) seguridad.add(p.getCedula());
        }
        List<DisponibilidadDTO.PersonaDisp> auxLibres = d.auxiliares().stream()
                .filter(a -> a.libre() && cubren.contains(a.cedula())).collect(Collectors.toCollection(ArrayList::new));
        if (auxLibres.isEmpty()) throw new NegocioException(409, "No hay un Auxiliar de Sala libre a esa hora.");
        List<String> auxiliares = new ArrayList<>(elegir(auxLibres, 1));
        notas.add("Se eligió al Auxiliar de Sala con menos audiencias esta semana.");

        if (causa != null && causa.isImputadoDetenido() && tipo.etapa != Etapa.RECURSOS && tipo.etapa != Etapa.CUMPLIMIENTO) {
            List<DisponibilidadDTO.PersonaDisp> segLibres = d.auxiliares().stream()
                    .filter(a -> a.libre() && seguridad.contains(a.cedula())).collect(Collectors.toCollection(ArrayList::new));
            if (!segLibres.isEmpty()) {
                auxiliares.addAll(elegir(segLibres, 1));
                notas.add("La causa tiene un imputado detenido: se añadió un Agente de Seguridad.");
            } else {
                notas.add("La causa tiene un imputado detenido y no hay Agente de Seguridad libre a esa hora.");
            }
        }

        // Fiscal y defensor de la causa
        String fiscal = parteLibre(causa == null ? null : causa.getFiscalCedula(), d.fiscales(), "fiscal", notas);
        String defensor = parteLibre(causa == null ? null : causa.getDefensorCedula(), d.defensores(), "defensor", notas);
        return new SugerenciaDTO(sala.id(), jueces, auxiliares, fiscal, defensor, notas);
    }

    private List<String> elegir(List<DisponibilidadDTO.PersonaDisp> candidatos, int cuantos) {
        Collections.shuffle(candidatos, azar); // el desempate es aleatorio; el sort que sigue es estable
        candidatos.sort(Comparator.comparingInt(DisponibilidadDTO.PersonaDisp::carga));
        List<String> r = new ArrayList<>();
        for (int i = 0; i < cuantos; i++) r.add(candidatos.get(i).cedula());
        return r;
    }

    private static String parteLibre(String cedula, List<DisponibilidadDTO.PersonaDisp> lista, String etiqueta, List<String> notas) {
        if (cedula == null) return null;
        for (DisponibilidadDTO.PersonaDisp p : lista) {
            if (p.cedula().equals(cedula)) {
                if (p.libre()) return cedula;
                notas.add("El " + etiqueta + " de la causa (" + p.nombre() + ") está en otra audiencia a esa hora: " + p.ocupadoCon() + ".");
                return null;
            }
        }
        notas.add("El " + etiqueta + " de la causa no está activo o no es del distrito indicado.");
        return null;
    }
}
