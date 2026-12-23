// Funciones compartidas: sesión, menú por rol, llamadas a la API, cierre de sesión y utilidades.
const $ = id => document.getElementById(id);
const irAlLogin = () => window.location.replace("login.html");

// ── Roles del sistema ───────────────────────────────────────────
// ADMINISTRADOR: todo, incluida la gestión de personal y cuentas.
// COORDINADOR: coordinador de la oficina judicial; agenda audiencias, causas y salas.
// JUEZ, AUXILIAR, FISCAL, DEFENSOR: consultan su propia agenda.
const ROLES_GESTION = ["ADMINISTRADOR", "COORDINADOR"];
const ROLES_OPERATIVOS = ["JUEZ", "AUXILIAR", "FISCAL", "DEFENSOR"];
const TODOS_LOS_ROLES = [...ROLES_GESTION, ...ROLES_OPERATIVOS];
const ROL_TEXTO = {
    ADMINISTRADOR: "Administrador", COORDINADOR: "Coordinador de audiencias", JUEZ: "Juez",
    AUXILIAR: "Auxiliar judicial", FISCAL: "Fiscal", DEFENSOR: "Defensor"
};
const esGestion = perfil => !!perfil && ROLES_GESTION.includes(perfil.rol);
const paginaInicio = perfil => (esGestion(perfil) ? "panel.html" : "mi-agenda.html");

function getCookie(name) {
    const match = document.cookie.match(new RegExp("(?:^|; )" + name + "=([^;]*)"));
    return match ? decodeURIComponent(match[1]) : "";
}

// Todas las llamadas pasan por aquí (sesión + token CSRF + mensajes de error).
// Si el servidor responde con error, el Error lleva .status y .datos (el JSON completo,
// por ejemplo { mensaje, errores: [...], advertencias: [...], bloqueante }).
async function api(url, method = "GET", body) {
    const headers = {};
    if (method !== "GET") headers["X-XSRF-TOKEN"] = getCookie("XSRF-TOKEN");
    if (body) headers["Content-Type"] = "application/json";

    let res;
    try {
        res = await fetch(url, { method, headers, credentials: "same-origin", body: body && JSON.stringify(body) });
    } catch (e) {
        throw new Error("No hay conexión con el servidor.");
    }
    if (res.status === 401) {
        irAlLogin();
        throw new Error("La sesión expiró.");
    }
    const texto = await res.text();
    let datos = null;
    try { datos = texto ? JSON.parse(texto) : null; } catch (e) { /* respuesta sin JSON */ }
    if (!res.ok) {
        const porDefecto = res.status === 403
            ? "No tiene permiso para realizar esta acción."
            : "No se pudo completar la acción (error " + res.status + ").";
        const error = new Error((datos && datos.mensaje) || porDefecto);
        error.status = res.status;
        error.datos = datos;
        throw error;
    }
    return datos;
}

// Evita que un texto escrito por un usuario se interprete como HTML
function esc(valor) {
    return String(valor ?? "").replace(/[&<>"']/g, c =>
        ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

const iniciales = nombre => String(nombre).split(/\s+/).filter(Boolean).slice(0, 2).map(p => p[0].toUpperCase()).join("");
const bonito = v => String(v || "").replace(/_/g, " ").toLowerCase().replace(/^./, c => c.toUpperCase());

// Fechas en hora local con formato AAAA-MM-DD
const isoFecha = d => [d.getFullYear(), d.getMonth() + 1, d.getDate()].map(n => String(n).padStart(2, "0")).join("-");
const aFecha = texto => new Date(texto + "T00:00:00");
const sumarDias = (d, n) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n);
const lunesDe = d => sumarDias(d, -((d.getDay() + 6) % 7));
const fechaLarga = texto => aFecha(texto).toLocaleDateString("es-PA", { weekday: "long", day: "numeric", month: "long" });
const hora = texto => String(texto || "").slice(0, 5);

function toast(mensaje, esError) {
    const caja = $("toast");
    caja.textContent = mensaje;
    caja.classList.toggle("error", !!esError);
    caja.hidden = false;
    clearTimeout(toast.reloj);
    toast.reloj = setTimeout(() => (caja.hidden = true), 4000);
}
const mostrarError = e => toast(e.message, true);

// Preferencias guardadas en el navegador
const PREFS_BASE = { duracion: 60, sala: "", finDeSemana: false, contador: true, compacta: false };
function leerPrefs() {
    try { return { ...PREFS_BASE, ...JSON.parse(localStorage.getItem("opa.prefs")) }; }
    catch (e) { return { ...PREFS_BASE }; }
}

// Abre el formulario emergente y lo llena con los valores recibidos
function abrirFormulario(titulo, valores) {
    const form = $("form");
    form.reset();
    $("modalTitle").textContent = titulo;
    $("formError").textContent = "";
    for (const campo of form.elements) {
        if (!campo.name) continue;
        campo.disabled = false;
        if (campo.type === "checkbox") campo.checked = !!valores[campo.name];
        else if (valores[campo.name] != null) campo.value = valores[campo.name];
    }
    $("modal").showModal();
}

// Ejecuta "guardar" al enviar el formulario; si falla, muestra el motivo dentro de él
function alGuardar(guardar) {
    const form = $("form");
    form.addEventListener("submit", async e => {
        e.preventDefault();
        const boton = form.querySelector('[type="submit"]');
        const datos = {};
        for (const campo of form.elements) {
            if (campo.name) datos[campo.name] = campo.type === "checkbox" ? campo.checked : campo.value.trim();
        }
        boton.disabled = true;
        try {
            if (await guardar(datos) !== false) $("modal").close();
        } catch (error) {
            $("formError").textContent = error.message;
        } finally {
            boton.disabled = false;
        }
    });
    form.querySelector("[data-close]").addEventListener("click", () => $("modal").close());
}

// Descarga una tabla como CSV (separado por comas, compatible con Excel)
function descargarCSV(nombre, filas) {
    const celda = v => {
        let t = String(v ?? "");
        if (/^[=+\-@\t\r]/.test(t)) t = "'" + t; // evita fórmulas maliciosas en Excel
        return '"' + t.replace(/"/g, '""') + '"';
    };
    const contenido = "﻿" + filas.map(f => f.map(celda).join(",")).join("\r\n");
    const url = URL.createObjectURL(new Blob([contenido], { type: "text/csv;charset=utf-8" }));
    const enlace = document.createElement("a");
    enlace.href = url;
    enlace.download = nombre;
    enlace.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
}

// ── Catálogos y directorio (los usan todas las vistas) ──────────
// Catálogos del SPA: distritos, tipos de juez, tipos de auxiliar, tipos de audiencia, etc.
// Se piden una sola vez por página.
let _catalogos = null;
const catalogos = () => (_catalogos ??= api("/api/catalogos"));
const buscarCodigo = (lista, codigo) => (lista || []).find(x => x.codigo === codigo);
const nombreDe = (lista, codigo) => (buscarCodigo(lista, codigo) || { nombre: bonito(codigo) }).nombre;

// <option> a partir de un catálogo [{codigo, nombre}]
const opciones = (lista, seleccionado, vacio) =>
    (vacio != null ? `<option value="">${esc(vacio)}</option>` : "") +
    (lista || []).map(x => `<option value="${esc(x.codigo)}"${x.codigo === seleccionado ? " selected" : ""}>${esc(x.nombre)}</option>`).join("");

// Personas (jueces, auxiliares, fiscales, defensores) sin datos sensibles. Solo ADMINISTRADOR y COORDINADOR.
// parametros: { rol, tipo, distrito, activos } → /api/directorio?rol=JUEZ&tipo=JUEZ_GARANTIAS...
const directorio = (parametros = {}) => {
    const q = new URLSearchParams(Object.entries(parametros).filter(([, v]) => v !== "" && v != null));
    return api("/api/directorio" + (q.toString() ? "?" + q : ""));
};

// Nombres de jueces para sugerirlos en los formularios (<datalist id="judges">)
async function sugerirJueces() {
    const jueces = await directorio({ rol: "JUEZ" });
    $("judges").innerHTML = jueces.map(p => `<option value="${esc(p.nombre)}">`).join("");
}

// Nombre completo de una persona del directorio, con su cargo
const etiquetaPersona = p => p.nombre + (p.cargo ? " — " + p.cargo : "");

// Códigos de salas, jueces y auxiliares en orden alfabético para <select>
const porNombre = (a, b) => String(a.nombre).localeCompare(String(b.nombre), "es");

// ── Menú lateral ────────────────────────────────────────────────
// Se dibuja aquí para no repetirlo en cada página. Cada página trae
// <aside class="sidebar" id="sidebar" data-activa="..."></aside> con el id de su opción.
const MENU = [
    { id: "panel", href: "panel.html", icono: "⊞", texto: "Panel Principal", roles: ROLES_GESTION },
    { id: "mi-agenda", href: "mi-agenda.html", icono: "🗓️", texto: "Mi agenda", roles: ROLES_OPERATIVOS },
    { id: "agenda", href: "administradores.html", icono: "📅", texto: "Agenda Semanal", roles: ROLES_GESTION },
    { id: "causas", href: "causas.html", icono: "⚖️", texto: "Causas Activas", roles: ROLES_GESTION },
    { id: "jueces", href: "jueces.html", icono: "🧑‍⚖️", texto: "Jueces y Tribunales", roles: ROLES_GESTION },
    { id: "auxiliares", href: "auxiliares.html", icono: "🧾", texto: "Auxiliares", roles: ROLES_GESTION },
    { id: "salas", href: "salas.html", icono: "🏛️", texto: "Salas", roles: ROLES_GESTION },
    { id: "participantes", href: "participantes.html", icono: "👥", texto: "Participantes", roles: ["ADMINISTRADOR"] },
    { id: "notificaciones", href: "notificaciones.html", icono: "🔔", texto: "Notificaciones", roles: ROLES_GESTION },
    { id: "reportes", href: "reportes.html", icono: "📋", texto: "Reportes", roles: ROLES_GESTION },
    { id: "guia", href: "guia.html", icono: "📖", texto: "Guía del SPA", roles: TODOS_LOS_ROLES },
    { id: "configuracion", href: "configuracion.html", icono: "⚙️", texto: "Configuración", roles: TODOS_LOS_ROLES }
];

function dibujarMenu() {
    const barra = $("sidebar");
    if (!barra) return;
    const activa = barra.dataset.activa;
    barra.innerHTML = `
        <div class="sidebar-logo">
            <div class="sidebar-logo-icon"><img src="../../Imagenes/Logo/logoOPA.jpeg" height="36" width="36" alt="Logo"></div>
            <div>
                <div class="sidebar-logo-title">Agenda SPA</div>
                <div class="sidebar-logo-sub">Sistema Penal Acusatorio</div>
            </div>
        </div>
        <nav class="sidebar-nav">
            ${MENU.map(m => `<a class="nav-item${m.id === activa ? " active" : ""}"${m.id === activa ? ' aria-current="page"' : ""}
                href="${m.href}" data-roles="${m.roles.join(" ")}" hidden>
                <span class="nav-icon">${m.icono}</span><span class="nav-label">${esc(m.texto)}</span>
                ${m.id === "notificaciones" ? '<span class="nav-badge" id="navBadge" hidden></span>' : ""}
            </a>`).join("")}
            <button class="nav-item" id="logoutBtn" type="button">
                <span class="nav-icon">🚪</span><span class="nav-label">Cerrar sesión</span>
            </button>
        </nav>
        <div class="sidebar-status" id="sidebarStatus" hidden>
            <div class="sidebar-status-title">Estado del sistema</div>
            <div class="sidebar-status-row">
                <span class="sidebar-status-label">Anti-Choques</span>
                <span class="sidebar-status-value ok">ACTIVO</span>
            </div>
            <div class="sidebar-status-row">
                <span class="sidebar-status-label">Alertas pendientes</span>
                <span class="sidebar-status-value" id="statusConflicts">…</span>
            </div>
        </div>
        <div class="sidebar-user">
            <div class="sidebar-user-avatar" id="userAvatar">··</div>
            <div>
                <div class="sidebar-user-name" id="userName">Cargando…</div>
                <div class="sidebar-user-role" id="userRole"></div>
            </div>
        </div>`;
}

// Botón ☰ para abrir el menú en el móvil (el menú es un cajón que se desliza)
function prepararMenuMovil() {
    const barra = $("sidebar");
    const topbar = document.querySelector(".topbar");
    if (!barra || !topbar || $("menuBtn")) return;
    const boton = document.createElement("button");
    boton.type = "button";
    boton.id = "menuBtn";
    boton.className = "menu-btn";
    boton.setAttribute("aria-label", "Abrir menú");
    boton.textContent = "☰";
    topbar.prepend(boton);
    const fondo = document.createElement("div");
    fondo.className = "menu-fondo";
    document.body.appendChild(fondo);
    const alternar = abierto => {
        document.body.classList.toggle("menu-abierto", abierto);
        boton.setAttribute("aria-expanded", String(abierto));
    };
    boton.addEventListener("click", () => alternar(!document.body.classList.contains("menu-abierto")));
    fondo.addEventListener("click", () => alternar(false));
    barra.addEventListener("click", e => { if (e.target.closest("a.nav-item")) alternar(false); });
    document.addEventListener("keydown", e => { if (e.key === "Escape") alternar(false); });
}

// Muestra solo las opciones que corresponden al rol de la persona
function mostrarMenuSegunRol(perfil) {
    document.querySelectorAll("#sidebar [data-roles]").forEach(a => {
        a.hidden = !a.dataset.roles.split(" ").includes(perfil.rol);
    });
    const estado = $("sidebarStatus");
    if (estado) estado.hidden = !esGestion(perfil);
}

// Contadores del menú lateral (solo ADMINISTRADOR y COORDINADOR)
async function actualizarMenu() {
    if (!esGestion(await sesion)) return;
    const [avisos, audiencias] = await Promise.all([api("/api/notificaciones"), api("/api/audiencias")]);
    const sinLeer = avisos.filter(a => !a.leida).length;
    $("navBadge").textContent = sinLeer;
    $("navBadge").hidden = !sinLeer || !leerPrefs().contador;

    const hoy = isoFecha(new Date());
    const lunes = isoFecha(lunesDe(new Date()));
    const conflictos = audiencias.filter(a => a.conflicto && a.fecha >= (lunes < hoy ? lunes : hoy)).length;
    const estado = $("statusConflicts");
    estado.textContent = conflictos === 1 ? "1 conflicto" : conflictos + " conflictos";
    estado.className = "sidebar-status-value " + (conflictos ? "warn" : "ok");
}

// ── Arranque común ──────────────────────────────────────────────
document.body.classList.toggle("compact", leerPrefs().compacta);
dibujarMenu();
prepararMenuMovil();
// Instalable en el teléfono («Añadir a la pantalla de inicio») y color de la barra del navegador
document.head.insertAdjacentHTML("beforeend", '<link rel="manifest" href="/manifest.webmanifest">'
    + '<meta name="theme-color" content="#0b1d3e"><link rel="apple-touch-icon" href="/Imagenes/Logo/icono-192.png"><link rel="icon" type="image/png" href="/Imagenes/Logo/icono-192.png">');

// ¿Hay sesión? Si no, al login. Resuelve con { cedula, nombre, cargo, rol, debeCambiarClave, ... }
const sesion = api("/api/me").then(perfil => {
    $("userName").textContent = perfil.nombre;
    $("userRole").textContent = perfil.cargo || ROL_TEXTO[perfil.rol] || perfil.rol;
    $("userAvatar").textContent = iniciales(perfil.nombre);
    mostrarMenuSegunRol(perfil);
    // Cuenta con clave temporal: debe cambiarla antes de seguir
    if (perfil.debeCambiarClave && !location.pathname.endsWith("configuracion.html")) {
        window.location.replace("configuracion.html?cambiarClave=1");
    }
    return perfil;
});
sesion.catch(irAlLogin);
actualizarMenu().catch(mostrarError);

// Puerta de salida: cierra la sesión en el servidor y vuelve al login
$("logoutBtn").addEventListener("click", async () => {
    try {
        await api("/api/logout", "POST");
        irAlLogin();
    } catch (e) {
        toast("No se pudo cerrar la sesión. " + e.message, true);
    }
});

// Si se vuelve con el botón "atrás", se revisa otra vez la sesión
window.addEventListener("pageshow", e => { if (e.persisted) window.location.reload(); });
