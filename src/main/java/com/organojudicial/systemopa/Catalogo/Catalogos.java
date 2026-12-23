package com.organojudicial.systemopa.Catalogo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogos del Sistema Penal Acusatorio (SPA) de Panamá: distritos, jueces, auxiliares, etapas y tipos
 * de audiencia. Viven en código (la base de datos solo guarda los códigos) para que las reglas de la
 * agenda —quién es competente, cuántos jueces hacen falta, plazos— no dependan de datos editables.
 *
 * Fuentes: Código Procesal Penal (Ley 63 de 2008); Modelo de gestión para las oficinas judiciales y
 * Procedimientos de la Oficina Judicial V4 (Órgano Judicial de Panamá); estadísticas y monitoreo operativo
 * del SPA. Las duraciones sugeridas NO son valores oficiales: son una estimación orientativa.
 */
public final class Catalogos {

    private Catalogos() {}

    /** Busca una constante por su código (insensible a mayúsculas); null si no existe. */
    public static <E extends Enum<E>> E buscar(Class<E> tipo, String codigo) {
        if (codigo == null) return null;
        try {
            return Enum.valueOf(tipo, codigo.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ───────────────────────────── Roles del sistema ─────────────────────────────
    public enum Rol {
        ADMINISTRADOR("Administrador"), COORDINADOR("Coordinador de audiencias"), JUEZ("Juez"),
        AUXILIAR("Auxiliar judicial"), FISCAL("Fiscal"), DEFENSOR("Defensor");
        public final String nombre;
        Rol(String nombre) { this.nombre = nombre; }
    }

    // ───────────────────────────── Distritos judiciales ─────────────────────────────
    public enum DistritoJudicial {
        PRIMERO("Primer Distrito Judicial", LocalDate.of(2016, 9, 2),
                "Panamá", "San Miguelito", "Panamá Oeste", "Colón", "Darién", "Comarca Guna Yala",
                "Comarca Emberá-Wounaan", "Comarca Madugandí", "Comarca Wargandí"),
        SEGUNDO("Segundo Distrito Judicial", LocalDate.of(2011, 9, 2), "Coclé", "Veraguas"),
        TERCERO("Tercer Distrito Judicial", LocalDate.of(2015, 9, 2), "Chiriquí", "Bocas del Toro", "Comarca Ngäbe-Buglé"),
        CUARTO("Cuarto Distrito Judicial", LocalDate.of(2012, 9, 2), "Herrera", "Los Santos");
        public final String nombre;
        public final LocalDate implementacion;
        public final List<String> provincias;
        DistritoJudicial(String nombre, LocalDate implementacion, String... provincias) {
            this.nombre = nombre;
            this.implementacion = implementacion;
            this.provincias = List.of(provincias);
        }
    }

    // ───────────────────────────── Etapas del proceso ─────────────────────────────
    public enum Etapa {
        INVESTIGACION("Investigación",
                "Fase preparatoria dirigida por el Ministerio Público. El Juez de Garantías controla los actos que afectan derechos fundamentales, las medidas cautelares y la formulación de imputación."),
        INTERMEDIA("Intermedia",
                "Control de la acusación y depuración del proceso ante el Juez de Garantías: admisión de pruebas, sobreseimiento y procedimientos especiales."),
        JUICIO("Juicio oral",
                "Debate público, oral y contradictorio ante el Tribunal de Juicio (o el Tribunal de Jurados) que termina con la sentencia."),
        RECURSOS("Recursos",
                "Reconsideración, apelación, anulación, casación, revisión y hábeas corpus ante los tribunales superiores."),
        CUMPLIMIENTO("Cumplimiento",
                "El Juez de Cumplimiento vigila la ejecución de las penas, medidas de seguridad y condiciones impuestas.");
        public final String nombre;
        public final String descripcion;
        Etapa(String nombre, String descripcion) { this.nombre = nombre; this.descripcion = descripcion; }
    }

    // ───────────────────────────── Jueces y tribunales ─────────────────────────────
    public enum TipoJuez {
        JUEZ_GARANTIAS("Juez de Garantías", 1, "Código Procesal Penal, art. 44",
                "Garantiza que la investigación respete los derechos fundamentales y decide sobre medidas cautelares, salidas alternas y el paso a juicio.",
                "Control previo y posterior de actos de investigación que afectan derechos",
                "Legalización de la aprehensión, formulación de imputación y medidas cautelares",
                "Pruebas anticipadas y medidas de protección",
                "Acuerdos de pena, suspensión del proceso, mediación y criterio de oportunidad",
                "Audiencia de acusación, sobreseimiento y procedimientos directo y simplificado"),
        TRIBUNAL_JUICIO("Juez de Tribunal de Juicio", 3, "Código Procesal Penal, arts. 42 y 43",
                "Tribunal colegiado de tres jueces (presidente, relator y tercer juez) que celebra el juicio oral y dicta sentencia. En los delitos que la ley señala el juicio se hace con Tribunal de Jurados, dirigido por un juez presidente.",
                "Juicio oral de las acusaciones por delitos con pena superior a un año",
                "Juicio con Tribunal de Jurados (sorteo de jurados y debate)",
                "Sentencia y lectura de sentencia"),
        JUEZ_CUMPLIMIENTO("Juez de Cumplimiento", 1, "Código Procesal Penal, art. 46",
                "Vigila la ejecución de las penas y de las medidas de seguridad, y decide los incidentes que surgen durante el cumplimiento.",
                "Seguimiento del cumplimiento de la pena y de las condiciones impuestas",
                "Cómputo de la pena",
                "Incumplimiento de condiciones, extinción o revocación de beneficios y libertad condicional"),
        JUEZ_MUNICIPAL("Juez Municipal", 1, "Código Procesal Penal, art. 45",
                "Atiende los delitos menores que la ley le asigna y puede resolver medidas urgentes cuando no es posible acudir al Juez de Garantías.",
                "Juicio de delitos con pena no mayor de un año y otros señalados por la ley",
                "Audiencias urgentes de garantías (legalización de aprehensión, medidas cautelares) cuando no hay Juez de Garantías disponible"),
        JUEZ_COMARCAL("Juez Comarcal", 1, "Código Procesal Penal, art. 48",
                "Administra justicia penal dentro de las comarcas indígenas para los delitos que la ley no reserva a otros jueces.",
                "Delitos cometidos dentro de la comarca, salvo los graves que la ley reserva al sistema ordinario",
                "En las comarcas el Secretario Judicial actúa como director y un Oficial Mayor o Escribiente como auxiliar de oficina judicial"),
        MAGISTRADO_APELACIONES("Magistrado del Tribunal Superior de Apelaciones", 3, "Código Procesal Penal, art. 41",
                "Tribunal colegiado que revisa las decisiones de los jueces de primera instancia.",
                "Apelación y anulación de sentencias y autos",
                "Hábeas corpus de su competencia",
                "Recursos de reconsideración elevados por los jueces inferiores"),
        MAGISTRADO_SALA_PENAL("Magistrado de la Sala Penal de la Corte Suprema", 3, "Código Procesal Penal, art. 40",
                "La Sala Penal de la Corte Suprema de Justicia es la última instancia en materia penal.",
                "Recurso de casación",
                "Revisión de sentencias firmes",
                "Apelaciones de hábeas corpus y otros asuntos que la ley le asigna"),
        MAGISTRADO_PLENO("Magistrado del Pleno de la Corte Suprema", 9, "Código Procesal Penal, art. 39",
                "El Pleno de la Corte Suprema de Justicia, integrado por sus nueve magistrados, conoce los procesos contra los funcionarios con fuero.",
                "Juzgamiento de altos funcionarios con fuero (aforados)");

        public final String nombre;
        /** Jueces que constituyen el tribunal en una audiencia (3 = colegiado). */
        public final int integrantes;
        public final String fundamento;
        public final String descripcion;
        public final List<String> competencia;
        TipoJuez(String nombre, int integrantes, String fundamento, String descripcion, String... competencia) {
            this.nombre = nombre;
            this.integrantes = integrantes;
            this.fundamento = fundamento;
            this.descripcion = descripcion;
            this.competencia = List.of(competencia);
        }
        public boolean colegiado() { return integrantes > 1; }
    }

    // ───────────────────────────── Auxiliares de la Oficina Judicial ─────────────────────────────
    private static final String MODELO = "Modelo de gestión para las oficinas judiciales (Órgano Judicial)";
    private static final String PROC = "Procedimientos de la Oficina Judicial V4 (Órgano Judicial)";

    public enum TipoAuxiliar {
        DIRECTOR_OFICINA_JUDICIAL("Director de la Oficina Judicial", "Director de la Oficina Judicial (Administrador)",
                "Dirección", false, false, MODELO,
                "Dirige y supervisa las labores administrativas de la oficina judicial y organiza al personal.",
                "Presenta el presupuesto y rinde cuentas a la Sala Cuarta de Negocios Generales",
                "Integra el Comité de Gestión junto a un representante de cada tipo de juez",
                "Puede hacer el reparto de causas de forma manual cuando la plataforma no lo hace"),
        COORDINADOR_TRAMITE("Coordinador de la Unidad de Trámite", "Coordinador de la Unidad de Trámite",
                "Unidad de Trámite", false, false, MODELO + "; " + PROC,
                "Programa las audiencias: reparte los jueces, fija fecha y hora, asigna sala y auxiliar.",
                "Coordina con la Defensa y el Ministerio Público",
                "Planifica las audiencias y coordina la selección de jurados",
                "Supervisa a las secciones de la unidad",
                "Reasigna causas cuando hace falta, con justificación obligatoria"),
        AUXILIAR_SALA("Auxiliar de Sala", "Auxiliar de Oficina Judicial — Sección de Salas",
                "Unidad de Trámite · Sección de Salas", true, true, MODELO + "; " + PROC,
                "Está en la sala durante toda la audiencia: la graba y levanta el control de audiencias. Es obligatorio en toda audiencia.",
                "Revisa cada día el equipo de audio, video y micrófonos",
                "Graba la audiencia, marca los eventos en el sistema y sube la grabación",
                "Llena el control de audiencias y confecciona oficios",
                "Verifica que las partes estén presentes y avisa al juez cuando todo está listo",
                "Atiende a los jurados y controla los plazos"),
        AUXILIAR_CAUSAS("Auxiliar de Causas", "Auxiliar de Oficina Judicial — Sección de Causas",
                "Unidad de Trámite · Sección de Causas", true, false, MODELO + "; " + PROC,
                "Tramita cada audiencia antes y después de celebrarla y verifica la comparecencia.",
                "Notifica a las partes (las notificaciones se verifican al menos dos días antes)",
                "Coordina los traslados de detenidos con la Policía Nacional",
                "Mantiene actualizado el estado de las causas",
                "Coordina las comunicaciones con otras instituciones"),
        AYUDANTE_SALA("Ayudante de Sala", "Ayudante de Sala",
                "Unidad de Trámite · Sección de Salas", true, false, PROC,
                "Apoya al Auxiliar de Sala dentro de la sala.",
                "Pide ayuda a seguridad si se altera el orden",
                "Ayuda a desocupar la sala al terminar la audiencia"),
        AGENTE_SEGURIDAD("Agente de Seguridad", "Agente de Seguridad",
                "Seguridad", true, false, PROC,
                "Controla el acceso y el orden en la sala y custodia a los detenidos.",
                "Revisa armas y registra al público",
                "Dirige a las partes a la sala de espera",
                "Controla el ingreso a la sala"),
        NOTIFICADOR_CCJ("Notificador (Centro de Comunicaciones Judiciales)", "Oficina Regional del Centro de Comunicaciones Judiciales (CCJ)",
                "Comunicaciones", false, false, PROC,
                "Hace las notificaciones personales de las audiencias.",
                "Entrega citaciones y notificaciones en el domicilio de las partes"),
        AUXILIAR_ATENCION_PUBLICO("Auxiliar de Atención al Público", "Recepcionista — Sección de Atención al Público",
                "Unidad de Atención al Público", false, false, MODELO + "; " + PROC,
                "Atiende a los usuarios y recibe los documentos.",
                "Orienta al público y recibe, registra y entrega escritos",
                "Entrega copias y claves de acceso a la plataforma",
                "Atiende las solicitudes de allanamiento y de acceso de los abogados"),
        AUXILIAR_TESTIGOS_PERITOS("Auxiliar de Atención de Testigos y Peritos", "Auxiliar — Sección de Atención de Testigos y Peritos",
                "Unidad de Testigos y Peritos", true, false, MODELO + "; " + PROC,
                "Asegura la comparecencia de testigos y peritos y los protege.",
                "Gestiona su citación y los atiende",
                "Protege su traslado y los mantiene aislados cuando hace falta (también a los jurados)",
                "Puede intervenir en la sala de forma indirecta"),
        AUXILIAR_RECURSOS("Auxiliar de Acciones y Recursos", "Auxiliar — Sección de Acciones y Recursos",
                "Unidad de Trámite · Acciones y Recursos", false, false, MODELO,
                "Tramita los hábeas corpus y los recursos.",
                "Controla los plazos y los traslados de los recursos"),
        AUXILIAR_CUMPLIMIENTO("Auxiliar de Cumplimiento", "Auxiliar de Oficina Judicial — Sección de Cumplimiento",
                "Sección de Cumplimiento", false, false, MODELO,
                "Apoya al Juez de Cumplimiento en la supervisión de penas y condiciones.",
                "Revisa el cumplimiento, el cobro de multas y los registros"),
        PSICOLOGO("Psicólogo (Cumplimiento)", "Psicólogo — Sección de Cumplimiento",
                "Sección de Cumplimiento", false, false, MODELO + "; " + PROC,
                "Da seguimiento a las condenas y medidas desde la psicología.",
                "Hace seguimiento e informes y aplica programas de rehabilitación"),
        TRABAJADOR_SOCIAL("Trabajador Social (Cumplimiento)", "Trabajador Social — Sección de Cumplimiento",
                "Sección de Cumplimiento", false, false, MODELO + "; " + PROC,
                "Da seguimiento social a las condenas y medidas.",
                "Hace visitas domiciliarias y estudios sociales",
                "Presenta informes mensuales"),
        AUXILIAR_GESTION_ADMINISTRATIVA("Auxiliar de Gestión Administrativa", "Unidad de Gestión Administrativa",
                "Gestión Administrativa", false, false, MODELO + "; " + PROC,
                "Da el apoyo logístico y administrativo de la oficina judicial.",
                "Apoya infraestructura, informática, recursos humanos, materiales y estadísticas",
                "Gestiona la logística de los jurados (hospedaje y alimentación)"),
        OFICIAL_MAYOR_ESCRIBIENTE("Oficial Mayor / Escribiente (comarcas)", "Oficial Mayor o Escribiente (actúa como Auxiliar de Oficina Judicial)",
                "Juzgados comarcales", true, true, MODELO,
                "En los juzgados comarcales hace el trabajo del Auxiliar de Oficina Judicial; el Secretario Judicial actúa como director.",
                "Cubre la función del Auxiliar de Sala en las audiencias de la comarca"),
        TECNICO_AUDIO_VIDEO("Técnico de Audio, Video e Informática", "Apoyo técnico (función de la Unidad de Gestión Administrativa)",
                "Gestión Administrativa", true, false, "Función de apoyo: el Modelo de gestión no la lista como cargo separado; el Auxiliar de Sala revisa el equipo y la Unidad de Gestión Administrativa da el soporte informático",
                "Da soporte a los equipos de grabación y videoconferencia durante la audiencia.",
                "Prepara y revisa los equipos de audio y video",
                "Resuelve fallas de grabación o conexión (una falla de equipos es causa de suspensión)"),
        INTERPRETE("Intérprete / Traductor", "Intérprete o traductor (Código Procesal Penal)",
                "Apoyo a la audiencia", true, false, "Código Procesal Penal (derechos del imputado y de la víctima); no es un cargo separado en el Modelo de gestión",
                "Traduce cuando una parte no habla español, incluidas las lenguas indígenas y la lengua de señas.",
                "Interpreta o traduce a las partes y a los testigos",
                "Se asigna cuando la audiencia se marca como \"requiere intérprete\"");

        public final String nombre;
        public final String cargoOficial;
        public final String seccion;
        /** true si asiste físicamente a la audiencia (y por tanto se puede asignar y se valida su horario). */
        public final boolean asignable;
        /** true si cubre la función de "auxiliar de sala" que exige toda audiencia. */
        public final boolean cubreSala;
        public final String fuente;
        public final String descripcion;
        public final List<String> funciones;
        TipoAuxiliar(String nombre, String cargoOficial, String seccion, boolean asignable, boolean cubreSala,
                     String fuente, String descripcion, String... funciones) {
            this.nombre = nombre;
            this.cargoOficial = cargoOficial;
            this.seccion = seccion;
            this.asignable = asignable;
            this.cubreSala = cubreSala;
            this.fuente = fuente;
            this.descripcion = descripcion;
            this.funciones = List.of(funciones);
        }
    }

    // ───────────────────────────── Tipos de audiencia ─────────────────────────────
    private static final String ANEXO = "Anexo 3 y Formato 6 del Modelo de gestión / Procedimientos de la Oficina Judicial";

    public enum TipoAudiencia {
        // — Investigación —
        LEGALIZACION_APREHENSION("Audiencia de legalización de aprehensión", Etapa.INVESTIGACION, 30, 1, null, 1, true, true, true, false,
                "El juez controla que la aprehensión haya sido legal. Se fija dentro de las 24 horas.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS, TipoJuez.JUEZ_MUNICIPAL),
        FORMULACION_IMPUTACION("Audiencia de formulación de imputación", Etapa.INVESTIGACION, 45, 8, null, 1, false, true, true, false,
                "El Ministerio Público comunica al imputado el hecho y el delito que se le atribuyen. De 0 a 8 días.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        MEDIDAS_CAUTELARES("Audiencia de solicitud de medidas cautelares", Etapa.INVESTIGACION, 60, null, null, 1, true, true, true, false,
                "Se decide si el imputado enfrenta el proceso en libertad, con medidas o detenido.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS, TipoJuez.JUEZ_MUNICIPAL),
        REVISION_MEDIDA_CAUTELAR("Audiencia de revisión de medida cautelar", Etapa.INVESTIGACION, 30, 2, null, 1, true, true, true, false,
                "Revisa o sustituye una medida cautelar ya impuesta. De 0 a 48 horas.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS, TipoJuez.JUEZ_MUNICIPAL),
        MEDIDAS_PROTECCION("Audiencia de solicitud de medidas de protección", Etapa.INVESTIGACION, 30, null, null, 1, true, true, false, false,
                "Protege a la víctima, a los testigos o a sus familiares.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS, TipoJuez.JUEZ_MUNICIPAL),
        CONTROL_ACTOS_INVESTIGACION("Audiencia de control previo o posterior de actos de investigación", Etapa.INVESTIGACION, 30, 10, null, 1, false, true, false, false,
                "El juez autoriza o convalida actos que afectan derechos fundamentales (por ejemplo, intervención de comunicaciones). Plazo de 10 días.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        ALLANAMIENTO("Autorización de allanamiento", Etapa.INVESTIGACION, 20, 0, null, 1, true, true, false, false,
                "Autoriza el ingreso a un domicilio. Se resuelve en cuestión de horas, en turno de despacho.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS, TipoJuez.JUEZ_MUNICIPAL),
        ANTICIPO_JURISDICCIONAL_PRUEBA("Audiencia de anticipo jurisdiccional de prueba", Etapa.INVESTIGACION, 60, 2, null, 1, false, true, true, false,
                "Se practica una prueba antes del juicio porque después podría perderse. De 0 a 48 horas.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        DERIVACION_MEDIACION("Audiencia de derivación a mediación", Etapa.INVESTIGACION, 30, 8, null, 1, false, true, true, false,
                "Se envía el caso a mediación cuando la ley lo permite. De 0 a 8 días.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        VALIDACION_ACUERDO_MEDIACION("Audiencia de validación de acuerdo de mediación", Etapa.INVESTIGACION, 30, null, null, 1, false, true, true, false,
                "El juez verifica y valida el acuerdo al que llegaron las partes en mediación.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        SUSPENSION_PROCESO_CONDICIONES("Audiencia de suspensión del proceso sujeto a condiciones", Etapa.INVESTIGACION, 45, 8, null, 1, false, true, true, false,
                "Se suspende el proceso a cambio de que el imputado cumpla condiciones. De 0 a 8 días.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        ACUERDO_PENA("Audiencia de acuerdo de pena", Etapa.INVESTIGACION, 45, 8, null, 1, false, true, true, false,
                "El juez aprueba el acuerdo entre fiscal e imputado sobre la pena. De 0 a 8 días.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        CRITERIO_OPORTUNIDAD("Audiencia de criterio de oportunidad", Etapa.INVESTIGACION, 30, null, null, 1, false, true, true, false,
                "El juez controla la decisión del fiscal de no continuar la persecución en ciertos casos.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        DESISTIMIENTO_PRETENSION("Audiencia de desistimiento de la pretensión punitiva", Etapa.INVESTIGACION, 30, null, null, 1, false, true, true, false,
                "Se admite que el Ministerio Público desista de la acción penal.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        EXTINCION_ACCION_PENAL("Audiencia de extinción de la acción penal", Etapa.INVESTIGACION, 30, null, null, 1, false, true, true, false,
                "Se declara que la acción penal se extinguió por una causa legal.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        PRESCRIPCION_ACCION_PENAL("Audiencia de prescripción de la acción penal", Etapa.INVESTIGACION, 30, null, null, 1, false, true, true, false,
                "Se declara que la acción penal prescribió.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        ACUMULACION_PROCESOS("Audiencia de acumulación de procesos", Etapa.INVESTIGACION, 30, null, null, 1, false, true, true, false,
                "Se unen varios procesos en uno solo.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        ADMISIBILIDAD_QUERELLA("Audiencia de admisibilidad de querella", Etapa.INVESTIGACION, 30, 5, null, 1, false, true, false, false,
                "El juez decide si admite la querella presentada por la víctima. Plazo de 5 días (Código Procesal Penal, art. 89).", "Código Procesal Penal, art. 89",
                TipoJuez.JUEZ_GARANTIAS),
        OTRAS_SOLICITUDES_GARANTIAS("Audiencia de otras solicitudes ante el Juez de Garantías", Etapa.INVESTIGACION, 30, null, null, 1, false, true, true, false,
                "Cualquier otra petición de las partes que corresponda al Juez de Garantías.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        // — Intermedia —
        FORMULACION_ACUSACION("Audiencia de acusación (fase intermedia)", Etapa.INTERMEDIA, 90, 20, null, 1, false, true, true, false,
                "El juez controla la acusación, admite las pruebas y decide si la causa pasa a juicio. Debe presidirla un juez que no haya conocido antes la causa. De 10 a 20 días.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        SOBRESEIMIENTO("Audiencia de sobreseimiento", Etapa.INTERMEDIA, 45, 15, null, 1, false, true, true, false,
                "El juez decide si pone fin al proceso sin juicio. De 0 a 15 días cuando hay objeciones.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        PROCEDIMIENTO_DIRECTO_SIMPLIFICADO("Audiencia de procedimiento directo, simplificado o juicio oral inmediato", Etapa.INTERMEDIA, 60, 20, null, 1, false, true, true, false,
                "Trámite abreviado para casos sencillos. De 10 a 20 días según el caso.", ANEXO,
                TipoJuez.JUEZ_GARANTIAS),
        // — Juicio —
        JUICIO_ORAL("Audiencia de juicio oral", Etapa.JUICIO, 240, 45, null, 3, false, true, true, false,
                "Debate público, oral y contradictorio ante el tribunal colegiado. De 15 a 45 días después de la intermedia. Puede continuar en varias sesiones.", ANEXO,
                TipoJuez.TRIBUNAL_JUICIO),
        SORTEO_JURADOS("Audiencia de sorteo de jurados", Etapa.JUICIO, 60, null, null, 1, false, true, true, false,
                "Se sortean los jurados el día anterior al juicio (a las 3:00 p. m.).", PROC,
                TipoJuez.TRIBUNAL_JUICIO),
        JUICIO_JURADOS("Audiencia de juicio con Tribunal de Jurados", Etapa.JUICIO, 360, 45, null, 1, false, true, true, true,
                "Juicio en el que un jurado decide sobre los hechos; lo dirige un juez presidente. Los jurados entran a las 11:00 a. m. o a las 2:00 p. m. Necesita sala de jurados.", PROC,
                TipoJuez.TRIBUNAL_JUICIO),
        LECTURA_SENTENCIA("Audiencia de lectura de sentencia", Etapa.JUICIO, 30, 10, null, 3, false, true, true, false,
                "El tribunal lee la sentencia. De 0 a 10 días después de anunciado el fallo.", ANEXO,
                TipoJuez.TRIBUNAL_JUICIO),
        JUICIO_MUNICIPAL("Audiencia de juicio ante Juez Municipal", Etapa.JUICIO, 120, null, null, 1, false, true, true, false,
                "Juicio de los delitos menores que la ley asigna al Juez Municipal.", "Código Procesal Penal, art. 45",
                TipoJuez.JUEZ_MUNICIPAL),
        AUDIENCIA_COMARCAL("Audiencia ante Juez Comarcal", Etapa.JUICIO, 60, null, null, 1, false, true, true, false,
                "Audiencia penal dentro de una comarca indígena.", "Código Procesal Penal, art. 48",
                TipoJuez.JUEZ_COMARCAL),
        // — Recursos —
        RECONSIDERACION("Audiencia de reconsideración", Etapa.RECURSOS, 30, 20, null, 1, false, true, true, false,
                "El mismo juez revisa una decisión que tomó en audiencia (Código Procesal Penal, art. 166).", "Código Procesal Penal, art. 166",
                TipoJuez.JUEZ_GARANTIAS, TipoJuez.TRIBUNAL_JUICIO, TipoJuez.JUEZ_CUMPLIMIENTO, TipoJuez.JUEZ_MUNICIPAL, TipoJuez.JUEZ_COMARCAL),
        APELACION("Audiencia de apelación", Etapa.RECURSOS, 60, 5, null, 3, false, true, true, false,
                "Las partes sustentan oralmente la apelación ante el Tribunal Superior (Código Procesal Penal, art. 170). De 0 a 5 días.", "Código Procesal Penal, art. 170",
                TipoJuez.MAGISTRADO_APELACIONES),
        ANULACION("Audiencia de anulación", Etapa.RECURSOS, 90, 10, null, 3, false, true, true, false,
                "Se discute la anulación de la sentencia o del juicio (Código Procesal Penal, arts. 177 y 178). De 5 a 10 días.", "Código Procesal Penal, arts. 177 y 178",
                TipoJuez.MAGISTRADO_APELACIONES),
        CASACION("Audiencia de casación", Etapa.RECURSOS, 120, 30, null, 3, false, true, true, false,
                "Se sustenta el recurso de casación ante la Sala Penal de la Corte (Código Procesal Penal, arts. 183 y 188). De 15 a 30 días.", "Código Procesal Penal, arts. 183 y 188",
                TipoJuez.MAGISTRADO_SALA_PENAL),
        HABEAS_CORPUS("Audiencia de hábeas corpus", Etapa.RECURSOS, 60, 0, null, 3, true, true, false, false,
                "Se decide con urgencia si una detención es ilegal.", "Código Procesal Penal, art. 41",
                TipoJuez.MAGISTRADO_APELACIONES),
        REVISION_SENTENCIA("Audiencia de revisión de sentencia", Etapa.RECURSOS, 90, null, null, 3, false, true, true, false,
                "Revisión de una sentencia firme ante la Sala Penal.", "Código Procesal Penal, art. 40",
                TipoJuez.MAGISTRADO_SALA_PENAL),
        JUZGAMIENTO_AFORADOS("Audiencia ante el Pleno (juzgamiento de aforados)", Etapa.RECURSOS, 240, null, null, 9, false, true, true, false,
                "Juzgamiento de funcionarios con fuero ante el Pleno de la Corte.", "Código Procesal Penal, art. 39",
                TipoJuez.MAGISTRADO_PLENO),
        // — Cumplimiento —
        SEGUIMIENTO_CUMPLIMIENTO("Audiencia de seguimiento del cumplimiento", Etapa.CUMPLIMIENTO, 30, 15, null, 1, false, true, true, false,
                "El Juez de Cumplimiento revisa cómo va el cumplimiento de la pena o de las condiciones. De 0 a 15 días.", ANEXO,
                TipoJuez.JUEZ_CUMPLIMIENTO),
        INCUMPLIMIENTO_CONDICIONES("Audiencia por incumplimiento de condiciones", Etapa.CUMPLIMIENTO, 45, 15, 7, 1, false, true, true, false,
                "Se decide qué pasa cuando el condenado no cumple las condiciones. Se agenda con al menos una semana de anticipación.", PROC,
                TipoJuez.JUEZ_CUMPLIMIENTO),
        COMPUTO_PENA("Audiencia de cómputo de la pena", Etapa.CUMPLIMIENTO, 30, 15, null, 1, false, true, true, false,
                "Se calcula el tiempo de pena que falta por cumplir.", ANEXO,
                TipoJuez.JUEZ_CUMPLIMIENTO),
        BENEFICIOS_PENITENCIARIOS("Audiencia de extinción o revocación de beneficios", Etapa.CUMPLIMIENTO, 45, 15, null, 1, false, true, true, false,
                "Se decide sobre libertad condicional, subrogados u otros beneficios.", ANEXO,
                TipoJuez.JUEZ_CUMPLIMIENTO);

        public final String nombre;
        public final Etapa etapa;
        /** Duración sugerida en minutos (orientativa, no oficial). */
        public final int duracionMin;
        /** Plazo máximo en días desde la solicitud (null = el Modelo de gestión no lo fija). */
        public final Integer plazoMaxDias;
        public final Integer anticipacionMinDias;
        public final int juecesRequeridos;
        /** Se puede celebrar fuera del horario hábil (turno de disponibilidad). */
        public final boolean urgente;
        public final boolean requiereFiscal;
        public final boolean requiereDefensor;
        public final boolean requiereSalaJurados;
        public final String descripcion;
        public final String fundamento;
        public final List<TipoJuez> tiposJuez;
        TipoAudiencia(String nombre, Etapa etapa, int duracionMin, Integer plazoMaxDias, Integer anticipacionMinDias,
                      int juecesRequeridos, boolean urgente, boolean requiereFiscal, boolean requiereDefensor,
                      boolean requiereSalaJurados, String descripcion, String fundamento, TipoJuez... tiposJuez) {
            this.nombre = nombre;
            this.etapa = etapa;
            this.duracionMin = duracionMin;
            this.plazoMaxDias = plazoMaxDias;
            this.anticipacionMinDias = anticipacionMinDias;
            this.juecesRequeridos = juecesRequeridos;
            this.urgente = urgente;
            this.requiereFiscal = requiereFiscal;
            this.requiereDefensor = requiereDefensor;
            this.requiereSalaJurados = requiereSalaJurados;
            this.descripcion = descripcion;
            this.fundamento = fundamento;
            this.tiposJuez = List.of(tiposJuez);
        }
    }

    // ───────────────────────────── Audiencia: estados, funciones, motivos ─────────────────────────────
    public enum EstadoAudiencia {
        PENDIENTE("Pendiente", true), CONFIRMADA("Confirmada", true), REALIZADA("Realizada", true),
        SUSPENDIDA("Suspendida", false), CANCELADA("Cancelada", false);
        public final String nombre;
        /** Si ocupa a las personas y la sala en su horario. */
        public final boolean bloquea;
        EstadoAudiencia(String nombre, boolean bloquea) { this.nombre = nombre; this.bloquea = bloquea; }
    }

    public enum FuncionAudiencia { JUEZ_PRESIDENTE, JUEZ_INTEGRANTE, AUXILIAR, FISCAL, DEFENSOR }

    /** Motivos frecuentes de suspensión (Modelo de gestión y monitoreo operativo del SPA). */
    public enum MotivoSuspension {
        INASISTENCIA_FISCAL("Inasistencia del fiscal"), INASISTENCIA_DEFENSOR("Inasistencia del defensor"),
        INASISTENCIA_IMPUTADO("Inasistencia del imputado"), INASISTENCIA_VICTIMA("Inasistencia de la víctima"),
        FALLA_TRASLADO_DETENIDO("Falla en el traslado del detenido"), FALLA_EQUIPOS("Falla de los equipos de grabación o conexión"),
        NOTIFICACION_FALLIDA("Notificación fallida"), AUSENCIA_JUEZ("Ausencia del juez"),
        SOLICITUD_DE_PARTE("Solicitud de una de las partes"), OTRO("Otro motivo");
        public final String nombre;
        MotivoSuspension(String nombre) { this.nombre = nombre; }
    }

    public enum TipoSala {
        SALA_AUDIENCIA("Sala de audiencias"), SALA_JUICIO_ORAL("Sala de juicio oral"), SALA_JURADOS("Sala de jurados");
        public final String nombre;
        TipoSala(String nombre) { this.nombre = nombre; }
    }

    public enum EstadoCausa {
        ACTIVA("Activa"), EN_ESPERA("En espera"), CERRADA("Cerrada");
        public final String nombre;
        EstadoCausa(String nombre) { this.nombre = nombre; }
    }

    public enum EstadoLaboral {
        ACTIVO("Activo"), LICENCIA("Con licencia"), SUSPENDIDO("Suspendido"), JUBILADO("Jubilado"), INACTIVO("Inactivo");
        public final String nombre;
        EstadoLaboral(String nombre) { this.nombre = nombre; }
    }

    // ───────────────────────────── JSON de /api/catalogos ─────────────────────────────
    private static Map<String, Object> mapa(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) m.put((String) pares[i], pares[i + 1]);
        return m;
    }

    private static <E extends Enum<E>> List<String> codigos(List<E> lista) {
        List<String> r = new ArrayList<>();
        for (E e : lista) r.add(e.name());
        return r;
    }

    /** Todo el catálogo en la forma que describe docs/API.md (sección 3). */
    public static Map<String, Object> json() {
        List<Object> roles = new ArrayList<>();
        for (Rol r : Rol.values()) roles.add(mapa("codigo", r.name(), "nombre", r.nombre));

        List<Object> distritos = new ArrayList<>();
        for (DistritoJudicial d : DistritoJudicial.values())
            distritos.add(mapa("codigo", d.name(), "nombre", d.nombre, "provincias", d.provincias,
                    "implementacion", d.implementacion.toString()));

        List<Object> tiposJuez = new ArrayList<>();
        for (TipoJuez t : TipoJuez.values())
            tiposJuez.add(mapa("codigo", t.name(), "nombre", t.nombre, "descripcion", t.descripcion,
                    "competencia", t.competencia, "integrantes", t.integrantes, "colegiado", t.colegiado(),
                    "fundamento", t.fundamento));

        List<Object> tiposAuxiliar = new ArrayList<>();
        for (TipoAuxiliar t : TipoAuxiliar.values())
            tiposAuxiliar.add(mapa("codigo", t.name(), "nombre", t.nombre, "cargoOficial", t.cargoOficial,
                    "seccion", t.seccion, "descripcion", t.descripcion, "funciones", t.funciones,
                    "asignableAudiencia", t.asignable, "requeridoEnAudiencia", t.cubreSala, "fuente", t.fuente));

        List<Object> etapas = new ArrayList<>();
        for (Etapa e : Etapa.values()) etapas.add(mapa("codigo", e.name(), "nombre", e.nombre, "descripcion", e.descripcion));

        List<Object> tiposAudiencia = new ArrayList<>();
        for (TipoAudiencia t : TipoAudiencia.values())
            tiposAudiencia.add(mapa("codigo", t.name(), "nombre", t.nombre, "etapa", t.etapa.name(),
                    "descripcion", t.descripcion, "tiposJuez", codigos(t.tiposJuez),
                    "juecesRequeridos", t.juecesRequeridos, "duracionMin", t.duracionMin,
                    "plazoMaxDias", t.plazoMaxDias, "anticipacionMinDias", t.anticipacionMinDias,
                    "urgente", t.urgente, "requiereFiscal", t.requiereFiscal, "requiereDefensor", t.requiereDefensor,
                    "requiereSalaJurados", t.requiereSalaJurados, "fundamento", t.fundamento));

        List<Object> estados = new ArrayList<>();
        for (EstadoAudiencia e : EstadoAudiencia.values()) estados.add(mapa("codigo", e.name(), "nombre", e.nombre, "bloquea", e.bloquea));
        List<Object> motivos = new ArrayList<>();
        for (MotivoSuspension m : MotivoSuspension.values()) motivos.add(mapa("codigo", m.name(), "nombre", m.nombre));
        List<Object> salas = new ArrayList<>();
        for (TipoSala s : TipoSala.values()) salas.add(mapa("codigo", s.name(), "nombre", s.nombre));
        List<Object> estCausa = new ArrayList<>();
        for (EstadoCausa s : EstadoCausa.values()) estCausa.add(mapa("codigo", s.name(), "nombre", s.nombre));
        List<Object> estLab = new ArrayList<>();
        for (EstadoLaboral s : EstadoLaboral.values()) estLab.add(mapa("codigo", s.name(), "nombre", s.nombre));

        List<Object> fuentes = Arrays.asList(
                mapa("titulo", "Código Procesal Penal de Panamá (Ley 63 de 2008)", "url", "https://docs.panama.justia.com/federales/leyes/63-de-2008-aug-29-2008.pdf"),
                mapa("titulo", "Modelo de gestión para las oficinas judiciales (Órgano Judicial)", "url", "https://www.organojudicial.gob.pa/uploads/blogs.dir/4/2023/09/406/modelo-de-gestion-para-las-oficinas-judiciales-validado.pdf"),
                mapa("titulo", "Procedimientos de la Oficina Judicial V4 (Órgano Judicial, 2016)", "url", "https://www.organojudicial.gob.pa/uploads/wp_repo/uploads/2009/07/Procedimientos-Oficina-Judicial-V4-2016.pdf"),
                mapa("titulo", "Resumen estadístico del Sistema Penal Acusatorio 2012-2023 (Órgano Judicial)", "url", "https://www.organojudicial.gob.pa/uploads/blogs.dir/1/2024/06/456/resumen-total-de-sistema-penal-acusatorio-consolidado-2012-2023.pdf"));

        return mapa("roles", roles, "distritos", distritos, "tiposJuez", tiposJuez, "tiposAuxiliar", tiposAuxiliar,
                "etapas", etapas, "tiposAudiencia", tiposAudiencia, "estadosAudiencia", estados,
                "motivosSuspension", motivos, "tiposSala", salas, "estadosCausa", estCausa, "estadosLaborales", estLab,
                "horario", mapa("inicio", "08:00", "fin", "17:00"), "fuentes", fuentes);
    }
}
