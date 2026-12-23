# SystemOPA · Agenda de audiencias del Sistema Penal Acusatorio (Panamá)

Aplicación web para **programar y controlar las audiencias** del Sistema Penal Acusatorio (SPA): causas, jueces, auxiliares, salas, fiscales y defensores. Su función principal es el **validador anti-choques**: el sistema no deja agendar dos audiencias a la misma hora con la misma sala, el mismo juez, el mismo auxiliar, el mismo fiscal o el mismo defensor.

> Proyecto académico. No es un sistema oficial del Órgano Judicial de Panamá. Todos los datos de demostración son inventados.

| Agenda semanal | Panel principal |
|---|---|
| ![Agenda semanal](docs/img/agenda-escritorio.png) | ![Panel](docs/img/panel.png) |

| Inicio de sesión | Agenda en el celular | Menú en el celular |
|---|---|---|
| ![Login](docs/img/login.png) | ![Agenda móvil](docs/img/agenda-movil.png) | ![Menú móvil](docs/img/menu-movil.png) |

*(Capturas con datos de ejemplo.)*

## Qué hace
- **Agenda semanal** con 39 tipos de audiencia del SPA, duración y quién preside cada una.
- **Validación automática** de choques de sala, juez, auxiliar, fiscal y defensor, además de reglas del proceso (competencia del juez, cantidad de jueces, imparcialidad, intérprete, sala de jurados, causa cerrada, fechas pasadas).
- **Asignación sugerida**: propone sala, juez y auxiliares libres.
- Gestión de **causas, jueces y tribunales, auxiliares, salas, participantes, notificaciones y reportes**.
- **Roles**: Administrador, Coordinador, Juez, Auxiliar, Fiscal y Defensor, cada uno con sus permisos (los jueces, auxiliares, fiscales y defensores solo ven «Mi agenda»).
- **Seguridad**: sesión con CSRF, contraseñas con BCrypt, bloqueo tras 5 intentos fallidos y bitácora de acciones.
- **Adaptable**: funciona en celular, tableta y computadora, y se puede añadir a la pantalla de inicio.
- Más de 300 personas, 25 salas, 67 causas y ~690 audiencias de **datos de demostración** que se cargan solos en una base vacía.

## Tecnologías
| Parte | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation |
| Base de datos | MySQL (base `OPADATABASE`) |
| Frontend | HTML, CSS y JavaScript sin frameworks (`src/main/resources/static/Frontend/Login/`) |
| Construcción | Gradle (incluye `gradlew`, no hace falta instalarlo) |
| Despliegue | Dockerfile + docker-compose (MySQL + app + HTTPS con Caddy) |

## Cómo descargarlo
**Opción A: con Git**
```bash
git clone https://github.com/josejaen4334-bot/SystemOPA.git
cd SystemOPA
```
**Opción B: sin Git**: en esta página pulsa el botón verde **Code → Download ZIP**, descomprímelo en una carpeta y entra en ella (la que contiene `build.gradle`).

## Qué necesitas instalado
1. **JDK 21** (por ejemplo Temurin 21).
2. **MySQL 8** corriendo en tu computadora (puerto 3306).
3. Opcional: **IntelliJ IDEA** para abrir el proyecto. Con la terminal basta.

## Cómo ejecutarlo
1. **Crea la base de datos** (una sola vez), en MySQL Workbench o en la consola de MySQL:
   ```sql
   CREATE DATABASE IF NOT EXISTS OPADATABASE;
   ```
   Las tablas las crea la aplicación sola al arrancar.
2. **Arranca la aplicación** desde la carpeta del proyecto, indicando la clave de tu MySQL:
   - Windows: doble clic en `iniciar.bat` (te pide la clave de MySQL).
   - Linux / Mac: `./iniciar.sh`
   - Manual: define la variable `DB_PASSWORD` y ejecuta `./gradlew bootRun` (en Windows, `gradlew.bat bootRun`).
   - En IntelliJ: abre la carpeta `SystemOPA`, añade `DB_PASSWORD=tu_clave` en *Run → Edit Configurations → Environment variables* y ejecuta `SystemOpaApplication`.
3. **Abre** http://localhost:8080 en el navegador.

La primera vez, los datos de demostración se cargan automáticamente (solo si la base está vacía).

### Cuentas de demostración
| Rol | Cédula | Clave |
|---|---|---|
| Administrador | `1-234-567` | `Patricia2024!` |
| Administrador | `3-567-890` | `Roberto2024!` |
| Coordinadora | `8-444-111` | `Opa2026!demo` |
| Jueces, auxiliares, fiscales y defensores demo | ver la pantalla «Participantes» | `Opa2026!demo` |

Son claves de prueba. **No las uses en un servidor público.**

## Variables de entorno
| Variable | Para qué sirve | Por defecto |
|---|---|---|
| `DB_PASSWORD` | Clave de MySQL | vacía |
| `DB_USER` | Usuario de MySQL | `root` |
| `DB_URL` | Dirección de la base | `jdbc:mysql://localhost:3306/OPADATABASE` |
| `SEED_DEMO_USERS` | Cargar datos de demostración | `true` |
| `COOKIE_SECURE` | Cookie solo por HTTPS (poner `true` en producción) | `false` |
| `ADMIN_CEDULA`, `ADMIN_PASSWORD` | Crear el primer administrador en producción | vacías |

## Usarlo desde el celular
- **Misma red Wi-Fi**: con la aplicación corriendo en tu computadora, averigua su IP (`ipconfig` en Windows) y abre `http://TU-IP:8080` en el celular.
- **Fuera de casa**: necesita estar alojado en un servidor con HTTPS. Mira `docs/DESPLIEGUE-AZURE.md`, `docs/DESPLIEGUE-ORACLE.md` y el `docker-compose.yml`.

## Estructura del proyecto
```
SystemOPA/
├── src/main/java/.../systemopa/
│   ├── Controller/   API REST (audiencias, causas, salas, personal, login...)
│   ├── Service/      lógica de negocio y ValidadorAgenda (anti-choques)
│   ├── Repository/   acceso a datos (Spring Data JPA)
│   ├── Model/        entidades (Audiencia, Causa, Sala, Personal...)
│   ├── DTO/          objetos de petición y respuesta
│   ├── Security/     login, bloqueo por intentos, CSRF
│   ├── Config/       seguridad, datos de demostración, administrador inicial
│   ├── Catalogo/     tipos de audiencia, jueces, auxiliares, feriados
│   └── Exception/    manejo de errores
├── src/main/resources/static/Frontend/Login/   páginas web (HTML/CSS/JS)
├── src/test/         pruebas (validador, datos demo, login)
├── sql/              scripts de MySQL
├── docs/             API, despliegue y revisión de código
├── Dockerfile · docker-compose.yml · Caddyfile
└── iniciar.bat / iniciar.sh
```

## Pruebas
```bash
./gradlew test
```
Incluyen 28 pruebas del validador anti-choques.

## Documentación
- [`LEEME.md`](LEEME.md): guía completa en español (roles, producción, celular, nube).
- [`docs/API.md`](docs/API.md): todos los endpoints.
- [`docs/REVISION.md`](docs/REVISION.md): revisión de código, hallazgos y mejoras pendientes.
- [`docs/DESPLIEGUE-AZURE.md`](docs/DESPLIEGUE-AZURE.md) y [`docs/DESPLIEGUE-ORACLE.md`](docs/DESPLIEGUE-ORACLE.md): publicarlo en la nube.

## Base legal
Basado en el Código Procesal Penal de Panamá (Ley 63 de 2008) y en el modelo de gestión de oficinas judiciales del Órgano Judicial.

## Autor
José Jaén · Universidad Tecnológica de Panamá · Lic. en Desarrollo y Gestión de Software.
