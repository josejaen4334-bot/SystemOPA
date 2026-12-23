// Mi agenda: las audiencias donde figura la persona con sesión (juez, auxiliar, fiscal o defensor). Solo lectura.
let cat, yo, audiencias = [];
let lunes = lunesDe(new Date());

const FUNCION = { JUEZ_PRESIDENTE: "Juez presidente", JUEZ_INTEGRANTE: "Juez integrante", AUXILIAR: "Auxiliar", FISCAL: "Fiscal", DEFENSOR: "Defensor" };

function miFuncion(a) {
    const i = a.jueces.findIndex(j => j.cedula === yo.cedula);
    if (i >= 0) return a.jueces.length === 1 ? "Juez" : i === 0 ? FUNCION.JUEZ_PRESIDENTE : FUNCION.JUEZ_INTEGRANTE;
    const aux = a.auxiliares.find(x => x.cedula === yo.cedula);
    if (aux) return nombreDe(cat.tiposAuxiliar, aux.tipoAuxiliar);
    if (a.fiscal && a.fiscal.cedula === yo.cedula) return FUNCION.FISCAL;
    if (a.defensor && a.defensor.cedula === yo.cedula) return FUNCION.DEFENSOR;
    return "";
}

async function cargar() {
    [cat, yo] = await Promise.all([catalogos(), sesion]);
    const desde = isoFecha(lunes), hasta = isoFecha(sumarDias(lunes, 6));
    audiencias = await api(`/api/mi-agenda?desde=${desde}&hasta=${hasta}`);
    const corto = d => d.toLocaleDateString("es-PA", { day: "numeric", month: "long" });
    $("subtitle").textContent = `Semana del ${corto(lunes)} al ${corto(sumarDias(lunes, 6))} · ${yo.nombre}`;
    const dias = Array.from({ length: 7 }, (_, i) => isoFecha(sumarDias(lunes, i)));
    $("days").innerHTML = dias.map(d => {
        const delDia = audiencias.filter(a => a.fecha === d);
        if (!delDia.length && ["Sat", "Sun"].includes(aFecha(d).toDateString().slice(0, 3))) return "";
        return `<div class="day-block"><div class="day-header"><div class="day-num">${aFecha(d).getDate()}</div>
            <div><div class="day-name">${bonito(aFecha(d).toLocaleDateString("es-PA", { weekday: "long" }))}</div><div class="day-date mono">${d}</div></div>
            <div class="day-meta"><span class="day-count mono">${delDia.length} ${delDia.length === 1 ? "audiencia" : "audiencias"}</span></div></div>
            ${delDia.length ? `<table class="hearings"><thead><tr><th>Hora</th><th>Audiencia</th><th>Su función</th><th>Sala</th><th>Estado</th></tr></thead><tbody>${delDia.map(fila).join("")}</tbody></table>`
                : '<p class="empty">Sin audiencias.</p>'}</div>`;
    }).join("");
    proxima();
}

function fila(a) {
    return `<tr>
        <td><div class="cell-time">${hora(a.hora)}</div><div class="cell-duration">${a.duracion} min</div></td>
        <td><div class="cell-case">${esc(a.causa)}</div><div class="cell-title">${esc(a.tipoNombre || a.titulo)}</div>
            <div class="cell-parties">${esc(a.causaTitulo || "")}</div>
            ${a.etapa ? `<span class="badge etapa-${esc(a.etapa)}">${esc(nombreDe(cat.etapas, a.etapa))}</span>` : ""}</td>
        <td>${esc(miFuncion(a))}<ul class="people-list">${a.jueces.map(j => `<li>${esc(j.nombre)} <span class="role">juez</span></li>`).join("")}</ul></td>
        <td><div class="cell-courtroom">${esc(a.sala)}</div><div class="cell-duration">${esc(a.salaNombre || "")}</div></td>
        <td><span class="status-badge status-${({ CONFIRMADA: "confirmed", PENDIENTE: "pending", REALIZADA: "done", SUSPENDIDA: "suspended", CANCELADA: "cancelled" })[a.estado]}">${esc(nombreDe(cat.estadosAudiencia, a.estado))}</span>
            ${a.motivoSuspension ? `<div class="cell-duration">${esc(nombreDe(cat.motivosSuspension, a.motivoSuspension))}</div>` : ""}</td>
    </tr>`;
}

// Resumen de la próxima audiencia (de hoy en adelante, sin salir de la semana mostrada)
function proxima() {
    const ahora = new Date(), hoy = isoFecha(ahora), h = ahora.toTimeString().slice(0, 5);
    const sig = audiencias.find(a => ["PENDIENTE", "CONFIRMADA"].includes(a.estado) && (a.fecha > hoy || (a.fecha === hoy && hora(a.hora) >= h)));
    $("cruceBanner").hidden = !sig;
    if (sig) $("cruceBanner").textContent = `Próxima audiencia: ${fechaLarga(sig.fecha)} a las ${hora(sig.hora)} — ${sig.tipoNombre || sig.titulo} (${sig.causa}), sala ${sig.sala}.`;
}

$("prevWeek").addEventListener("click", () => { lunes = sumarDias(lunes, -7); cargar().catch(mostrarError); });
$("nextWeek").addEventListener("click", () => { lunes = sumarDias(lunes, 7); cargar().catch(mostrarError); });
$("today").addEventListener("click", () => { lunes = lunesDe(new Date()); cargar().catch(mostrarError); });
cargar().catch(mostrarError);
