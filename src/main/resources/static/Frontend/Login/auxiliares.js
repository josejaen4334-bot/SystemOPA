// Auxiliares judiciales: cargos de la Oficina Judicial del SJA, sus funciones y el personal de cada uno.
let cat, auxiliares = [], carga = new Map();

async function cargar() {
    cat = await catalogos();
    const lunes = lunesDe(new Date());
    const [lista, audiencias, yo] = await Promise.all([
        directorio({ rol: "AUXILIAR", activos: false }),
        api(`/api/audiencias?desde=${isoFecha(lunes)}&hasta=${isoFecha(sumarDias(lunes, 6))}`), sesion]);
    auxiliares = lista;
    carga = new Map();
    audiencias.filter(a => !["CANCELADA", "SUSPENDIDA"].includes(a.estado))
        .forEach(a => a.auxiliares.forEach(x => carga.set(x.cedula, (carga.get(x.cedula) || 0) + 1)));
    $("districtFilter").innerHTML = opciones(cat.distritos, $("districtFilter").value, "Todos los distritos");
    $("addAux").hidden = yo.rol !== "ADMINISTRADOR";
    dibujar(yo);
}

function dibujar(yo) {
    const texto = $("search").value.trim().toLowerCase();
    const distrito = $("districtFilter").value, soloActivos = $("onlyActive").checked, clase = $("kindFilter").value;
    const tipos = cat.tiposAuxiliar.filter(t => (!clase || (clase === "SI") === t.asignableAudiencia));
    const personasDe = t => auxiliares.filter(a => a.tipoAuxiliar === t.codigo
        && (!distrito || a.distritoJudicial === distrito) && (!soloActivos || a.estadoLaboral === "ACTIVO"));
    const visibles = tipos.filter(t => !texto || `${t.nombre} ${t.cargoOficial} ${t.seccion}`.toLowerCase().includes(texto)
        || personasDe(t).some(a => a.nombre.toLowerCase().includes(texto)));
    $("subtitle").textContent = `${auxiliares.filter(a => a.estadoLaboral === "ACTIVO").length} auxiliares activos en ${cat.tiposAuxiliar.length} cargos`;
    $("catalog").innerHTML = visibles.map(t => {
        const gente = personasDe(t).filter(a => !texto || a.nombre.toLowerCase().includes(texto) || `${t.nombre} ${t.cargoOficial}`.toLowerCase().includes(texto));
        return `<article class="card">
            <h3>${esc(t.nombre)}
                ${t.asignableAudiencia ? '<span class="badge ok">Asiste a audiencias</span>' : '<span class="badge">Gestión de la oficina</span>'}
                ${t.requeridoEnAudiencia ? '<span class="badge warn">Obligatorio en toda audiencia</span>' : ""}</h3>
            <p><b>${esc(t.seccion)}</b> · ${esc(t.cargoOficial)}</p>
            <p>${esc(t.descripcion)}</p>
            <ul>${t.funciones.map(f => `<li>${esc(f)}</li>`).join("")}</ul>
            <p class="source">${esc(t.fuente || "")}</p>
            <h3>Personal (${gente.length})</h3>
            <ul class="people-list">${gente.map(a => `<li>${esc(a.nombre)} <span class="role">· ${esc(nombreDe(cat.distritos, a.distritoJudicial))}
                ${a.estadoLaboral !== "ACTIVO" ? `· <span class="badge warn">${esc(nombreDe(cat.estadosLaborales, a.estadoLaboral))}</span>` : t.asignableAudiencia ? `· ${carga.get(a.cedula) || 0} esta semana` : ""}</span></li>`).join("")
                || '<li class="role">Ninguno registrado.</li>'}</ul>
            ${yo.rol === "ADMINISTRADOR" ? `<a class="link" href="participantes.html?nuevo=AUXILIAR&tipo=${esc(t.codigo)}">+ Agregar ${esc(t.nombre.toLowerCase())}</a>` : ""}
        </article>`;
    }).join("") || '<p class="empty">Nada coincide con la búsqueda.</p>';
}

["search", "districtFilter", "onlyActive", "kindFilter"].forEach(id => $(id).addEventListener("input", () => sesion.then(dibujar)));
cargar().catch(mostrarError);
