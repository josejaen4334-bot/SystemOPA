# SystemOPA — Contrato de la API

Todas las rutas son del mismo origen que las páginas (`/api/...`), usan sesión por cookie (`JSESSIONID`) y,
en `POST`/`PUT`/`DELETE`, el encabezado `X-XSRF-TOKEN` (valor de la cookie `XSRF-TOKEN`). El JavaScript
común (`comun.js → api()`) ya lo hace todo. Fechas `AAAA-MM-DD`, horas `HH:mm` (el servidor puede devolver `HH:mm:ss`).

Errores: `{ "mensaje": "texto para mostrar" }` con el código HTTP correspondiente (400, 401, 403, 404, 409, 429).
Los errores de agenda añaden `errores`, `advertencias` y `bloqueante` (ver más abajo).

## 1. Roles y permisos

| Rol (`rolSistema`) | Quién es | Qué puede hacer |
|---|---|---|
| `ADMINISTRADOR` | Administración del sistema | Todo, incluida la gestión de personal y cuentas (`/api/personal`, `/api/bitacora`) |
| `COORDINADOR` | Director / Coordinador de la Oficina Judicial | Agenda, causas, salas, notificaciones, directorio, reportes. No ve datos de planilla |
| `JUEZ`, `AUXILIAR`, `FISCAL`, `DEFENSOR` | Participantes | Solo `mi-agenda` (sus propias audiencias), guía, catálogos y su contraseña |

| Ruta | Quién |
|---|---|
| `POST /api/login`, `/` y recursos de `login.html` | Público |
| `GET /api/me`, `POST /api/logout`, `PUT /api/cuenta/password`, `GET /api/catalogos`, `GET /api/salas`, `GET /api/mi-agenda` | Cualquier usuario con sesión |
| `/api/causas/**`, `/api/audiencias/**`, `/api/notificaciones/**`, `/api/directorio`, `POST/PUT/DELETE /api/salas/**` | `ADMINISTRADOR`, `COORDINADOR` |
| `/api/personal/**`, `/api/bitacora` | `ADMINISTRADOR` |

Páginas (carpeta `Frontend/Login/`): `panel`, `administradores` (agenda), `causas`, `jueces`, `auxiliares`, `salas`,
`notificaciones`, `reportes` → gestión · `participantes` → solo `ADMINISTRADOR` · `mi-agenda` → participantes ·
`guia`, `configuracion` → todos. Si una persona abre una página que no le corresponde, el servidor la manda a su inicio.

## 2. Sesión

`POST /api/login` `{cedula, password}` → `200 PerfilResponse` · `400` faltan datos · `401` credenciales · `429` bloqueo (5 intentos, 15 min).

`GET /api/me` → `PerfilResponse`:
```json
{ "cedula": "8-123-456", "nombre": "María Rodríguez", "cargo": "Jueza de Garantías", "rol": "JUEZ",
  "tipo": "JUEZ_GARANTIAS", "distritoJudicial": "PRIMERO", "debeCambiarClave": false }
```
`tipo` es el código de `tipoJuez` (si es JUEZ) o de `tipoAuxiliar` (si es AUXILIAR); si no, `null`.
Si `debeCambiarClave` es `true` (clave temporal) el menú obliga a ir a `configuracion.html?cambiarClave=1`.

`PUT /api/cuenta/password` `{actual, nueva}` → `204` (y `debeCambiarClave` pasa a `false`).

## 3. Catálogos — `GET /api/catalogos`

Un solo objeto con todo lo que el SPA define (se guarda en código; la base solo guarda los códigos):

```json
{
  "roles": [{"codigo":"COORDINADOR","nombre":"Coordinador de audiencias"}],
  "distritos": [{"codigo":"PRIMERO","nombre":"Primer Distrito Judicial","provincias":["Panamá","..."],"implementacion":"2016-09-02"}],
  "tiposJuez": [{"codigo":"JUEZ_GARANTIAS","nombre":"Juez de Garantías","descripcion":"...","competencia":["..."],
                 "integrantes":1,"colegiado":false,"fundamento":"Código Procesal Penal, art. 44"}],
  "tiposAuxiliar": [{"codigo":"AUXILIAR_SALA","nombre":"Auxiliar de Sala","cargoOficial":"Auxiliar de Oficina Judicial — Sección de Salas",
                     "seccion":"Unidad de Trámite","descripcion":"...","funciones":["..."],"asignableAudiencia":true,
                     "requeridoEnAudiencia":true,"fuente":"Modelo de gestión de oficinas judiciales"}],
  "etapas": [{"codigo":"INVESTIGACION","nombre":"Investigación","descripcion":"..."}],
  "tiposAudiencia": [{"codigo":"FORMULACION_IMPUTACION","nombre":"Audiencia de formulación de imputación","etapa":"INVESTIGACION",
                      "descripcion":"...","tiposJuez":["JUEZ_GARANTIAS"],"juecesRequeridos":1,"duracionMin":45,
                      "plazoMaxDias":8,"anticipacionMinDias":null,"urgente":false,"requiereFiscal":true,
                      "requiereDefensor":true,"requiereSalaJurados":false,"fundamento":"..."}],
  "estadosAudiencia": [{"codigo":"PENDIENTE","nombre":"Pendiente","bloquea":true}],
  "motivosSuspension": [{"codigo":"INASISTENCIA_FISCAL","nombre":"Inasistencia del fiscal"}],
  "tiposSala": [{"codigo":"SALA_AUDIENCIA","nombre":"Sala de audiencias"}],
  "estadosCausa": [{"codigo":"ACTIVA","nombre":"Activa"}],
  "estadosLaborales": [{"codigo":"ACTIVO","nombre":"Activo"}],
  "horario": {"inicio":"08:00","fin":"17:00"},
  "fuentes": [{"titulo":"Código Procesal Penal (Ley 63 de 2008)","url":"https://..."}]
}
```
Códigos fijos:
- `roles`: ADMINISTRADOR, COORDINADOR, JUEZ, AUXILIAR, FISCAL, DEFENSOR
- `distritos`: PRIMERO, SEGUNDO, TERCERO, CUARTO
- `tiposJuez`: JUEZ_GARANTIAS, TRIBUNAL_JUICIO, JUEZ_CUMPLIMIENTO, JUEZ_MUNICIPAL, JUEZ_COMARCAL, MAGISTRADO_APELACIONES, MAGISTRADO_SALA_PENAL, MAGISTRADO_PLENO
- `tiposAuxiliar`: DIRECTOR_OFICINA_JUDICIAL, COORDINADOR_TRAMITE, AUXILIAR_SALA, AUXILIAR_CAUSAS, AYUDANTE_SALA, TECNICO_AUDIO_VIDEO, AGENTE_SEGURIDAD, NOTIFICADOR_CCJ, AUXILIAR_ATENCION_PUBLICO, AUXILIAR_TESTIGOS_PERITOS, AUXILIAR_RECURSOS, AUXILIAR_CUMPLIMIENTO, PSICOLOGO, TRABAJADOR_SOCIAL, INTERPRETE, AUXILIAR_GESTION_ADMINISTRATIVA, OFICIAL_MAYOR_ESCRIBIENTE
- `etapas`: INVESTIGACION, INTERMEDIA, JUICIO, RECURSOS, CUMPLIMIENTO
- `estadosAudiencia`: PENDIENTE, CONFIRMADA, REALIZADA (estas tres `bloquea: true`), SUSPENDIDA, CANCELADA (`bloquea: false`)
- `tiposSala`: SALA_AUDIENCIA, SALA_JUICIO_ORAL, SALA_JURADOS
- `estadosCausa`: ACTIVA, EN_ESPERA, CERRADA
- `estadosLaborales`: ACTIVO, LICENCIA, SUSPENDIDO, JUBILADO, INACTIVO (solo ACTIVO inicia sesión y se puede asignar a audiencias)

## 4. Personal — solo ADMINISTRADOR

`GET /api/personal`, `GET /api/personal/{cedula}`, `POST /api/personal`, `PUT /api/personal/{cedula}` (reemplaza el registro completo).
Es la entidad `Personal` con todos sus campos (identificación, contacto, laborales, planilla, seguridad, auditoría) **más**:

| Campo nuevo | Tipo | Regla |
|---|---|---|
| `distritoJudicial` | código de distrito | opcional |
| `tipoJuez` | código | obligatorio si `rolSistema = JUEZ`; se borra si es otro rol |
| `tipoAuxiliar` | código | obligatorio si `rolSistema = AUXILIAR`; se borra si es otro rol |
| `idiomas` | texto | opcional (intérpretes: "Inglés, Ngäbere, Lengua de señas") |

`rolSistema` ∈ ADMINISTRADOR, COORDINADOR, JUEZ, AUXILIAR, FISCAL, DEFENSOR. `sedeRegional` queda como texto libre ("Sede / edificio");
el distrito oficial es `distritoJudicial`. Errores: 400 (campo inválido, con mensaje), 409 (cédula repetida).

Cuentas de acceso:
- `GET /api/personal/cuentas` → `["8-123-456", "..."]` cédulas que ya tienen cuenta.
- `POST /api/personal/{cedula}/cuenta` `{ "password": "opcional" }` → `200 { "cedula", "creada": true|false, "passwordTemporal": "..." }`.
  Crea la cuenta o restablece la clave. Si no se manda `password` el servidor genera una de 12 caracteres. La cuenta queda con
  `debeCambiarClave = true`. La clave temporal solo se devuelve en esta respuesta. 400 si la persona no está ACTIVA o la clave es débil (< 8).

## 5. Directorio — ADMINISTRADOR y COORDINADOR

`GET /api/directorio?rol=&tipo=&distrito=&activos=true` → lista sin datos sensibles (sin planilla ni contacto personal):
```json
[{ "cedula":"8-123-456", "nombre":"María Elena Rodríguez Pérez", "cargo":"Jueza de Garantías", "rol":"JUEZ",
   "tipoJuez":"JUEZ_GARANTIAS", "tipoAuxiliar":null, "despacho":"Juzgado de Garantías 1", "distritoJudicial":"PRIMERO",
   "idiomas":null, "estadoLaboral":"ACTIVO" }]
```
`tipo` filtra por `tipoJuez` o `tipoAuxiliar`. `activos` por omisión es `true`.

## 6. Salas

`GET /api/salas?activas=true` (cualquier sesión) · `POST`, `PUT /api/salas/{id}`, `DELETE /api/salas/{id}` (gestión; 409 si tiene audiencias).
```json
{ "id": 1, "codigo": "SA-101", "nombre": "Sala de Audiencias 101", "sede": "Edificio SPA, Ancón", "distritoJudicial": "PRIMERO",
  "tipo": "SALA_AUDIENCIA", "capacidad": 40, "videoconferencia": true, "activa": true }
```
`codigo` es único (409 si se repite). Validaciones: código y nombre obligatorios, `tipo` del catálogo, capacidad 1–500.

## 7. Causas — gestión

`GET /api/causas`, `POST`, `PUT /api/causas/{id}`, `DELETE /api/causas/{id}` (409 si tiene audiencias).
```json
{ "id": 7, "numero": "2026-0012345", "titulo": "Ministerio Público vs. Herrera Sandoval, J.", "materia": "Penal",
  "delito": "Homicidio doloso", "etapa": "INTERMEDIA", "distritoJudicial": "PRIMERO",
  "imputado": "José Herrera Sandoval", "victima": "N. N.", "imputadoDetenido": true,
  "fiscalCedula": "4-789-012", "defensorCedula": "9-456-789", "estado": "ACTIVA" }
```
`numero` único y no cambia al editar. Obligatorios: `numero`, `titulo`, `estado`. `etapa` ∈ etapas (por omisión INVESTIGACION); `materia` por omisión "Penal".
`fiscalCedula` y `defensorCedula`, si vienen, deben ser de una persona con rol FISCAL / DEFENSOR (400 si no).

## 8. Audiencias — gestión

### 8.1 Forma de una audiencia (respuesta)
```json
{
  "id": 31, "causa": "2026-0012345", "causaTitulo": "Ministerio Público vs. Herrera Sandoval, J.",
  "tipo": "FORMULACION_ACUSACION", "tipoNombre": "Audiencia de formulación de acusación", "etapa": "INTERMEDIA",
  "titulo": "Audiencia de formulación de acusación",
  "fecha": "2026-12-21", "hora": "09:00", "duracion": 90, "fin": "10:30",
  "estado": "CONFIRMADA", "motivoSuspension": null, "observaciones": null, "fechaSolicitud": "2026-12-10",
  "salaId": 1, "sala": "SA-101", "salaNombre": "Sala de Audiencias 101",
  "juez": "María Rodríguez",
  "jueces": [{ "cedula":"8-123-456", "nombre":"María Elena Rodríguez Pérez", "tipoJuez":"JUEZ_GARANTIAS", "funcion":"JUEZ_PRESIDENTE" }],
  "auxiliares": [{ "cedula":"1-234-567", "nombre":"Patricia Jiménez", "tipoAuxiliar":"AUXILIAR_SALA" }],
  "fiscal":   { "cedula":"4-789-012", "nombre":"Carlos Gómez" },
  "defensor": { "cedula":"9-456-789", "nombre":"Ana Martínez" },
  "requiereInterprete": false,
  "conflicto": null
}
```
- `juez` y `sala` son textos listos para mostrar (juez presidente; código de sala). `jueces[0]` es el juez único o el presidente; `funcion` ∈ JUEZ_PRESIDENTE, JUEZ_INTEGRANTE.
- `conflicto`: `null` o un texto explicando el choque (la interfaz marca la audiencia en rojo). Con las reglas actuales ya no se pueden
  guardar choques, pero puede aparecer si después se cambia algo (p. ej. se reasigna una sala).

### 8.2 Endpoints
| Método y ruta | Descripción |
|---|---|
| `GET /api/audiencias?desde=&hasta=&persona=&sala=&causa=` | Lista (todos los filtros opcionales; `persona` = cédula de juez, auxiliar, fiscal o defensor). Orden: fecha y hora |
| `POST /api/audiencias` | Agenda. Cuerpo = AudienciaRequest. `201` + audiencia |
| `PUT /api/audiencias/{id}` | Modifica (misma validación excluyéndose a sí misma). `200` + audiencia |
| `PUT /api/audiencias/{id}/estado` | `{ "estado", "motivo", "observaciones" }`. `motivo` (código de `motivosSuspension`) obligatorio para SUSPENDIDA y CANCELADA. `200` + audiencia |
| `DELETE /api/audiencias/{id}` | `204`. Solo PENDIENTE o CANCELADA (409 si ya fue CONFIRMADA o REALIZADA) |
| `POST /api/audiencias/validar?excluir={id}` | Misma entrada que POST (`excluir` = id de la audiencia que se está editando, para que no choque consigo misma). Solo valida: `200 { "valido", "errores": [...], "advertencias": [...] }` (no guarda) |
| `POST /api/audiencias/disponibilidad` | Quién y qué está libre en ese horario (ver 8.4) |
| `POST /api/audiencias/sugerir` | Propone juez(es), sala y auxiliar de Sala con carga equilibrada (ver 8.5) |
| `GET /api/mi-agenda?desde=&hasta=` | Cualquier sesión: audiencias donde la persona figura (juez, auxiliar, fiscal o defensor). Por omisión de hace 7 días a 90 días adelante |

### 8.3 AudienciaRequest
```json
{ "causa": "2026-0012345", "tipo": "FORMULACION_ACUSACION", "titulo": "(opcional; por omisión el nombre del tipo)",
  "fecha": "2026-12-21", "hora": "09:00", "duracion": 90,
  "salaId": 1, "juezCedulas": ["8-123-456"], "auxiliarCedulas": ["1-234-567"],
  "fiscalCedula": "4-789-012", "defensorCedula": "9-456-789",
  "requiereInterprete": false, "estado": "PENDIENTE", "fechaSolicitud": "2026-12-10", "observaciones": "" }
```
- Obligatorios: `causa`, `tipo`, `fecha`, `hora`, `salaId`, `juezCedulas` (≥ 1), `auxiliarCedulas` (≥ 1). `duracion` por omisión la del tipo (10–600 min).
- `estado` ∈ PENDIENTE, CONFIRMADA (por omisión PENDIENTE). `fiscalCedula`/`defensorCedula` por omisión los de la causa.
- `fechaSolicitud` por omisión hoy (se usa para el plazo legal). El primer juez de `juezCedulas` es el juez único o presidente.
- Campos mal formados (fecha ilegible, causa vacía…) → `400 { mensaje }`. Las reglas de negocio de abajo → `409`.

**Respuesta `409` de POST/PUT** (y cuerpo de `200` en `/validar`):
```json
{ "mensaje": "El juez Luis Castillo ya tiene la audiencia 2026-0011111 de 09:30 a 10:15.",
  "bloqueante": true,
  "errores":       [{ "codigo":"JUEZ_OCUPADO", "nivel":"ERROR", "campo":"juezCedulas", "mensaje":"...", "audienciaId": 12 }],
  "advertencias":  [{ "codigo":"FUERA_DE_HORARIO", "nivel":"ADVERTENCIA", "campo":"hora", "mensaje":"..." }] }
```
- `bloqueante: true` → hay al menos un ERROR: **no se puede guardar** y no existe `forzar`.
- `bloqueante: false` → solo ADVERTENCIAS: la interfaz pregunta y reenvía la misma petición con `?confirmar=true` para guardar.
- `campo` ∈ causa, tipo, fecha, hora, duracion, salaId, juezCedulas, auxiliarCedulas, fiscalCedula, defensorCedula (o `null`).

### 8.4 Reglas de validación (códigos)
Errores (impiden guardar):

| Código | Regla |
|---|---|
| `SALA_OCUPADA` | La sala ya tiene otra audiencia que se cruza en fecha y hora |
| `JUEZ_OCUPADO` | Algún juez asignado ya está en otra audiencia a esa hora |
| `AUXILIAR_OCUPADO` | Algún auxiliar asignado ya está en otra audiencia a esa hora |
| `FISCAL_OCUPADO`, `DEFENSOR_OCUPADO` | El fiscal o el defensor ya está en otra audiencia a esa hora |
| `JUEZ_NO_COMPETENTE` | El tipo de juez no es competente para ese tipo de audiencia (p. ej. un Juez de Cumplimiento en un juicio oral) |
| `JUECES_INSUFICIENTES` | Faltan o sobran jueces (el Tribunal de Juicio y el de Apelaciones son colegiados de 3) |
| `JUEZ_DUPLICADO` | La misma persona repetida en la lista de jueces |
| `AUXILIAR_SALA_REQUERIDO` | Toda audiencia necesita al menos un Auxiliar de Sala (graba y levanta el control) |
| `INTERPRETE_REQUERIDO` | Se marcó `requiereInterprete` y no hay intérprete asignado |
| `AUXILIAR_NO_ASIGNABLE` | El auxiliar es de un cargo que no asiste a audiencias (Director, Notificador, Atención al Público…) |
| `ROL_INCORRECTO` | La persona no tiene el rol esperado (juez, auxiliar, fiscal, defensor) |
| `PERSONAL_NO_ACTIVO` | Persona jubilada, suspendida, con licencia o inexistente |
| `IMPARCIALIDAD` | Un juez que ya conoció la causa en otra etapa no puede presidir la audiencia de acusación ni integrar el tribunal de juicio |
| `SALA_INACTIVA`, `SALA_NO_APTA` | Sala inexistente/inactiva, o juicio con jurado fuera de una sala de jurados |
| `CAUSA_INEXISTENTE`, `CAUSA_CERRADA` | No se agendan audiencias de causas inexistentes o cerradas |
| `FECHA_PASADA` | La fecha y hora ya pasaron (solo al crear o al cambiar fecha/hora) |
| `DURACION_INVALIDA` | Duración fuera de 10–600 minutos |
| `TIPO_INVALIDO` | Tipo de audiencia inexistente |
| `ESTADO_INVALIDO` | Cambio de estado no permitido (p. ej. de CANCELADA a otro) |

Advertencias (se pueden guardar con confirmación):

| Código | Regla |
|---|---|
| `FUERA_DE_HORARIO` | Fin de semana u hora fuera de 08:00–17:00 (los tipos `urgente` quedan exentos: turno de disponibilidad) |
| `DIA_FERIADO` | Feriado nacional (fijos, Carnaval y Viernes Santo); exentos los urgentes |
| `PLAZO_LEGAL_EXCEDIDO` | Se pasa del plazo que el Código y el Modelo de gestión dan para ese tipo (contado desde `fechaSolicitud`) |
| `ANTICIPACION_INSUFICIENTE` | Menos días de aviso de los recomendados (p. ej. incumplimiento de condiciones: 1 semana) |
| `SIN_FISCAL`, `SIN_DEFENSOR` | El tipo de audiencia requiere fiscal/defensor y no hay asignado |
| `SIN_SEGURIDAD` | Causa con imputado detenido y sin agente de seguridad asignado |
| `DISTRITO_DISTINTO` | Sala, causa o personal de distinto distrito judicial |
| `DURACION_ATIPICA` | La duración se aleja mucho de la sugerida para el tipo |

### 8.5 Disponibilidad y asignación automática
`POST /api/audiencias/disponibilidad` con `{ "fecha", "hora", "duracion", "tipo", "distritoJudicial": "opcional", "excluirAudienciaId": null }`:
```json
{ "salas":      [{ "id":1, "codigo":"SA-101", "nombre":"...", "tipo":"SALA_AUDIENCIA", "distritoJudicial":"PRIMERO", "libre":true, "ocupadaCon":null }],
  "jueces":     [{ "cedula":"8-123-456", "nombre":"María Rodríguez", "tipoJuez":"JUEZ_GARANTIAS", "distritoJudicial":"PRIMERO",
                   "competente":true, "libre":true, "carga":3, "ocupadoCon":null }],
  "auxiliares": [{ "cedula":"1-234-567", "nombre":"Patricia Jiménez", "tipoAuxiliar":"AUXILIAR_SALA", "distritoJudicial":"PRIMERO",
                   "libre":true, "carga":5, "ocupadoCon":null }],
  "fiscales":   [{ "cedula":"4-789-012", "nombre":"Carlos Gómez", "distritoJudicial":"PRIMERO", "libre":true, "carga":2, "ocupadoCon":null }],
  "defensores": [{ "cedula":"9-456-789", "nombre":"Ana Martínez", "distritoJudicial":"PRIMERO", "libre":false, "carga":4, "ocupadoCon":"2026-0011111 (09:30)" }] }
```
`carga` = audiencias que ya tiene esa semana. Solo incluye personal ACTIVO; los jueces llevan `competente` según el `tipo` de audiencia
(si no se manda `tipo`, `competente` es `true`); los auxiliares son solo los asignables (Auxiliar de Sala, Auxiliar de Causas, Ayudante de Sala, Agente de Seguridad,
Auxiliar de Testigos y Peritos, Oficial Mayor, Escribiente, Técnico de Audio y Video, Intérprete; el resto del personal de la
Oficina Judicial —Director, Coordinador, Notificadores, Atención al Público, Cumplimiento, Acciones y Recursos, Gestión
Administrativa— no se asigna a audiencias). `ocupadoCon` explica el choque. El campo opcional `causa` se
acepta en la entrada; en `/sugerir`, si no se indica `distritoJudicial`, se toma el de esa causa.

`POST /api/audiencias/sugerir` (misma entrada) → `200`:
```json
{ "salaId": 1, "juezCedulas": ["8-123-456"], "auxiliarCedulas": ["1-234-567"],
  "fiscalCedula": null, "defensorCedula": null, "notas": ["Se eligió al juez con menos audiencias esta semana."] }
```
Imita el reparto "equitativo y aleatorio" del Modelo de gestión: entre los competentes que están libres, el de menor carga; si hay empate, al azar.
`409 { mensaje }` si no hay con quién (p. ej. "No hay jueces competentes libres a esa hora"). `fiscalCedula`/`defensorCedula` salen de la causa si se manda `causa`.

## 9. Notificaciones — gestión
Sin cambios: `GET /api/notificaciones`, `POST`, `PUT /{id}/leida`, `PUT /leidas`, `DELETE /{id}`. El servidor crea un aviso al agendar,
modificar, confirmar, suspender o cancelar una audiencia.

## 10. Bitácora — ADMINISTRADOR
`GET /api/bitacora?limite=200` → `[{ "id", "fechaHora", "usuario", "accion", "entidad", "referencia", "detalle" }]` (más recientes primero).
Registra altas, cambios y bajas de personal, cuentas, causas, salas y audiencias, e inicios de sesión.
