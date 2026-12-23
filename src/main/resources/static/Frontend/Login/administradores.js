// Agenda Semanal: ver, agendar, editar y cambiar el estado de las audiencias del SJA.
// El servidor valida todo (sala, juez, auxiliar, fiscal y defensor no pueden repetirse a la misma hora);
// aquí se muestra esa validación en vivo mientras se llena el formulario.
let audiencias = [];
let causas = [];
let cat = null;            // catálogos del SJA
let disp = null;           // última disponibilidad recibida
let editando = null;       // audiencia en edición (objeto) o null
let seleccion = limpiarSeleccion();
let ticket = 0;

const parametros = new URLSearchParams(location.search);
let lunes = lunesDe(parametros.get("semana") ? aFecha(parametros.get("semana")) : new Date());

function limpiarSeleccion() {
    return { jueces: [], auxiliares: [], salaId: "", fiscal: "", defensor: "" };
}

async function cargar() {
    cat = await catalogos();
    [audiencias, causas] = await Promise.all([api("/api/audiencias"), api("/api/causas")]);
    llenarFiltros();
    dibujar();
}

function llenarFiltros() {
    const personas = new Map();
    const salas = new Set();
    audiencias.forEach(a => {
        [...a.jueces, ...a.auxiliares, a.fiscal, a.defensor].filter(Boolean).forEach(p => personas.set(p.cedula, p.nombre));
        if (a.sala) salas.add(a.sala);
    });
    const persona = $("personFilter").value, sala = $("roomFilter").value;
    $("personFilter").innerHTML = '<option value="">Todas las personas</option>' +
        [...personas].sort((x, y) => x[1].localeCompare(y[1], "es")).map(([c, n]) => `<option value="${esc(c)}">${esc(n)}</option>`).join("");
    $("roomFilter").innerHTML = '<option value="">Todas las salas</option>' +
        [...salas].sort().map(s => `<option value="${esc(s)}">${esc(s)}</option>`).join("");
    $("personFilter").value = persona;
    $("roomFilter").value = sala;
}

// ── Vista semanal ───────────────────────────────────────────────
function dibujar() {
    const dias = Array.from({ length: 7 }, (_, i) => sumarDias(lunes, i));
    const fechas = dias.map(isoFecha);
    const semana = audiencias.filter(a => fechas.includes(a.fecha));
    const corto = d => d.toLocaleDateString("es-PA", { day: "numeric", month: "long" });
    $("subtitle").textContent = `Semana del ${corto(dias[0])} al ${corto(dias[6])} ${dias[6].getFullYear()}`;

    const activas = semana.filter(a => !["SUSPENDIDA", "CANCELADA"].includes(a.estado));
    const cruces = semana.filter(a => a.conflicto).length;
    const resumen = [
        ["dot-green", activas.filter(a => !a.conflicto && ["CONFIRMADA", "REALIZADA"].includes(a.estado)).length, "confirmadas o realizadas"],
        ["dot-amber", activas.filter(a => !a.conflicto && a.estado === "PENDIENTE").length, "pendientes de confirmar"],
        ["dot-red", cruces, "en conflicto"]
    ];
    $("summary").innerHTML = resumen.map(([color, n, texto]) => `<div class="summary-item"><span class="dot ${color}"></span>
        <span class="summary-text"><span class="count mono">${n}</span><span class="desc">${texto}</span></span></div>`).join('<div class="divider-v"></div>')
        + (cruces ? '<div class="summary-warning"><span>🛑</span> Hay audiencias con cruce de horario</div>' : "");

    const buscado = $("search").value.trim().toLowerCase();
    const soloPendientes = $("onlyPending").checked;
    const persona = $("personFilter").value, sala = $("roomFilter").value;
    const visibles = semana.filter(a => {
        const causa = causas.find(c => c.numero === a.causa) || {};
        const texto = `${a.causa} ${a.titulo} ${a.tipoNombre || ""} ${a.juez} ${a.sala} ${causa.titulo || ""}`.toLowerCase();
        return texto.includes(buscado)
            && (!soloPendientes || a.conflicto || a.estado === "PENDIENTE")
            && (!sala || a.sala === sala)
            && (!persona || [...a.jueces, ...a.auxiliares, a.fiscal, a.defensor].some(p => p && p.cedula === persona));
    });

    const finDeSemana = leerPrefs().finDeSemana;
    $("days").innerHTML = dias.map((dia, i) => {
        const delDia = visibles.filter(a => a.fecha === fechas[i]);
        if (i > 4 && !finDeSemana && !semana.some(a => a.fecha === fechas[i])) return "";
        const conflicto = delDia.some(a => a.conflicto);
        const nombre = bonito(dia.toLocaleDateString("es-PA", { weekday: "long" }));
        return `<div class="day-block${conflicto ? " has-conflict" : ""}">
            <div class="day-header${conflicto ? " conflict" : ""}">
                <div class="day-num">${dia.getDate()}</div>
                <div><div class="day-name">${nombre}</div><div class="day-date mono">${fechas[i]}</div></div>
                <div class="day-meta">
                    <span class="day-count mono">${delDia.length} ${delDia.length === 1 ? "audiencia" : "audiencias"}</span>
                    ${conflicto ? '<span class="day-conflict-badge">⚠ CONFLICTO</span>' : ""}
                </div>
            </div>
            ${delDia.length ? `<table class="hearings">
                <thead><tr><th>Hora</th><th>Audiencia / Causa</th><th>Tribunal y personal</th><th>Sala</th><th>Estado</th></tr></thead>
                <tbody>${delDia.map(fila).join("")}</tbody></table>`
                : '<p class="empty">Sin audiencias.</p>'}
        </div>`;
    }).join("");
}

const claseEstado = a => a.conflicto ? "conflict" : ({ PENDIENTE: "pending", CONFIRMADA: "confirmed", REALIZADA: "done",
    SUSPENDIDA: "suspended", CANCELADA: "cancelled" }[a.estado] || "pending");

function fila(a) {
    const causa = causas.find(c => c.numero === a.causa) || { titulo: "" };
    const clase = claseEstado(a);
    const rojo = a.conflicto ? " conflict" : "";
    const cerrada = ["REALIZADA", "CANCELADA"].includes(a.estado);
    const motivo = a.motivoSuspension ? " · " + nombreDe(cat.motivosSuspension, a.motivoSuspension) : "";
    const jueces = a.jueces.length
        ? a.jueces.map((j, i) => `<li>${esc(j.nombre)} <span class="role">${a.jueces.length > 1 ? (i ? "integrante" : "presidente") : "juez"}</span></li>`).join("")
        : `<li>${esc(a.juez)}</li>`;
    const aux = a.auxiliares.map(x => `<li>${esc(x.nombre)} <span class="role">${esc(nombreDe(cat.tiposAuxiliar, x.tipoAuxiliar))}</span></li>`).join("");
    return `<tr class="row-${clase}">
        <td><div class="cell-time${rojo}">${hora(a.hora)}</div><div class="cell-duration">${a.duracion} min</div></td>
        <td>
            <div class="cell-case${rojo}">${esc(a.causa)}</div>
            <div class="cell-title${rojo}">${esc(a.tipoNombre || a.titulo)}</div>
            <div class="cell-parties">${esc(causa.titulo)}</div>
            ${a.etapa ? `<span class="badge etapa-${esc(a.etapa)}">${esc(nombreDe(cat.etapas, a.etapa))}</span>` : ""}
            ${a.requiereInterprete ? '<span class="badge">Intérprete</span>' : ""}
            ${a.conflicto ? `<div class="conflict-alert"><div><div class="conflict-alert-title">SISTEMA ANTI-CHOQUES</div>
                <p class="conflict-alert-text">${esc(a.conflicto)}</p></div></div>` : ""}
        </td>
        <td><ul class="people-list">${jueces}${aux}
            ${a.fiscal ? `<li>${esc(a.fiscal.nombre)} <span class="role">fiscal</span></li>` : ""}
            ${a.defensor ? `<li>${esc(a.defensor.nombre)} <span class="role">defensor</span></li>` : ""}</ul></td>
        <td><div class="cell-courtroom">${esc(a.sala)}</div><div class="cell-duration">${esc(a.salaNombre || "")}</div></td>
        <td>
            <span class="status-badge status-${clase}"><span class="status-dot"></span>${a.conflicto ? "Conflicto" : esc(nombreDe(cat.estadosAudiencia, a.estado))}</span>
            <div class="cell-duration">${esc(motivo.replace(/^ · /, ""))}</div>
            <div>
                ${cerrada ? "" : `<button class="link" data-edit="${a.id}">${a.conflicto ? "Resolver →" : a.estado === "SUSPENDIDA" ? "Reprogramar" : "Editar"}</button>`}
                ${a.estado === "PENDIENTE" ? `<button class="link" data-estado="CONFIRMADA" data-id="${a.id}">Confirmar</button>` : ""}
                ${["PENDIENTE", "CONFIRMADA"].includes(a.estado) ? `<button class="link" data-estado="REALIZADA" data-id="${a.id}">Realizada</button>
                    <button class="link" data-estado="SUSPENDIDA" data-id="${a.id}">Suspender</button>` : ""}
                ${["PENDIENTE", "CONFIRMADA", "SUSPENDIDA"].includes(a.estado) ? `<button class="link danger" data-estado="CANCELADA" data-id="${a.id}">Cancelar</button>` : ""}
                ${["PENDIENTE", "CANCELADA"].includes(a.estado) ? `<button class="link danger" data-delete="${a.id}">Eliminar</button>` : ""}
            </div>
        </td>
    </tr>`;
}

// ── Formulario ──────────────────────────────────────────────────
const tipoActual = () => buscarCodigo(cat.tiposAudiencia, $("form").elements.tipo.value);
const causaActual = () => causas.find(c => c.numero === $("form").elements.causa.value);

function llenarTipos(etapaPreferida) {
    const grupos = [...cat.etapas].sort((a, b) => (b.codigo === etapaPreferida) - (a.codigo === etapaPreferida));
    $("form").elements.tipo.innerHTML = grupos.map(e => `<optgroup label="${esc(e.nombre)}">` +
        cat.tiposAudiencia.filter(t => t.etapa === e.codigo)
            .map(t => `<option value="${esc(t.codigo)}">${esc(t.nombre)}</option>`).join("") + "</optgroup>").join("");
}

async function abrir(a) {
    cat = cat || await catalogos();
    if (!causas.length) return toast("Primero registre una causa en «Causas Activas».", true);
    editando = a || null;
    const f = $("form").elements;
    f.causa.innerHTML = causas.filter(c => c.estado !== "CERRADA" || (a && a.causa === c.numero))
        .map(c => `<option value="${esc(c.numero)}">${esc(c.numero + " — " + c.titulo)}</option>`).join("");
    const prefs = leerPrefs();
    const hoy = isoFecha(new Date());
    const enLaSemana = hoy >= isoFecha(lunes) && hoy <= isoFecha(sumarDias(lunes, 6));
    const causaInicial = a ? causas.find(c => c.numero === a.causa) : causas.find(c => c.estado !== "CERRADA");
    llenarTipos(causaInicial && causaInicial.etapa);
    abrirFormulario(a ? (a.estado === "SUSPENDIDA" ? "Reprogramar audiencia" : "Editar audiencia") : "Agendar audiencia", a
        ? { ...a, hora: hora(a.hora), estado: a.estado === "CONFIRMADA" ? "CONFIRMADA" : "PENDIENTE" }
        : { fecha: enLaSemana ? hoy : isoFecha(lunes), hora: "09:00", duracion: prefs.duracion, estado: "PENDIENTE",
            fechaSolicitud: hoy });
    if (!a) {
        f.causa.value = causaInicial.numero;
        f.duracion.value = tipoActual().duracionMin;
    }
    seleccion = a ? {
        jueces: a.jueces.map(j => j.cedula), auxiliares: a.auxiliares.map(x => x.cedula),
        salaId: String(a.salaId || ""), fiscal: a.fiscal ? a.fiscal.cedula : "", defensor: a.defensor ? a.defensor.cedula : ""
    } : { ...limpiarSeleccion(), fiscal: (causaInicial || {}).fiscalCedula || "", defensor: (causaInicial || {}).defensorCedula || "" };
    disp = null;
    $("suggestHint").textContent = "";
    $("validation").className = "validation";
    $("validation").textContent = "Validando…";
    refrescar();
}

// Lee el formulario y lo convierte en el cuerpo que espera la API
function leerSolicitud() {
    const f = $("form").elements;
    return {
        causa: f.causa.value, tipo: f.tipo.value, fecha: f.fecha.value, hora: f.hora.value,
        duracion: f.duracion.value ? Number(f.duracion.value) : null,
        salaId: seleccion.salaId ? Number(seleccion.salaId) : null,
        juezCedulas: seleccion.jueces.filter(Boolean), auxiliarCedulas: seleccion.auxiliares,
        fiscalCedula: seleccion.fiscal || null, defensorCedula: seleccion.defensor || null,
        requiereInterprete: f.requiereInterprete.checked, estado: f.estado.value,
        fechaSolicitud: f.fechaSolicitud.value || null, observaciones: f.observaciones.value.trim() || null
    };
}

let reloj = null;
function refrescar() {
    clearTimeout(reloj);
    reloj = setTimeout(async () => {
        const mio = ++ticket;
        const s = leerSolicitud();
        const tipo = tipoActual();
        $("tipoAyuda").textContent = tipo ? `${tipo.descripcion} ${tipo.juecesRequeridos > 1 ? "Tribunal de " + tipo.juecesRequeridos + " jueces. " : ""}${tipo.fundamento ? "(" + tipo.fundamento + ")" : ""}` : "";
        if (!s.fecha || !s.hora || !s.duracion) {
            $("validation").className = "validation";
            $("validation").textContent = "Complete fecha, hora y duración para validar.";
            pintarPersonas(null);
            return;
        }
        try {
            const causa = causaActual() || {};
            const [d, v] = await Promise.all([
                api("/api/audiencias/disponibilidad", "POST", { fecha: s.fecha, hora: s.hora, duracion: s.duracion, tipo: s.tipo,
                    causa: s.causa, distritoJudicial: causa.distritoJudicial || null, excluirAudienciaId: editando && editando.id }),
                api("/api/audiencias/validar" + (editando ? "?excluir=" + editando.id : ""), "POST", s)
            ]);
            if (mio !== ticket) return; // llegó una respuesta más nueva
            disp = d;
            pintarPersonas(d);
            pintarValidacion(v);
        } catch (e) {
            if (mio !== ticket) return;
            $("validation").className = "validation";
            $("validation").textContent = e.message;
        }
    }, 250);
}

const textoLibre = x => x.libre ? "" : " — OCUPADO en " + x.ocupadoCon;

function opcionPersona(x, elegido, detalle) {
    const sel = x.cedula === elegido;
    return `<option value="${esc(x.cedula)}"${sel ? " selected" : ""}${!x.libre && !sel ? " disabled" : ""}>${esc(x.nombre)}${detalle ? " · " + esc(detalle) : ""} · ${x.carga} esta semana${esc(textoLibre(x))}</option>`;
}

function pintarPersonas(d) {
    const f = $("form").elements;
    const tipo = tipoActual();
    const n = tipo ? tipo.juecesRequeridos : 1;
    $("juecesTitulo").textContent = n === 1 ? "Juez" : `Tribunal de ${n} jueces (el primero preside)`;
    seleccion.jueces.length = Math.min(seleccion.jueces.length, n);

    // Salas
    f.salaId.innerHTML = '<option value="">— Elija una sala —</option>' + (d ? d.salas : []).map(s =>
        `<option value="${s.id}"${String(s.id) === seleccion.salaId ? " selected" : ""}${!s.libre && String(s.id) !== seleccion.salaId ? " disabled" : ""}>${esc(s.codigo + " · " + nombreDe(cat.tiposSala, s.tipo))}${s.libre ? "" : " — OCUPADA con " + esc(s.ocupadaCon)}</option>`).join("");
    if (!d && seleccion.salaId) f.salaId.innerHTML += `<option value="${esc(seleccion.salaId)}" selected>Sala actual</option>`;

    // Jueces
    const jueces = d ? d.jueces.filter(j => j.competente) : [];
    $("juecesBox").innerHTML = Array.from({ length: n }, (_, i) => {
        const elegido = seleccion.jueces[i] || "";
        const huerfano = elegido && !jueces.some(j => j.cedula === elegido) ? `<option value="${esc(elegido)}" selected>${esc(elegido)} (no disponible)</option>` : "";
        return `<label class="field">${n === 1 ? "Juez" : i === 0 ? "Presidente" : "Integrante " + i}
            <select data-juez="${i}"><option value="">— Elija —</option>${huerfano}${jueces.map(j => opcionPersona(j, elegido, nombreDe(cat.tiposJuez, j.tipoJuez))).join("")}</select></label>`;
    }).join("") + (d && !jueces.length ? '<p class="hint span-all">No hay jueces competentes para este tipo de audiencia en este distrito.</p>' : "");

    // Auxiliares: primero los que cubren la sala
    const cubre = c => (buscarCodigo(cat.tiposAuxiliar, c) || {}).requeridoEnAudiencia ? 0 : 1;
    const aux = d ? [...d.auxiliares].sort((a, b) => cubre(a.tipoAuxiliar) - cubre(b.tipoAuxiliar) || a.nombre.localeCompare(b.nombre, "es")) : [];
    const sinListar = seleccion.auxiliares.filter(c => !aux.some(x => x.cedula === c));
    $("auxBox").innerHTML = aux.map(x => {
        const marcado = seleccion.auxiliares.includes(x.cedula);
        return `<label class="${!x.libre && !marcado ? "busy" : ""}"><input type="checkbox" data-aux="${esc(x.cedula)}"${marcado ? " checked" : ""}${!x.libre && !marcado ? " disabled" : ""}>
            <span>${esc(x.nombre)} · <i>${esc(nombreDe(cat.tiposAuxiliar, x.tipoAuxiliar))}</i> · ${x.carga} esta semana${esc(textoLibre(x))}</span></label>`;
    }).join("") + sinListar.map(c => `<label><input type="checkbox" data-aux="${esc(c)}" checked><span>${esc(c)} (no disponible)</span></label>`).join("")
        || '<span class="hint">Se mostrarán al completar fecha y hora.</span>';

    // Fiscal y defensor
    const llenar = (campo, lista, elegido) => {
        const huerfano = elegido && !lista.some(x => x.cedula === elegido) ? `<option value="${esc(elegido)}" selected>${esc(elegido)} (no disponible)</option>` : "";
        f[campo].innerHTML = `<option value="">— Sin asignar —</option>${huerfano}` + lista.map(x => opcionPersona(x, elegido)).join("");
    };
    llenar("fiscalCedula", d ? d.fiscales : [], seleccion.fiscal);
    llenar("defensorCedula", d ? d.defensores : [], seleccion.defensor);
}

function pintarValidacion(v) {
    const caja = $("validation");
    const lista = (items, clase) => items.map(h => `<li class="${clase}">${esc(h.mensaje)}</li>`).join("");
    if (!v.errores.length && !v.advertencias.length) {
        caja.className = "validation ok";
        caja.textContent = "✔ Sin choques ni observaciones: sala, jueces, auxiliares, fiscal y defensor están libres.";
        return;
    }
    caja.className = "validation";
    caja.innerHTML = (v.errores.length ? `<h3 class="err">✖ No se puede guardar (${v.errores.length})</h3><ul>${lista(v.errores, "err")}</ul>` : "")
        + (v.advertencias.length ? `<h3 class="adv">⚠ Advertencias (${v.advertencias.length}) — se puede guardar confirmando</h3><ul>${lista(v.advertencias, "adv")}</ul>` : "");
}

// Cambios en el formulario
$("form").addEventListener("input", e => {
    const t = e.target;
    if (t.dataset.juez != null) seleccion.jueces[Number(t.dataset.juez)] = t.value;
    else if (t.dataset.aux != null) {
        seleccion.auxiliares = t.checked ? [...seleccion.auxiliares, t.dataset.aux] : seleccion.auxiliares.filter(c => c !== t.dataset.aux);
    } else if (t.name === "salaId") seleccion.salaId = t.value;
    else if (t.name === "fiscalCedula") seleccion.fiscal = t.value;
    else if (t.name === "defensorCedula") seleccion.defensor = t.value;
    else if (t.name === "tipo") {
        const tipo = tipoActual();
        if (tipo) $("form").elements.duracion.value = tipo.duracionMin;
        seleccion.jueces = [];
    } else if (t.name === "causa") {
        const c = causaActual();
        if (c) {
            seleccion.fiscal = c.fiscalCedula || "";
            seleccion.defensor = c.defensorCedula || "";
            llenarTipos(c.etapa);
            $("form").elements.duracion.value = tipoActual().duracionMin;
            seleccion.jueces = [];
        }
    }
    refrescar();
});

$("suggestBtn").addEventListener("click", async () => {
    const s = leerSolicitud();
    if (!s.fecha || !s.hora) return ($("suggestHint").textContent = "Indique primero la fecha y la hora.");
    try {
        const r = await api("/api/audiencias/sugerir", "POST", { fecha: s.fecha, hora: s.hora, duracion: s.duracion, tipo: s.tipo,
            causa: s.causa, distritoJudicial: (causaActual() || {}).distritoJudicial || null, excluirAudienciaId: editando && editando.id });
        seleccion.salaId = String(r.salaId);
        seleccion.jueces = r.juezCedulas;
        seleccion.auxiliares = r.auxiliarCedulas;
        if (r.fiscalCedula) seleccion.fiscal = r.fiscalCedula;
        if (r.defensorCedula) seleccion.defensor = r.defensorCedula;
        $("suggestHint").textContent = r.notas.join(" ");
        refrescar();
    } catch (e) {
        $("suggestHint").textContent = e.message;
    }
});

// Guardar. Los errores bloquean; las advertencias piden confirmación y se reenvía con ?confirmar=true.
$("form").addEventListener("submit", async e => {
    e.preventDefault();
    const boton = $("form").querySelector('[type="submit"]');
    const datos = leerSolicitud();
    const url = "/api/audiencias" + (editando ? "/" + editando.id : "");
    const metodo = editando ? "PUT" : "POST";
    $("formError").textContent = "";
    boton.disabled = true;
    try {
        try {
            await api(url, metodo, datos);
        } catch (err) {
            const d = err.datos;
            if (err.status !== 409 || !d || !d.errores) throw err;
            if (d.errores.length) {
                pintarValidacion(d);
                throw new Error("No se puede guardar: " + d.errores[0].mensaje);
            }
            const avisos = d.advertencias.map(h => "• " + h.mensaje).join("\n");
            if (!window.confirm("Hay advertencias:\n\n" + avisos + "\n\n¿Guardar de todos modos?")) {
                throw new Error("No se guardó. Revise las advertencias.");
            }
            await api(url + "?confirmar=true", metodo, datos);
        }
        $("modal").close();
        lunes = lunesDe(aFecha(datos.fecha));
        await cargar();
        await actualizarMenu();
        toast("Audiencia guardada.");
    } catch (err) {
        $("formError").textContent = err.message;
    } finally {
        boton.disabled = false;
    }
});
$("form").querySelector("[data-close]").addEventListener("click", () => $("modal").close());

// ── Cambios de estado ───────────────────────────────────────────
let estadoPendiente = null;

async function cambiarEstado(id, estado, extra = {}) {
    await api(`/api/audiencias/${id}/estado`, "PUT", { estado, ...extra });
    await cargar();
    await actualizarMenu();
    toast("Audiencia " + nombreDe(cat.estadosAudiencia, estado).toLowerCase() + ".");
}

$("estadoForm").addEventListener("submit", async e => {
    e.preventDefault();
    const f = $("estadoForm").elements;
    try {
        await cambiarEstado(estadoPendiente.id, estadoPendiente.estado, { motivo: f.motivo.value, observaciones: f.observaciones.value.trim() || null });
        $("estadoModal").close();
    } catch (err) {
        $("estadoError").textContent = err.message;
    }
});
document.querySelector("[data-close-estado]").addEventListener("click", () => $("estadoModal").close());

$("days").addEventListener("click", async e => {
    const { edit, estado, id, delete: borrar } = e.target.dataset;
    const buscar = i => audiencias.find(a => String(a.id) === i);
    try {
        if (edit) await abrir(buscar(edit));
        if (estado && ["SUSPENDIDA", "CANCELADA"].includes(estado)) {
            estadoPendiente = { id, estado };
            $("estadoTitulo").textContent = estado === "SUSPENDIDA" ? "Suspender audiencia" : "Cancelar audiencia";
            $("estadoForm").reset();
            $("estadoForm").elements.motivo.innerHTML = opciones(cat.motivosSuspension, "", "— Elija el motivo —");
            $("estadoError").textContent = "";
            $("estadoModal").showModal();
        } else if (estado) {
            if (estado !== "REALIZADA" || window.confirm("¿Marcar esta audiencia como realizada?")) await cambiarEstado(id, estado);
        }
        if (borrar && window.confirm("¿Eliminar esta audiencia de la agenda?")) {
            await api("/api/audiencias/" + borrar, "DELETE");
            await cargar();
            await actualizarMenu();
            toast("Audiencia eliminada.");
        }
    } catch (error) {
        mostrarError(error);
    }
});

$("addBtn").addEventListener("click", () => abrir(null).catch(mostrarError));
$("prevWeek").addEventListener("click", () => { lunes = sumarDias(lunes, -7); dibujar(); });
$("nextWeek").addEventListener("click", () => { lunes = sumarDias(lunes, 7); dibujar(); });
$("today").addEventListener("click", () => { lunes = lunesDe(new Date()); dibujar(); });
["search", "personFilter", "roomFilter"].forEach(id => $(id).addEventListener("input", dibujar));
$("onlyPending").addEventListener("change", dibujar);

cargar().then(() => { if (parametros.has("nuevo")) return abrir(null); }).catch(mostrarError);
