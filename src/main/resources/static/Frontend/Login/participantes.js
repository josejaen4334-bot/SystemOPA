// Participantes: personal del SPA (/api/personal) y sus cuentas de acceso. Solo ADMINISTRADOR.
let personal = [];
let cuentas = new Set();
let cat = null;
let editando = null;

const nombre = p => [p.primerNombre, p.segundoNombre, p.primerApellido, p.segundoApellido].filter(Boolean).join(" ");
const tipoDe = p => p.rolSistema === "JUEZ" ? nombreDe(cat.tiposJuez, p.tipoJuez)
    : p.rolSistema === "AUXILIAR" ? nombreDe(cat.tiposAuxiliar, p.tipoAuxiliar) : "";

async function cargar() {
    cat = await catalogos();
    [personal, cuentas] = await Promise.all([api("/api/personal"), api("/api/personal/cuentas").then(l => new Set(l))]);
    if (!$("roleFilter").dataset.listo) {
        $("roleFilter").innerHTML = opciones(cat.roles, "", "Todos los roles");
        $("stateFilter").innerHTML = opciones(cat.estadosLaborales, "ACTIVO", "Todos los estados");
        $("roleFilter").dataset.listo = "1";
    }
    dibujar();
}

function filtrados() {
    const texto = $("search").value.trim().toLowerCase();
    const rol = $("roleFilter").value, estado = $("stateFilter").value;
    return personal.filter(p => `${nombre(p)} ${p.cedula} ${p.cargo || ""} ${tipoDe(p)}`.toLowerCase().includes(texto)
        && (!rol || p.rolSistema === rol) && (!estado || p.estadoLaboral === estado));
}

function dibujar() {
    const lista = filtrados();
    $("subtitle").textContent = `${lista.length} de ${personal.length} personas`;
    $("people").innerHTML = lista.map(p => `<article class="card person">
        <div class="person-head">
            <div class="avatar">${esc(iniciales(p.primerNombre + " " + p.primerApellido))}</div>
            <div><h2>${esc(nombre(p))}</h2><p>${esc(p.cargo || "Sin cargo")}</p></div>
        </div>
        <p><span class="badge">${esc(nombreDe(cat.roles, p.rolSistema))}</span>
           ${tipoDe(p) ? `<span class="badge etapa-INTERMEDIA">${esc(tipoDe(p))}</span>` : ""}</p>
        <p>Cédula: ${esc(p.cedula)}${p.distritoJudicial ? " · " + esc(nombreDe(cat.distritos, p.distritoJudicial)) : ""}</p>
        <p>${esc(p.despachoAsignado || "Sin despacho asignado")}</p>
        ${p.idiomas ? `<p>Idiomas: ${esc(p.idiomas)}</p>` : ""}
        <div class="person-foot">
            <span class="status-badge ${p.estadoLaboral === "ACTIVO" ? "status-confirmed" : "status-pending"}">${esc(nombreDe(cat.estadosLaborales, p.estadoLaboral))}</span>
            <span class="badge ${cuentas.has(p.cedula) ? "ok" : ""}">${cuentas.has(p.cedula) ? "Con cuenta" : "Sin cuenta"}</span>
            <button class="link" data-edit="${esc(p.cedula)}">Editar</button>
            ${p.estadoLaboral === "ACTIVO" ? `<button class="link" data-cuenta="${esc(p.cedula)}">${cuentas.has(p.cedula) ? "Restablecer clave" : "Crear cuenta"}</button>` : ""}
        </div>
    </article>`).join("") || '<p class="empty">No se encontraron participantes.</p>';
}

// Muestra solo el selector que corresponde al rol elegido
function ajustarRol() {
    const rol = $("form").elements.rolSistema.value;
    $("tipoJuezBox").hidden = rol !== "JUEZ";
    $("tipoAuxiliarBox").hidden = rol !== "AUXILIAR";
    $("form").elements.tipoJuez.required = rol === "JUEZ";
    $("form").elements.tipoAuxiliar.required = rol === "AUXILIAR";
}
$("form").elements.rolSistema.addEventListener("change", ajustarRol);

async function abrir(p) {
    editando = p;
    const f = $("form").elements;
    f.rolSistema.innerHTML = opciones(cat.roles, "");
    f.tipoJuez.innerHTML = opciones(cat.tiposJuez, "", "— Elija —");
    f.tipoAuxiliar.innerHTML = opciones(cat.tiposAuxiliar, "", "— Elija —");
    f.distritoJudicial.innerHTML = opciones(cat.distritos, "", "— Sin indicar —");
    f.estadoLaboral.innerHTML = opciones(cat.estadosLaborales, "ACTIVO");
    const params = new URLSearchParams(location.search);
    abrirFormulario(p ? "Editar participante" : "Agregar participante",
        p || { rolSistema: params.get("nuevo") || "JUEZ", tipoJuez: params.get("tipo") || "", tipoAuxiliar: params.get("tipo") || "", estadoLaboral: "ACTIVO" });
    f.cedula.disabled = !!p;
    ajustarRol();
    // Nadie puede quitarse a sí mismo el acceso por accidente
    const yo = await sesion;
    const soyYo = !!p && p.cedula === yo.cedula;
    f.rolSistema.disabled = soyYo;
    f.estadoLaboral.disabled = soyYo;
}

alGuardar(async datos => {
    for (const clave in datos) {
        if (datos[clave] === "") datos[clave] = null;
    }
    if (datos.rolSistema !== "JUEZ") datos.tipoJuez = null;
    if (datos.rolSistema !== "AUXILIAR") datos.tipoAuxiliar = null;
    // El PUT reemplaza el registro completo: se parte del original para no borrar datos
    const registro = { requiereFirmaDigital: false, ...editando, ...datos };
    if (editando) registro.cedula = editando.cedula;
    await api("/api/personal" + (editando ? "/" + encodeURIComponent(editando.cedula) : ""), editando ? "PUT" : "POST", registro);
    await cargar();
    toast("Participante guardado.");
});

async function cuenta(cedula) {
    const p = personal.find(x => x.cedula === cedula);
    const existe = cuentas.has(cedula);
    if (existe && !confirm(`¿Restablecer la clave de ${nombre(p)}? Su clave actual dejará de servir.`)) return;
    const r = await api(`/api/personal/${encodeURIComponent(cedula)}/cuenta`, "POST", {});
    $("claveTitulo").textContent = r.creada ? "Cuenta creada" : "Clave restablecida";
    $("claveTexto").textContent = `Usuario: ${r.cedula} (${nombre(p)}). Clave temporal:`;
    $("claveValor").textContent = r.passwordTemporal;
    $("claveModal").showModal();
    await cargar();
}

$("people").addEventListener("click", e => {
    const { edit, cuenta: ced } = e.target.dataset;
    if (edit) abrir(personal.find(p => p.cedula === edit)).catch(mostrarError);
    if (ced) cuenta(ced).catch(mostrarError);
});
$("copiarClave").addEventListener("click", () => {
    navigator.clipboard.writeText($("claveValor").textContent).then(() => toast("Clave copiada."), () => toast("No se pudo copiar; selecciónela y copie manualmente.", true));
});
$("cerrarClave").addEventListener("click", () => { $("claveModal").close(); $("claveValor").textContent = ""; });
$("addBtn").addEventListener("click", () => abrir(null).catch(mostrarError));
$("exportBtn").addEventListener("click", () => descargarCSV("participantes.csv",
    [["Cédula", "Nombre", "Cargo", "Rol", "Tipo", "Distrito", "Despacho", "Estado", "Cuenta"],
     ...filtrados().map(p => [p.cedula, nombre(p), p.cargo, nombreDe(cat.roles, p.rolSistema), tipoDe(p), p.distritoJudicial, p.despachoAsignado,
         p.estadoLaboral, cuentas.has(p.cedula) ? "Sí" : "No"])]));
["search", "roleFilter", "stateFilter"].forEach(id => $(id).addEventListener("input", dibujar));

cargar().then(() => { if (new URLSearchParams(location.search).has("nuevo")) return abrir(null); }).catch(mostrarError);
