// Causas (expedientes penales): listar, filtrar, agregar, editar, eliminar y exportar.
let causas = [];
let cat = null;
let fiscales = [];
let defensores = [];
let editando = null;

async function cargar() {
    cat = await catalogos();
    [causas, fiscales, defensores] = await Promise.all([api("/api/causas"), directorio({ rol: "FISCAL" }), directorio({ rol: "DEFENSOR" })]);
    $("stageFilter").innerHTML = opciones(cat.etapas, $("stageFilter").value, "Todas las etapas");
    dibujar();
}

const nombrePersona = (lista, cedula) => (lista.find(p => p.cedula === cedula) || {}).nombre || (cedula || "");

function filtradas() {
    const texto = $("search").value.trim().toLowerCase();
    const etapa = $("stageFilter").value;
    const estado = $("stateFilter").value;
    return causas.filter(c => `${c.numero} ${c.titulo} ${c.delito || ""} ${c.imputado || ""} ${c.victima || ""}`.toLowerCase().includes(texto)
        && (!etapa || c.etapa === etapa) && (!estado || c.estado === estado));
}

function dibujar() {
    const color = { ACTIVA: "status-confirmed", EN_ESPERA: "status-pending", CERRADA: "status-closed" };
    const lista = filtradas();
    $("subtitle").textContent = `${lista.length} de ${causas.length} expedientes`;
    $("rows").innerHTML = lista.map(c => `<tr>
        <td class="mono">${esc(c.numero)}${c.imputadoDetenido ? '<div><span class="badge bad">Detenido</span></div>' : ""}</td>
        <td>${esc(c.titulo)}<div class="cell-parties">${esc(c.delito || "Delito sin indicar")}${c.distritoJudicial ? " · " + esc(nombreDe(cat.distritos, c.distritoJudicial)) : ""}</div></td>
        <td><span class="badge etapa-${esc(c.etapa)}">${esc(nombreDe(cat.etapas, c.etapa))}</span></td>
        <td><div>${esc(nombrePersona(fiscales, c.fiscalCedula) || "Fiscal sin asignar")}</div><div class="cell-parties">${esc(nombrePersona(defensores, c.defensorCedula) || "Defensor sin asignar")}</div></td>
        <td><span class="status-badge ${color[c.estado] || ""}">${esc(nombreDe(cat.estadosCausa, c.estado))}</span></td>
        <td><button class="link" data-edit="${c.id}">Editar</button>
            <button class="link danger" data-delete="${c.id}">Eliminar</button></td>
    </tr>`).join("") || '<tr><td colspan="6" class="empty">No se encontraron causas.</td></tr>';
}

function abrir(c) {
    editando = c ? c.id : null;
    const f = $("form").elements;
    f.etapa.innerHTML = opciones(cat.etapas, "");
    f.distritoJudicial.innerHTML = opciones(cat.distritos, "", "— Sin indicar —");
    f.fiscalCedula.innerHTML = opciones(fiscales.map(p => ({ codigo: p.cedula, nombre: p.nombre })), "", "— Sin asignar —");
    f.defensorCedula.innerHTML = opciones(defensores.map(p => ({ codigo: p.cedula, nombre: p.nombre })), "", "— Sin asignar —");
    abrirFormulario(c ? "Editar causa" : "Nueva causa", c || { estado: "ACTIVA", etapa: "INVESTIGACION" });
    f.numero.disabled = !!c; // el número no se puede cambiar
}

alGuardar(async datos => {
    for (const k of ["delito", "imputado", "victima", "distritoJudicial", "fiscalCedula", "defensorCedula"]) {
        if (datos[k] === "") datos[k] = null;
    }
    const actual = editando ? causas.find(c => c.id === editando) : null;
    datos.numero = actual ? actual.numero : datos.numero;   // los campos deshabilitados no se envían igual
    datos.materia = "Penal";
    await api("/api/causas" + (editando ? "/" + editando : ""), editando ? "PUT" : "POST", datos);
    await cargar();
    toast("Causa guardada.");
});

$("rows").addEventListener("click", async e => {
    const { edit, delete: borrar } = e.target.dataset;
    if (edit) abrir(causas.find(c => String(c.id) === edit));
    if (borrar && confirm("¿Eliminar esta causa?")) {
        try {
            await api("/api/causas/" + borrar, "DELETE");
            await cargar();
            toast("Causa eliminada.");
        } catch (error) {
            mostrarError(error);
        }
    }
});

$("addBtn").addEventListener("click", () => abrir(null));
$("exportBtn").addEventListener("click", () => descargarCSV("causas.csv",
    [["Expediente", "Partes", "Delito", "Etapa", "Detenido", "Fiscal", "Defensor", "Estado"],
     ...filtradas().map(c => [c.numero, c.titulo, c.delito, nombreDe(cat.etapas, c.etapa), c.imputadoDetenido ? "Sí" : "No",
         nombrePersona(fiscales, c.fiscalCedula), nombrePersona(defensores, c.defensorCedula), nombreDe(cat.estadosCausa, c.estado)])]));
["search", "stageFilter", "stateFilter"].forEach(id => $(id).addEventListener("input", dibujar));

cargar().then(() => { if (new URLSearchParams(location.search).has("nuevo")) abrir(null); }).catch(mostrarError);
