# SystemOPA — Agenda judicial del Sistema Penal Acusatorio (Panamá)

Sistema administrativo para programar las audiencias del Órgano Judicial bajo el Sistema Penal Acusatorio (CPP, Ley 63 de 2008):
causas, jueces, auxiliares de la Oficina Judicial, salas, fiscales y defensores, con validación automática para que **nunca se
programen dos audiencias a la misma hora con la misma sala, el mismo juez, el mismo auxiliar, el mismo fiscal o el mismo defensor**.

## Cómo ejecutarlo
1. **Clave de root** (si hace falta): `sql/1-cambiar-clave-root.sql`.
2. **Una sola vez, al actualizar desde la versión anterior**: ejecuta `sql/2-reiniciar-tablas.sql`. Esta versión cambia la estructura
   de las tablas (Hibernate `ddl-auto=update` no altera restricciones viejas), así que el script las borra y se vuelven a crear al arrancar.
   **Borra los datos de Causas, Audiencias, Notificaciones, Salas, Usuarios y Personal.**
3. **Arrancar**: `iniciar.bat` (Windows) o `./iniciar.sh` (Linux/Mac); pide la clave de MySQL (variable `DB_PASSWORD`).
4. Abre http://localhost:8080. Con `SEED_DEMO_USERS=true` (valor por defecto) se cargan datos de demostración **en una base de datos vacía**: unas 330 personas (jueces, auxiliares, fiscales, defensores), 25 salas, 67 causas y unas 690 audiencias repartidas en 7 semanas (3 atrás y 4 adelante), sin choques. Si ya arrancaste antes con datos viejos, ejecuta otra vez `sql/2-reiniciar-tablas.sql` para que se carguen.

### Cuentas de demostración
| Rol | Cédula | Clave |
|---|---|---|
| Administrador | `1-234-567` | `Patricia2024!` |
| Administrador | `3-567-890` | `Roberto2024!` |
| Jueza de Garantías | `8-123-456` | `Maria2024!` |
| Coordinadora de la Unidad de Trámite | `8-444-111` | `Opa2026!demo` |
| Resto del personal demo (jueces, auxiliares, fiscales, defensores) | ver «Participantes» | `Opa2026!demo` |

### Producción
Ejecuta `sql/3-limpiar-cuentas-demo.sql`, define `ADMIN_CEDULA` y `ADMIN_PASSWORD` (opcionales `ADMIN_NOMBRE`, `ADMIN_APELLIDO`; el primer
administrador se crea solo si no existe ninguno con cuenta) y arranca con `iniciar-produccion.bat/.sh` (sin datos demo, requiere HTTPS).
Otras variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `SEED_DEMO_USERS`, `COOKIE_SECURE`.

## Roles
| Rol | Qué puede hacer |
|---|---|
| ADMINISTRADOR | Todo: personal, cuentas, bitácora, más lo de gestión |
| COORDINADOR | Agenda, causas, salas, notificaciones, reportes; ve el directorio, no los datos de planilla |
| JUEZ, AUXILIAR, FISCAL, DEFENSOR | Solo «Mi agenda» (sus audiencias, solo lectura), la guía y su configuración |

Las cuentas creadas por el administrador llevan clave temporal y obligan a cambiarla en el primer ingreso.

## Qué incluye
- **Catálogos del SPA** (en código, con su fundamento legal): 5 etapas, 39 tipos de audiencia (duración, plazo máximo, quién preside, cuántos
  jueces), 8 tipos de juez (Garantías, Municipal, Cumplimiento, Tribunal de Juicio colegiado de 3, Tribunal de Jurados, Tribunal Superior de
  Apelaciones, Sala Penal de la Corte, Juez Comarcal), 17 cargos auxiliares de la Oficina Judicial (Auxiliar de Sala, Auxiliar de Causas,
  Ayudante de Sala, Agente de Seguridad, notificadores, intérprete, técnico AV, etc.), 4 distritos judiciales con su fecha de implementación.
- **Validador anti-choques** (`Service/ValidadorAgenda`, probado con 28 pruebas): choque de sala, juez, auxiliar, fiscal y defensor;
  competencia del juez según el tipo de audiencia; cantidad de jueces; imparcialidad (el juez de garantías de la investigación no preside
  el juicio); auxiliar de sala obligatorio; intérprete; personal activo; sala apta y activa (jurados); causa cerrada; fecha pasada.
  Advertencias confirmables: fuera de horario, feriado, plazo legal excedido, poca anticipación, sin fiscal/defensor/seguridad,
  distrito distinto, duración atípica.
- **Asignación sugerida**: el sistema propone sala, juez y auxiliares libres con el menor número de audiencias de la semana.
- Páginas: Panel, Agenda Semanal, Causas, Jueces y Tribunales, Auxiliares, Salas, Participantes (admin), Notificaciones, Reportes,
  Mi agenda, Guía del SPA, Configuración.
- Seguridad: sesión + CSRF, BCrypt, bloqueo tras 5 intentos fallidos (15 min), permisos por rol en el servidor, bitácora de acciones.

La referencia completa de endpoints está en `docs/API.md`.

## Pruebas
`./gradlew test` (ValidadorAgendaTest, DemoDatosTest, LoginAttemptServiceTest, SystemOpaApplicationTests).

## Aviso importante
La versión se terminó en un entorno sin acceso a Maven Central, por lo que **el proyecto Spring completo no se pudo compilar ni arrancar allí**.
Sí se compilaron y probaron con `javac` el validador, los catálogos y los datos de demostración, y se revisó la sintaxis de todo el Java y
el JavaScript; el frontend se probó en un navegador con una API simulada. La primera vez, ejecuta `./gradlew build` y revisa si aparece algún
error de compilación o de arranque.

## Fuentes de la investigación
Código Procesal Penal (Ley 63 de 2008), Modelo de gestión de oficinas judiciales y Procedimientos de la Oficina Judicial del Órgano Judicial
de Panamá, y estadísticas del SPA (ver `fuentes` en `/api/catalogos` y la pestaña «Distritos y fuentes» de la Guía del SPA).

## Usarlo desde el teléfono
La interfaz es adaptable (menú ☰, audiencias en tarjetas, formularios a pantalla completa) y se puede «instalar» como app.
1. **Misma red Wi-Fi**: deja el programa corriendo en la laptop. En la laptop abre `cmd` y ejecuta `ipconfig`; copia la «Dirección IPv4» (por ejemplo `192.168.1.25`).
2. Si Windows pregunta por el Firewall al arrancar Java, permite el acceso en **redes privadas**.
3. En el teléfono (conectado al mismo Wi-Fi) abre `http://192.168.1.25:8080` con tu IP. Para instalarlo: menú del navegador > «Añadir a pantalla de inicio».
4. **Fuera de casa / con datos móviles**: usa un túnel con HTTPS, por ejemplo `cloudflared tunnel --url http://localhost:8080` (Cloudflare) o `ngrok http 8080`, y abre el enlace que te muestre. Cuando lo expongas a internet, desactiva los datos demo (`SEED_DEMO_USERS=false`) y usa claves propias.
5. Para dejarlo siempre disponible sin la laptop hace falta alojarlo en un servidor (con MySQL y HTTPS) y arrancar con el perfil de producción.

## Servidor en la nube (siempre encendido)
Incluye `docs/DESPLIEGUE-AZURE.md` (estudiantes, sin tarjeta), `Dockerfile`, `docker-compose.yml` (MySQL + aplicación + HTTPS con Caddy) y la guía `docs/DESPLIEGUE-ORACLE.md` para Oracle Cloud «Always Free»; sirve igual en cualquier VPS.

## Aviso
Proyecto académico: no es un sistema oficial del Órgano Judicial de Panamá. Revisión técnica y hallazgos en `docs/REVISION.md`.
