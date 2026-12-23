# Revisión de código — SystemOPA

## Mapa
Agenda de audiencias del Sistema Penal Acusatorio (Panamá). Spring Boot 4 / Java 21 / Gradle, JPA + MySQL, Spring Security (sesión + CSRF), frontend estático (HTML/CSS/JS sin frameworks) en `static/Frontend/Login/`. Capas: `Controller → Service → Repository → Model`, reglas anti-choques en `Service/ValidadorAgenda` (Java puro, con 28 pruebas).

## Qué se verificó
- Sintaxis de todos los `.java` y `.js`; `ValidadorAgendaTest` 28/28 y `DemoDatosTest` (334 personas, 25 salas, 67 causas, 688 audiencias) pasan.
- Frontend probado con API simulada en 390, 820 y 1366 px: sin errores JS ni desbordes horizontales.
- **No se pudo** compilar con Gradle ni arrancar Spring/MySQL en este entorno (sin acceso a Maven Central). Primer arranque real = tuyo; si algo falla, pásame el log.

## Hallazgos

### Posibles bugs (corregidos)
- `Audiencia.participantes` se cargaba con N+1 consultas al listar → `@BatchSize(200)`.
- `AudienciaService.detectarConflictos` comparaba cada audiencia contra todas las existentes → ahora agrupa por día.

### Casos borde
- `LoginAttemptService` crecía sin límite con cédulas inventadas → se poda al pasar de 5000 entradas (corregido).
- Los bloqueos son en memoria: se pierden al reiniciar y no se comparten entre instancias.

### Mantenibilidad
- El bloqueo de agenda (`ReentrantLock`) solo protege con **una** instancia de la app. Con varias réplicas haría falta bloqueo en BD.
- `ddl-auto=update` en producción: sin migraciones (Flyway/Liquibase) los cambios de esquema son frágiles.
- `/api/audiencias` devuelve todo (`findAll`) y lo usan panel y reportes; con muchos años de datos habrá que paginar/filtrar por fechas.

### Seguridad
- Bloqueo por cédula: un tercero puede bloquear a otro usuario fallando 5 veces (DoS dirigido). Mitigación futura: limitar también por IP.
- El login no gasta BCrypt con cédulas inexistentes (diferencia de tiempo que permite enumerar usuarios).
- Sin cabecera `Content-Security-Policy` (no se añadió porque no se pudo probar sin romper el login).
- Se quitó el acceso público a `administradores.css/js` (el login no los usa). CSRF, BCrypt, cookies seguras en `prod` y escape de HTML en el frontend: revisados, sin hallazgos.

### Otros riesgos
- El escudo y textos "oficiales" podrían confundirse con un sistema real si se publica: el login ahora dice que es un **proyecto académico, no oficial**.
- Healthcheck de `docker-compose` con contraseñas de BD con caracteres especiales puede fallar: usa contraseñas alfanuméricas.

## Interfaz (mejoras aplicadas)
- Paleta navy + dorado tomada del escudo, títulos serif, foco dorado, sombras suaves.
- Logo circular con aro dorado en menú, login (escritorio y móvil) y favicon en todas las páginas.
- Textos neutrales ("Agenda SPA") y aviso de proyecto académico.
- Adaptable: móvil (menú ☰, tarjetas), tableta, pantallas grandes, horizontal, notch (safe-area), menos movimiento e impresión.
