// Salas de audiencia: listar, crear, editar, desactivar y eliminar (gestión). Los demás roles no ven esta página.
let salas = [], hoyPorSala = new Map(), cat, editando = null;

async function cargar() {
    cat = await catalogos();
    const hoy = isoFecha(new Date());
    const [lista, audiencias] = await Promise.all([api("/api/salas"), api(`/api/audiencias?desde=${hoy}&hasta=${hoy}`)]);
    salas = lista;
    hoyPorSala = new Map();
    audiencias.filter(a => !["CANCELADA", "SUSPENDIDA"].includes(a.estado))
        .forEach(a => hoyPorSala.set(a.sala, (hoyPorSala.get(a.sala) || 0) + 1));
    $("subtitle").textContent = `${salas.filter(s => s.activa).length} salas activas de ${salas.length}`;
    $("rows").innerHTML = salas.map(s => `<tr>
        <td class="mono">${esc(s.codigo)}</td>
        <td>${esc(s.nombre)}<div class="cell-parties">${esc(s.sede || "")}${s.videoconferencia ? " · 📹 videoconferencia" : ""}</div></td>
        <td>${esc(nombreDe(cat.tiposSala, s.tipo))}</td>
        <td>${esc(s.distritoJudicial ? nombreDe(cat.distritos, s.distritoJudicial) : "—")}</td>
        <td>${s.capacidad || "—"}</td>
        <td>${hoyPorSala.get(s.codigo) || 0}</td>
        <td><span class="status-badge ${s.activa ? "status-confirmed" : "status-closed"}">${s.activa ? "Activa" : "Inactiva"}</span></td>
        <td><button class="link" data-edit="${s.id}">Editar</button><button class="link danger" data-delete="${s.id}">Eliminar</button></td>
    </tr>`).join("") || '<tr><td colspan="8" class="empty">No hay salas registradas.</td></tr>';
}

function abrir(s) {
    editando = s;
    const f = $("form").elements;
    f.tipo.innerHTML = opciones(cat.tiposSala, "");
    f.distritoJudicial.innerHTML = opciones(cat.distritos, "", "— Sin indicar —");
    abrirFormulario(s ? "Editar sala" : "Nueva sala", s || { tipo: "SALA_AUDIENCIA", activa: true });
}

alGuardar(async datos => {
    const cuerpo = { ...datos, capacidad: datos.capacidad === "" ? null : Number(datos.capacidad),
        distritoJudicial: datos.distritoJudicial || null, sede: datos.sede || null };
    await api("/api/salas" + (editando ? "/" + editando.id : ""), editando ? "PUT" : "POST", cuerpo);
    await cargar();
    toast("Sala guardada.");
});

$("rows").addEventListener("click", async e => {
    const { edit, delete: borrar } = e.target.dataset;
    if (edit) abrir(salas.find(s => String(s.id) === edit));
    if (borrar && confirm("¿Eliminar esta sala?")) {
        try {
            await api("/api/salas/" + borrar, "DELETE");
            await cargar();
            toast("Sala eliminada.");
        } catch (error) {
            mostrarError(error);
        }
    }
});
$("addBtn").addEventListener("click", () => abrir(null));
cargar().catch(mostrarError);
