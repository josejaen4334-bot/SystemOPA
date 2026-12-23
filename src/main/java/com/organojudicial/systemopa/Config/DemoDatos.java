package com.organojudicial.systemopa.Config;

import com.organojudicial.systemopa.Catalogo.Catalogos.TipoAudiencia;
import com.organojudicial.systemopa.Catalogo.Feriados;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Datos de demostración (pura información, sin Spring): personal, salas, causas y la agenda de una semana.
 * Los usa DemoSeeder y los verifica DemoDatosTest con las mismas reglas anti-choques de la aplicación.
 * Todos los nombres y números son inventados.
 */
public final class DemoDatos {

    private DemoDatos() {}

    public record PersonalDemo(String cedula, String nombre, String apellido, String rol, String tipoJuez,
                               String tipoAuxiliar, String cargo, String despacho, String distrito, String idiomas,
                               String estado, String clave) {}

    public record SalaDemo(String codigo, String nombre, String sede, String distrito, String tipo, int capacidad, boolean video) {}

    public record CausaDemo(String numero, String titulo, String delito, String etapa, String distrito, String imputado,
                            String victima, boolean detenido, String fiscal, String defensor) {}

    /** dia = días desde el lunes de la semana de referencia (negativo: semanas anteriores). */
    public record AudienciaDemo(String causa, String tipo, int dia, LocalTime hora, int duracion, String sala,
                                List<String> jueces, List<String> auxiliares, String fiscal, String defensor,
                                boolean interprete, String estado, String motivo) {}

    private static final String SPA1 = "PRIMERO", SPA2 = "SEGUNDO";
    private static final String CLAVE = "Opa2026!demo";

    private static PersonalDemo p(String ced, String nom, String ape, String rol, String tj, String ta, String cargo,
                                  String despacho, String dist, String idiomas, String estado, String clave) {
        return new PersonalDemo(ced, nom, ape, rol, tj, ta, cargo, despacho, dist, idiomas, estado, clave);
    }

    public static List<PersonalDemo> personal() {
        List<PersonalDemo> l = new ArrayList<>(personalBase());
        l.addAll(personalMasivo());
        return l;
    }

    private static List<PersonalDemo> personalBase() {
        List<PersonalDemo> l = new ArrayList<>();
        // Gestión
        l.add(p("1-234-567", "Patricia", "Jiménez", "ADMINISTRADOR", null, null, "Administradora del sistema", "Dirección de Tecnología", SPA1, null, "ACTIVO", "Patricia2024!"));
        l.add(p("3-567-890", "Roberto", "Herrera", "ADMINISTRADOR", null, null, "Administrador del sistema", "Dirección de Tecnología", SPA1, null, "ACTIVO", "Roberto2024!"));
        l.add(p("8-444-111", "Marta", "Quintero", "COORDINADOR", null, null, "Coordinadora de la Unidad de Trámite", "Oficina Judicial del SPA", SPA1, null, "ACTIVO", CLAVE));
        // Jueces de Garantías
        l.add(p("8-123-456", "María", "Rodríguez", "JUEZ", "JUEZ_GARANTIAS", null, "Jueza de Garantías", "Juzgado de Garantías 1", SPA1, null, "ACTIVO", "Maria2024!"));
        l.add(p("2-345-678", "Luis", "Castillo", "JUEZ", "JUEZ_GARANTIAS", null, "Juez de Garantías", "Juzgado de Garantías 2", SPA1, null, "ACTIVO", "LuisF2024!"));
        l.add(p("8-555-101", "Rafael", "Barría", "JUEZ", "JUEZ_GARANTIAS", null, "Juez de Garantías", "Juzgado de Garantías 3", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-555-102", "Elena", "Cedeño", "JUEZ", "JUEZ_GARANTIAS", null, "Jueza de Garantías", "Juzgado de Garantías 4", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("7-890-123", "Jorge", "Ramírez", "JUEZ", "JUEZ_GARANTIAS", null, "Juez de Garantías (jubilado)", "Juzgado de Garantías 5", SPA1, null, "JUBILADO", "Jorge2024!"));
        // Tribunal de Juicio (dos tribunales de tres)
        String[][] tj = {{"8-555-201", "Alberto", "Samaniego"}, {"8-555-202", "Rosa", "Pinzón"}, {"8-555-203", "Héctor", "Araúz"},
                {"8-555-204", "Lucía", "Batista"}, {"8-555-205", "Mario", "Delgado"}, {"8-555-206", "Teresa", "Villarreal"}};
        for (String[] t : tj) l.add(p(t[0], t[1], t[2], "JUEZ", "TRIBUNAL_JUICIO", null, "Juez/a del Tribunal de Juicio", "Tribunal de Juicio del SPA", SPA1, null, "ACTIVO", CLAVE));
        // Cumplimiento, Municipal, Comarcal
        l.add(p("8-555-301", "Víctor", "Mendieta", "JUEZ", "JUEZ_CUMPLIMIENTO", null, "Juez de Cumplimiento", "Juzgado de Cumplimiento 1", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-555-302", "Irene", "Solís", "JUEZ", "JUEZ_CUMPLIMIENTO", null, "Jueza de Cumplimiento", "Juzgado de Cumplimiento 2", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-555-401", "Carlos", "Atencio", "JUEZ", "JUEZ_MUNICIPAL", null, "Juez Municipal", "Juzgado Municipal de Panamá", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-555-402", "Delia", "Iglesias", "JUEZ", "JUEZ_COMARCAL", null, "Jueza Comarcal", "Juzgado Comarcal de Guna Yala", SPA1, "Guna, Español", "ACTIVO", CLAVE));
        // Magistrados
        String[][] ap = {{"8-555-501", "Gustavo", "Rivera"}, {"8-555-502", "Nelly", "Ábrego"}, {"8-555-503", "Ricardo", "Tejeira"}};
        for (String[] t : ap) l.add(p(t[0], t[1], t[2], "JUEZ", "MAGISTRADO_APELACIONES", null, "Magistrado/a del Tribunal Superior de Apelaciones", "Tribunal Superior de Apelaciones", SPA1, null, "ACTIVO", CLAVE));
        String[][] sp = {{"8-555-601", "Olmedo", "Cano"}, {"8-555-602", "Yadira", "Escobar"}, {"8-555-603", "Federico", "Lasso"}};
        for (String[] t : sp) l.add(p(t[0], t[1], t[2], "JUEZ", "MAGISTRADO_SALA_PENAL", null, "Magistrado/a de la Sala Penal", "Corte Suprema de Justicia — Sala Penal", SPA1, null, "ACTIVO", CLAVE));
        String[] pn = {"Ángela", "Bruno", "Camila", "Darío", "Ester", "Fabián", "Gloria", "Hugo", "Inés"};
        String[] pa = {"Aguilar", "Bonilla", "Castro", "De León", "Espino", "Fernández", "González", "Hernández", "Icaza"};
        for (int i = 0; i < 9; i++) l.add(p("8-555-70" + (i + 1), pn[i], pa[i], "JUEZ", "MAGISTRADO_PLENO", null, "Magistrado/a del Pleno", "Corte Suprema de Justicia — Pleno", SPA1, null, "ACTIVO", CLAVE));
        // Segundo distrito (Coclé y Veraguas)
        l.add(p("9-111-201", "Samuel", "Vergara", "JUEZ", "JUEZ_GARANTIAS", null, "Juez de Garantías", "Juzgado de Garantías de Coclé", SPA2, null, "ACTIVO", CLAVE));
        l.add(p("9-111-202", "Noris", "Quiel", "JUEZ", "TRIBUNAL_JUICIO", null, "Jueza del Tribunal de Juicio", "Tribunal de Juicio de Coclé", SPA2, null, "ACTIVO", CLAVE));
        l.add(p("9-111-203", "Pablo", "Jaén", "JUEZ", "TRIBUNAL_JUICIO", null, "Juez del Tribunal de Juicio", "Tribunal de Juicio de Coclé", SPA2, null, "ACTIVO", CLAVE));
        l.add(p("9-111-204", "Karina", "Moreno", "JUEZ", "TRIBUNAL_JUICIO", null, "Jueza del Tribunal de Juicio", "Tribunal de Juicio de Coclé", SPA2, null, "ACTIVO", CLAVE));
        // Auxiliares que asisten a audiencias
        l.add(p("8-666-101", "Ana", "Pitti", "AUXILIAR", null, "AUXILIAR_SALA", "Auxiliar de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-102", "Bernardo", "Cortés", "AUXILIAR", null, "AUXILIAR_SALA", "Auxiliar de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-103", "Cecilia", "Ortega", "AUXILIAR", null, "AUXILIAR_SALA", "Auxiliar de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-104", "Diego", "Montenegro", "AUXILIAR", null, "AUXILIAR_SALA", "Auxiliar de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-201", "Elisa", "Arosemena", "AUXILIAR", null, "AUXILIAR_CAUSAS", "Auxiliar de Causas", "Oficina Judicial — Sección de Causas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-202", "Fernando", "Lezcano", "AUXILIAR", null, "AUXILIAR_CAUSAS", "Auxiliar de Causas", "Oficina Judicial — Sección de Causas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-301", "Giselle", "Rujano", "AUXILIAR", null, "AYUDANTE_SALA", "Ayudante de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-302", "Henry", "Sánchez", "AUXILIAR", null, "AYUDANTE_SALA", "Ayudante de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-401", "Isaac", "Barrera", "AUXILIAR", null, "AGENTE_SEGURIDAD", "Agente de Seguridad", "Seguridad del Órgano Judicial", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-402", "Jaime", "Núñez", "AUXILIAR", null, "AGENTE_SEGURIDAD", "Agente de Seguridad", "Seguridad del Órgano Judicial", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-403", "Kenia", "Pérez", "AUXILIAR", null, "AGENTE_SEGURIDAD", "Agente de Seguridad", "Seguridad del Órgano Judicial", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-501", "Leonor", "Chen", "AUXILIAR", null, "AUXILIAR_TESTIGOS_PERITOS", "Auxiliar de Atención de Testigos y Peritos", "Oficina Judicial — Testigos y Peritos", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-601", "Manuel", "Ibarra", "AUXILIAR", null, "TECNICO_AUDIO_VIDEO", "Técnico de Audio, Video e Informática", "Unidad de Gestión Administrativa", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-666-701", "Nadia", "Brown", "AUXILIAR", null, "INTERPRETE", "Intérprete", "Oficina Judicial del SPA", SPA1, "Inglés, Español", "ACTIVO", CLAVE));
        l.add(p("8-666-702", "Omar", "Santos", "AUXILIAR", null, "INTERPRETE", "Intérprete", "Oficina Judicial del SPA", SPA1, "Ngäbere, Español, Lengua de señas panameña", "ACTIVO", CLAVE));
        l.add(p("8-666-801", "Paola", "Smith", "AUXILIAR", null, "OFICIAL_MAYOR_ESCRIBIENTE", "Oficial Mayor", "Juzgado Comarcal de Guna Yala", SPA1, "Guna, Español", "ACTIVO", CLAVE));
        l.add(p("9-666-101", "Quirino", "Batista", "AUXILIAR", null, "AUXILIAR_SALA", "Auxiliar de Sala", "Oficina Judicial de Coclé", SPA2, null, "ACTIVO", CLAVE));
        l.add(p("9-666-401", "Rubén", "Cedeño", "AUXILIAR", null, "AGENTE_SEGURIDAD", "Agente de Seguridad", "Seguridad del Órgano Judicial", SPA2, null, "ACTIVO", CLAVE));
        // Cargos de la Oficina Judicial que NO asisten a audiencias (existen en el catálogo y se pueden registrar)
        l.add(p("8-777-001", "Sandra", "Moreno", "AUXILIAR", null, "DIRECTOR_OFICINA_JUDICIAL", "Directora de la Oficina Judicial", "Oficina Judicial del SPA", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-777-002", "Tomás", "Vega", "AUXILIAR", null, "NOTIFICADOR_CCJ", "Notificador", "Centro de Comunicaciones Judiciales", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-777-003", "Úrsula", "Mojica", "AUXILIAR", null, "AUXILIAR_ATENCION_PUBLICO", "Auxiliar de Atención al Público", "Oficina Judicial — Atención al Público", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-777-004", "Víctor", "Gaitán", "AUXILIAR", null, "AUXILIAR_RECURSOS", "Auxiliar de Acciones y Recursos", "Oficina Judicial — Acciones y Recursos", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-777-005", "Wendy", "Lasso", "AUXILIAR", null, "AUXILIAR_CUMPLIMIENTO", "Auxiliar de Cumplimiento", "Oficina Judicial — Cumplimiento", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-777-006", "Ximena", "Rojas", "AUXILIAR", null, "PSICOLOGO", "Psicóloga", "Oficina Judicial — Cumplimiento", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-777-007", "Yahir", "Caballero", "AUXILIAR", null, "TRABAJADOR_SOCIAL", "Trabajador Social", "Oficina Judicial — Cumplimiento", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("8-777-008", "Zoraida", "Pimentel", "AUXILIAR", null, "AUXILIAR_GESTION_ADMINISTRATIVA", "Auxiliar de Gestión Administrativa", "Unidad de Gestión Administrativa", SPA1, null, "ACTIVO", CLAVE));
        // Fiscales y defensores
        l.add(p("4-789-012", "Carlos", "Gómez", "FISCAL", null, null, "Fiscal de Circuito", "Fiscalía Regional de Panamá", SPA1, null, "ACTIVO", "Carlos2024!"));
        l.add(p("5-678-901", "Gabriela", "Vargas", "FISCAL", null, null, "Fiscal de Circuito", "Fiscalía Regional de Panamá", SPA1, null, "ACTIVO", "Gabriela2024!"));
        l.add(p("6-901-234", "Sofía", "Morales", "FISCAL", null, null, "Fiscal de Circuito", "Fiscalía Regional de Panamá", SPA1, null, "ACTIVO", "Sofia2024!"));
        l.add(p("4-100-301", "Tomás", "Reyes", "FISCAL", null, null, "Fiscal Superior", "Fiscalía Superior de Panamá", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("9-456-789", "Ana", "Martínez", "DEFENSOR", null, null, "Defensora Pública", "Instituto de Defensoría de Oficio", SPA1, null, "ACTIVO", "AnaLucia2024!"));
        l.add(p("9-012-345", "Eduardo", "Fuentes", "DEFENSOR", null, null, "Defensor Público", "Instituto de Defensoría de Oficio", SPA1, null, "ACTIVO", "Eduardo2024!"));
        l.add(p("9-100-401", "Valeria", "Ponce", "DEFENSOR", null, null, "Defensora Pública", "Instituto de Defensoría de Oficio", SPA1, null, "ACTIVO", CLAVE));
        l.add(p("9-100-402", "Walter", "Saldaña", "DEFENSOR", null, null, "Defensor Público", "Instituto de Defensoría de Oficio", SPA1, null, "ACTIVO", CLAVE));
        return l;
    }

    public static List<SalaDemo> salas() {
        List<SalaDemo> l = new ArrayList<>(salasBase());
        l.addAll(salasMasivas());
        return l;
    }

    private static List<SalaDemo> salasBase() {
        return List.of(
                new SalaDemo("SA-101", "Sala de Audiencias 101", "Edificio del SPA, Ancón", SPA1, "SALA_AUDIENCIA", 40, true),
                new SalaDemo("SA-102", "Sala de Audiencias 102", "Edificio del SPA, Ancón", SPA1, "SALA_AUDIENCIA", 40, true),
                new SalaDemo("SA-103", "Sala de Audiencias 103", "Edificio del SPA, Ancón", SPA1, "SALA_AUDIENCIA", 30, false),
                new SalaDemo("SJO-201", "Sala de Juicio Oral 201", "Edificio del SPA, Ancón", SPA1, "SALA_JUICIO_ORAL", 80, true),
                new SalaDemo("SJ-301", "Sala de Jurados 301", "Edificio del SPA, Ancón", SPA1, "SALA_JURADOS", 120, true),
                new SalaDemo("SAP-401", "Sala del Tribunal Superior de Apelaciones", "Edificio del SPA, Ancón", SPA1, "SALA_AUDIENCIA", 30, true),
                new SalaDemo("CO-101", "Sala de Audiencias de Coclé", "Palacio de Justicia, Penonomé", SPA2, "SALA_AUDIENCIA", 35, false));
    }

    public static List<CausaDemo> causas() {
        List<CausaDemo> l = new ArrayList<>(causasBase());
        l.addAll(causasMasivas());
        return l;
    }

    private static List<CausaDemo> causasBase() {
        return List.of(
                new CausaDemo("2026-0001234", "Ministerio Público vs. Herrera Sandoval, J.", "Homicidio doloso", "INTERMEDIA", SPA1, "José Herrera Sandoval", "N. N.", true, "4-789-012", "9-456-789"),
                new CausaDemo("2026-0002345", "Ministerio Público vs. Pinilla Araúz, D.", "Robo agravado", "INVESTIGACION", SPA1, "Daniel Pinilla Araúz", "Comercial La Esquina, S. A.", true, "5-678-901", "9-012-345"),
                new CausaDemo("2026-0003456", "Ministerio Público vs. Mora Gutiérrez, S.", "Estafa", "INVESTIGACION", SPA1, "Sandra Mora Gutiérrez", "Inversiones del Istmo, S. A.", false, "6-901-234", "9-100-401"),
                new CausaDemo("2026-0004567", "Ministerio Público vs. Tello Barsallo, R.", "Delito relacionado con drogas", "JUICIO", SPA1, "Rubén Tello Barsallo", "Estado panameño", true, "4-789-012", "9-456-789"),
                new CausaDemo("2025-0009876", "Ministerio Público vs. Ábrego Chávez, M.", "Lesiones personales", "CUMPLIMIENTO", SPA1, "Mario Ábrego Chávez", "L. P. R.", false, "6-901-234", "9-012-345"),
                new CausaDemo("2026-0005678", "Ministerio Público vs. Quintero Lee, F.", "Violencia doméstica", "INVESTIGACION", SPA1, "Fidel Quintero Lee", "A. M. D.", false, "6-901-234", "9-100-402"),
                new CausaDemo("2025-0004321", "Ministerio Público vs. Ríos Cedeño, E. (apelación)", "Homicidio doloso", "RECURSOS", SPA1, "Esteban Ríos Cedeño", "N. N.", true, "5-678-901", "9-012-345"));
    }

    private static final String JUEZ_MARIA = "8-123-456", JUEZ_LUIS = "2-345-678", JUEZ_RAFAEL = "8-555-101", JUEZ_ELENA = "8-555-102";
    private static final String S1 = "8-666-101", S2 = "8-666-102", S3 = "8-666-103", S4 = "8-666-104";
    private static final String SEG1 = "8-666-401", SEG2 = "8-666-402", SEG3 = "8-666-403", AYU1 = "8-666-301", INT1 = "8-666-702";

    private static AudienciaDemo a(String causa, String tipo, int dia, int h, int m, int dur, String sala, List<String> jueces,
                                   List<String> aux, String fiscal, String defensor, boolean interprete, String estado, String motivo) {
        return new AudienciaDemo(causa, tipo, dia, LocalTime.of(h, m), dur, sala, jueces, aux, fiscal, defensor, interprete, estado, motivo);
    }

    /** Agenda de una semana (lunes = día 0) más el historial de las causas. Sin choques de sala, juez ni auxiliar. */
    public static List<AudienciaDemo> audiencias() {
        return audiencias(lunesDeReferencia(LocalDate.now()));
    }

    /** Agenda base + agenda masiva (casi 50 días hábiles) respetando los feriados a partir del lunes de referencia. */
    public static List<AudienciaDemo> audiencias(LocalDate lunes) {
        List<AudienciaDemo> l = new ArrayList<>(audienciasBase());
        l.addAll(audienciasMasivas(lunes));
        return l;
    }

    private static List<AudienciaDemo> audienciasBase() {
        List<AudienciaDemo> l = new ArrayList<>();
        // Historial (ya realizadas): respaldan las reglas de imparcialidad
        l.add(a("2026-0001234", "LEGALIZACION_APREHENSION", -17, 8, 30, 30, "SA-101", List.of(JUEZ_MARIA), List.of(S1, SEG1), "4-789-012", "9-456-789", false, "REALIZADA", null));
        l.add(a("2026-0001234", "FORMULACION_IMPUTACION", -14, 9, 0, 45, "SA-101", List.of(JUEZ_MARIA), List.of(S1, SEG1), "4-789-012", "9-456-789", false, "REALIZADA", null));
        l.add(a("2026-0004567", "FORMULACION_ACUSACION", -28, 9, 0, 90, "SA-102", List.of(JUEZ_LUIS), List.of(S2, SEG2), "4-789-012", "9-456-789", false, "REALIZADA", null));
        // Lunes
        l.add(a("2026-0001234", "FORMULACION_ACUSACION", 0, 9, 0, 90, "SA-101", List.of(JUEZ_LUIS), List.of(S1, SEG1), "4-789-012", "9-456-789", false, "CONFIRMADA", null));
        l.add(a("2026-0002345", "FORMULACION_IMPUTACION", 0, 9, 0, 45, "SA-102", List.of(JUEZ_MARIA), List.of(S2, SEG2), "5-678-901", "9-012-345", false, "CONFIRMADA", null));
        l.add(a("2026-0003456", "MEDIDAS_CAUTELARES", 0, 11, 0, 60, "SA-102", List.of(JUEZ_MARIA), List.of(S2), "6-901-234", "9-100-401", false, "PENDIENTE", null));
        // Martes
        l.add(a("2026-0004567", "JUICIO_ORAL", 1, 8, 30, 240, "SJO-201", List.of("8-555-201", "8-555-202", "8-555-203"), List.of(S3, AYU1, SEG3), "4-789-012", "9-456-789", false, "CONFIRMADA", null));
        l.add(a("2026-0002345", "REVISION_MEDIDA_CAUTELAR", 1, 10, 0, 30, "SA-101", List.of(JUEZ_RAFAEL), List.of(S1, SEG1), "5-678-901", "9-012-345", false, "PENDIENTE", null));
        l.add(a("2026-0005678", "MEDIDAS_PROTECCION", 1, 14, 0, 30, "SA-103", List.of(JUEZ_ELENA), List.of(S4), "6-901-234", null, false, "PENDIENTE", null));
        l.add(a("2026-0003456", "OTRAS_SOLICITUDES_GARANTIAS", 1, 15, 0, 30, "SA-102", List.of(JUEZ_RAFAEL), List.of(S2), "6-901-234", "9-100-401", false, "SUSPENDIDA", "INASISTENCIA_DEFENSOR"));
        // Miércoles
        l.add(a("2026-0004567", "JUICIO_ORAL", 2, 8, 30, 240, "SJO-201", List.of("8-555-201", "8-555-202", "8-555-203"), List.of(S3, AYU1, SEG3), "4-789-012", "9-456-789", false, "PENDIENTE", null));
        l.add(a("2025-0004321", "APELACION", 2, 9, 0, 60, "SAP-401", List.of("8-555-501", "8-555-502", "8-555-503"), List.of(S1), "5-678-901", "9-012-345", false, "PENDIENTE", null));
        // Jueves
        l.add(a("2025-0009876", "SEGUIMIENTO_CUMPLIMIENTO", 3, 9, 0, 30, "SA-103", List.of("8-555-301"), List.of(S4), "6-901-234", "9-012-345", false, "PENDIENTE", null));
        l.add(a("2026-0005678", "CONTROL_ACTOS_INVESTIGACION", 3, 10, 0, 45, "SA-102", List.of(JUEZ_LUIS), List.of(S2), "6-901-234", "9-100-402", false, "PENDIENTE", null));
        // Viernes
        l.add(a("2026-0003456", "ACUERDO_PENA", 4, 9, 0, 45, "SA-101", List.of(JUEZ_ELENA), List.of(S1), "6-901-234", "9-100-401", false, "PENDIENTE", null));
        l.add(a("2026-0002345", "MEDIDAS_CAUTELARES", 4, 10, 0, 60, "SA-102", List.of(JUEZ_RAFAEL), List.of(S2, INT1, SEG2), "5-678-901", "9-012-345", true, "PENDIENTE", null));
        return l;
    }

    // ═════════════════════════ DATOS MASIVOS (para probar volumen) ═════════════════════════
    // Recursos totalmente separados de los datos base; se reparten con índices rotativos para que nunca choquen.

    private static final String[] NOMBRES = {"Adriana", "Alberto", "Alejandro", "Andrea", "Antonio", "Beatriz", "Benjamín", "Camilo", "Carmen", "César",
            "Daniela", "David", "Diana", "Emilio", "Estela", "Felipe", "Fernanda", "Gabriel", "Graciela", "Guillermo",
            "Helena", "Ignacio", "Isabel", "Javier", "Julia", "Kevin", "Laura", "Leonardo", "Lorena", "Marcos",
            "Marisol", "Mateo", "Natalia", "Néstor", "Olga", "Pedro", "Raquel", "Santiago", "Tatiana", "Vicente"};
    private static final String[] APELLIDOS = {"Abrego", "Acosta", "Aguirre", "Alvarado", "Arias", "Bernal", "Bethancourt", "Cabrera", "Carrasco", "Castillo",
            "Correa", "Chávez", "Delgado", "Domínguez", "Escudero", "Fábrega", "Franco", "Garrido", "Guerra", "Herrera",
            "Jiménez", "Lombardo", "Madrid", "Mendoza", "Miranda", "Navarro", "Olivares", "Palacios", "Quijano", "Ramos",
            "Salazar", "Samudio", "Serrano", "Tapia", "Urriola", "Valdés", "Villalobos", "Wong", "Zambrano", "Zurita"};

    private static String ced(String grupo, int i) { return grupo + "-" + String.format("%03d", i + 1); }

    private static int contadorNombres;

    private static void grupo(List<PersonalDemo> l, String pref, int n, String rol, String tj, String ta, String cargo,
                              String despacho, String dist, String idiomas, int conCuenta) {
        for (int i = 0; i < n; i++) {
            int k = contadorNombres++;
            l.add(p(ced(pref, i), NOMBRES[(k * 7 + 3) % NOMBRES.length], APELLIDOS[(k * 11 + 5) % APELLIDOS.length], rol, tj, ta, cargo,
                    despacho, dist, idiomas, "ACTIVO", i < conCuenta ? CLAVE : null));
        }
    }

    private static List<PersonalDemo> personalMasivo() {
        contadorNombres = 0;
        List<PersonalDemo> l = new ArrayList<>();
        grupo(l, "8-801", 24, "JUEZ", "JUEZ_GARANTIAS", null, "Juez/a de Garantías", "Juzgado de Garantías (turno)", SPA1, null, 2);
        grupo(l, "8-802", 18, "JUEZ", "TRIBUNAL_JUICIO", null, "Juez/a del Tribunal de Juicio", "Tribunal de Juicio", SPA1, null, 2);
        grupo(l, "8-803", 6, "JUEZ", "JUEZ_CUMPLIMIENTO", null, "Juez/a de Cumplimiento", "Juzgado de Cumplimiento", SPA1, null, 1);
        grupo(l, "8-804", 6, "JUEZ", "JUEZ_MUNICIPAL", null, "Juez/a Municipal", "Juzgado Municipal", SPA1, null, 1);
        grupo(l, "8-805", 6, "JUEZ", "MAGISTRADO_APELACIONES", null, "Magistrado/a del Tribunal Superior de Apelaciones", "Tribunal Superior de Apelaciones", SPA1, null, 1);
        grupo(l, "8-811", 40, "AUXILIAR", null, "AUXILIAR_SALA", "Auxiliar de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, 3);
        grupo(l, "8-812", 12, "AUXILIAR", null, "AYUDANTE_SALA", "Ayudante de Sala", "Oficina Judicial — Sección de Salas", SPA1, null, 1);
        grupo(l, "8-813", 24, "AUXILIAR", null, "AGENTE_SEGURIDAD", "Agente de Seguridad", "Seguridad del Órgano Judicial", SPA1, null, 1);
        grupo(l, "8-814", 6, "AUXILIAR", null, "AUXILIAR_TESTIGOS_PERITOS", "Auxiliar de Atención de Testigos y Peritos", "Oficina Judicial — Testigos y Peritos", SPA1, null, 1);
        grupo(l, "8-815", 6, "AUXILIAR", null, "TECNICO_AUDIO_VIDEO", "Técnico de Audio, Video e Informática", "Unidad de Gestión Administrativa", SPA1, null, 1);
        grupo(l, "8-816", 6, "AUXILIAR", null, "INTERPRETE", "Intérprete", "Oficina Judicial del SPA", SPA1, "Inglés, Español", 1);
        grupo(l, "8-817", 10, "AUXILIAR", null, "AUXILIAR_CAUSAS", "Auxiliar de Causas", "Oficina Judicial — Sección de Causas", SPA1, null, 1);
        grupo(l, "4-801", 48, "FISCAL", null, null, "Fiscal de Circuito", "Fiscalía Regional de Panamá", SPA1, null, 3);
        grupo(l, "9-801", 48, "DEFENSOR", null, null, "Defensor/a Público/a", "Instituto de Defensoría de Oficio", SPA1, null, 3);
        // Personal que no se puede asignar: sirve para probar el filtro de "personal activo"
        l.add(new PersonalDemo(ced("8-806", 0), "Hilario", "Vallarino", "JUEZ", "JUEZ_GARANTIAS", null, "Juez de Garantías (con licencia)", "Juzgado de Garantías (turno)", SPA1, null, "LICENCIA", null));
        l.add(new PersonalDemo(ced("8-806", 1), "Rosario", "Tuñón", "JUEZ", "JUEZ_GARANTIAS", null, "Jueza de Garantías (suspendida)", "Juzgado de Garantías (turno)", SPA1, null, "SUSPENDIDO", null));
        l.add(new PersonalDemo(ced("8-806", 2), "Evaristo", "Calvo", "JUEZ", "JUEZ_GARANTIAS", null, "Juez de Garantías (jubilado)", "Juzgado de Garantías (turno)", SPA1, null, "JUBILADO", null));
        return l;
    }

    private static List<SalaDemo> salasMasivas() {
        List<SalaDemo> l = new ArrayList<>();
        for (int i = 4; i <= 15; i++) {
            l.add(new SalaDemo("SA-" + (100 + i), "Sala de Audiencias " + (100 + i), "Edificio del SPA, Ancón", SPA1, "SALA_AUDIENCIA", 25 + (i % 4) * 5, i % 3 != 0));
        }
        l.add(new SalaDemo("SJO-202", "Sala de Juicio Oral 202", "Edificio del SPA, Ancón", SPA1, "SALA_JUICIO_ORAL", 80, true));
        l.add(new SalaDemo("SJO-203", "Sala de Juicio Oral 203", "Edificio del SPA, Ancón", SPA1, "SALA_JUICIO_ORAL", 70, true));
        l.add(new SalaDemo("SJ-302", "Sala de Jurados 302", "Edificio del SPA, Ancón", SPA1, "SALA_JURADOS", 100, true));
        l.add(new SalaDemo("SAP-402", "Sala de Apelaciones 402", "Edificio del SPA, Ancón", SPA1, "SALA_AUDIENCIA", 30, true));
        l.add(new SalaDemo("CO-102", "Sala de Audiencias 2 de Coclé", "Palacio de Justicia, Penonomé", SPA2, "SALA_AUDIENCIA", 30, false));
        l.add(new SalaDemo("CO-103", "Sala de Juicio Oral de Coclé", "Palacio de Justicia, Penonomé", SPA2, "SALA_JUICIO_ORAL", 50, true));
        return l;
    }

    private static final String[] DELITOS = {"Robo", "Hurto", "Estafa", "Homicidio doloso", "Lesiones personales", "Violencia doméstica", "Robo agravado",
            "Delito relacionado con drogas", "Posesión ilícita de armas", "Amenazas", "Peculado", "Falsificación de documentos", "Receptación",
            "Daños a la propiedad", "Abuso sexual", "Extorsión", "Blanqueo de capitales", "Tráfico de personas", "Secuestro", "Incendio"};

    /** 60 causas: 0-31 investigación, 32-39 intermedia, 40-47 cumplimiento, 48-55 juicio, 56-59 recursos. */
    private static List<CausaDemo> causasMasivas() {
        List<CausaDemo> l = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            String etapa = i < 32 ? "INVESTIGACION" : i < 40 ? "INTERMEDIA" : i < 48 ? "CUMPLIMIENTO" : i < 56 ? "JUICIO" : "RECURSOS";
            int anio = "INVESTIGACION".equals(etapa) ? 2026 : "INTERMEDIA".equals(etapa) ? 2026 : "CUMPLIMIENTO".equals(etapa) ? 2024 : "JUICIO".equals(etapa) ? 2025 : 2025;
            int fi = i < 48 ? i % 32 : i < 56 ? 32 + (i - 48) : 40 + (i - 56);
            String ape = APELLIDOS[(i * 13 + 2) % APELLIDOS.length];
            String nom = NOMBRES[(i * 9 + 4) % NOMBRES.length];
            String delito = DELITOS[i % DELITOS.length];
            boolean detenido = !"CUMPLIMIENTO".equals(etapa) && i % 3 == 0;
            l.add(new CausaDemo(String.format("%d-%07d", anio, 10001 + i),
                    "Ministerio Público vs. " + ape + " " + APELLIDOS[(i * 5 + 9) % APELLIDOS.length] + ", " + nom.charAt(0) + ".",
                    delito, etapa, SPA1, nom + " " + ape + " " + APELLIDOS[(i * 5 + 9) % APELLIDOS.length],
                    i % 4 == 0 ? "Estado panameño" : NOMBRES[(i * 3 + 1) % NOMBRES.length].charAt(0) + ". " + APELLIDOS[(i * 7 + 6) % APELLIDOS.length],
                    detenido, ced("4-801", fi), ced("9-801", fi)));
        }
        return l;
    }

    private static final String[] TIPOS_INVESTIGACION = {"FORMULACION_IMPUTACION", "MEDIDAS_CAUTELARES", "REVISION_MEDIDA_CAUTELAR", "MEDIDAS_PROTECCION",
            "CONTROL_ACTOS_INVESTIGACION", "ACUERDO_PENA", "CRITERIO_OPORTUNIDAD", "SUSPENSION_PROCESO_CONDICIONES", "DERIVACION_MEDIACION",
            "ANTICIPO_JURISDICCIONAL_PRUEBA", "LEGALIZACION_APREHENSION", "OTRAS_SOLICITUDES_GARANTIAS"};
    private static final String[] TIPOS_INTERMEDIA = {"SOBRESEIMIENTO", "PROCEDIMIENTO_DIRECTO_SIMPLIFICADO", "FORMULACION_ACUSACION"};
    private static final String[] TIPOS_CUMPLIMIENTO = {"SEGUIMIENTO_CUMPLIMIENTO", "INCUMPLIMIENTO_CONDICIONES", "COMPUTO_PENA", "BENEFICIOS_PENITENCIARIOS"};
    private static final String[] MOTIVOS = {"INASISTENCIA_FISCAL", "INASISTENCIA_DEFENSOR", "INASISTENCIA_IMPUTADO", "FALLA_TRASLADO_DETENIDO", "FALLA_EQUIPOS", "NOTIFICACION_FALLIDA", "SOLICITUD_DE_PARTE"};

    private static AudienciaDemo masiva(CausaDemo c, String tipo, int dia, LocalTime hora, String sala, List<String> jueces, List<String> aux,
                                        boolean interprete, int g) {
        String estado;
        String motivo = null;
        if (g % 13 == 0) { estado = "SUSPENDIDA"; motivo = MOTIVOS[(g / 13) % MOTIVOS.length]; }
        else if (g % 19 == 0) estado = "CANCELADA";
        else if (dia < 0) estado = "REALIZADA";
        else estado = g % 2 == 0 ? "CONFIRMADA" : "PENDIENTE";
        return new AudienciaDemo(c.numero(), tipo, dia, hora, TipoAudiencia.valueOf(tipo).duracionMin, sala, jueces, aux,
                c.fiscal(), c.defensor(), interprete, estado, motivo);
    }

    private static List<AudienciaDemo> audienciasMasivas(LocalDate lunes) {
        List<CausaDemo> cs = causasMasivas();
        List<AudienciaDemo> l = new ArrayList<>();
        int[] horas = {8, 9, 10, 13, 14, 15};
        int g = 0, k = 0;
        for (int dia = -21; dia <= 27; dia++) {
            LocalDate f = lunes.plusDays(dia);
            if (f.getDayOfWeek().getValue() > 5 || Feriados.nombre(f) != null) continue;
            int concurrentes = 2 + (k % 2);
            // Audiencias de una hora o menos, en bloques de hora: 12 salas, 24 jueces, 30 auxiliares y 16 agentes rotando
            for (int b = 0; b < horas.length; b++) {
                for (int j = 0; j < concurrentes; j++, g++) {
                    CausaDemo c = cs.get(g % 48);
                    String etapa = c.etapa();
                    String tipo, juez;
                    if ("INVESTIGACION".equals(etapa)) {
                        tipo = TIPOS_INVESTIGACION[(g * 5 + g / 48) % TIPOS_INVESTIGACION.length];
                        juez = ced("8-801", g % 24);
                    } else if ("INTERMEDIA".equals(etapa)) {
                        tipo = TIPOS_INTERMEDIA[(g / 48 + g) % TIPOS_INTERMEDIA.length];
                        juez = ced("8-801", g % 24);
                    } else {
                        tipo = TIPOS_CUMPLIMIENTO[(g / 48 + g) % TIPOS_CUMPLIMIENTO.length];
                        juez = ced("8-803", g % 6);
                    }
                    boolean interprete = (g % 48) % 9 == 4;
                    List<String> aux = new ArrayList<>(List.of(ced("8-811", g % 30), ced("8-813", g % 16)));
                    if (interprete) aux.add(ced("8-816", g % 6));
                    String sala = "SA-" + (104 + (b * 3 + j + k) % 12);
                    l.add(masiva(c, tipo, dia, LocalTime.of(horas[b], 0), sala, List.of(juez), aux, interprete, g));
                }
            }
            // Juicios orales de 4 horas (mañana y tarde) con tribunales de 3 jueces en dos salas de juicio oral
            for (int lane = 0; lane < 4; lane++, g++) {
                int tribunal = (2 * k + lane) % 6;
                CausaDemo c = cs.get(48 + (4 * k + lane) % 8);
                List<String> jueces = List.of(ced("8-802", tribunal * 3), ced("8-802", tribunal * 3 + 1), ced("8-802", tribunal * 3 + 2));
                List<String> aux = List.of(ced("8-811", 30 + lane), ced("8-812", lane), ced("8-813", 16 + lane), ced("8-815", lane));
                LocalTime hora = lane < 2 ? LocalTime.of(8, 30) : LocalTime.of(13, 0);
                l.add(masiva(c, "JUICIO_ORAL", dia, hora, lane % 2 == 0 ? "SJO-202" : "SJO-203", jueces, aux, false, g));
            }
            // Apelaciones: paneles de 3 magistrados
            for (int lane = 0; lane < 2; lane++, g++) {
                int panel = (k + lane) % 2;
                CausaDemo c = cs.get(56 + (2 * k + lane) % 4);
                List<String> jueces = List.of(ced("8-805", panel * 3), ced("8-805", panel * 3 + 1), ced("8-805", panel * 3 + 2));
                List<String> aux = List.of(ced("8-811", 34 + lane), ced("8-813", 20 + lane));
                l.add(masiva(c, "APELACION", dia, LocalTime.of(lane == 0 ? 9 : 14, 0), "SAP-402", jueces, aux, false, g));
            }
            k++;
        }
        return l;
    }

    /** Lunes de la semana de referencia: el de esta semana, o el próximo si hoy es fin de semana. */
    public static LocalDate lunesDeReferencia(LocalDate hoy) {
        LocalDate lunes = hoy.minusDays(hoy.getDayOfWeek().getValue() - 1L);
        return hoy.getDayOfWeek().getValue() >= 6 ? lunes.plusDays(7) : lunes;
    }
}
