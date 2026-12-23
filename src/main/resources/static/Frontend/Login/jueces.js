// Jueces y tribunales: tipos de juez del SPA y quiénes los ocupan, con su carga de la semana.
let cat, jueces = [], carga = new Map();

async function cargar() {
    cat = await catalogos();
    const lunes = lunesDe(new Date());
    const [lista, audiencias, yo] = await Promise.all([
        directorio({ rol: "JUEZ", activos: false }),
        api(`/api/audiencias?desde=${isoFecha(lunes)}&hasta=${isoFecha(sumarDias(lunes, 6))}`), sesion]);
    jueces = lista;
    carga = new Map();
    audiencias.filter(a => !["CANCELADA", "SUSPENDIDA"].includes(a.estado))
        .forEach(a => a.jueces.forEach(j => carga.set(j.cedula, (carga.get(j.cedula) || 0) + 1)));
    $("districtFilter").innerHTML = opciones(cat.distritos, $("districtFilter").value, "Todos los distritos");
    $("addJuez").hidden = yo.rol !== "ADMINISTRADOR";
    dibujar(yo);
}

function dibujar(yo) {
    const texto = $("search").value.trim().toLowerCase();
    const distrito = $("districtFilter").value, soloActivos = $("onlyActive").checked;
    const visibles = jueces.filter(j => `${j.nombre} ${j.cedula}`.toLowerCase().includes(texto)
        && (!distrito || j.distritoJudicial === distrito) && (!soloActivos || j.estadoLaboral === "ACTIVO"));
    $("subtitle").textContent = `${visibles.length} jueces en ${cat.tiposJuez.length} tipos de juez del SPA`;
    $("catalog").innerHTML = cat.tiposJuez.map(t => {
        const gente = visibles.filter(j => j.tipoJuez === t.codigo);
        return `<article class="card">
            <h3>${esc(t.nombre)} ${t.colegiado ? `<span class="badge">Tribunal de ${t.integrantes}</span>` : '<span class="badge">Juez único</span>'}</h3>
            <p>${esc(t.descripcion)}</p>
            <ul>${t.competencia.map(c => `<li>${esc(c)}</li>`).join("")}</ul>
            <p class="source">${esc(t.fundamento || "")}</p>
            <h3>Personal (${gente.length})</h3>
            <ul class="people-list">${gente.map(j => `<li>${esc(j.nombre)} <span class="role">· ${esc(nombreDe(cat.distritos, j.distritoJudicial))}
                ${j.estadoLaboral !== "ACTIVO" ? `· <span class="badge warn">${esc(nombreDe(cat.estadosLaborales, j.estadoLaboral))}</span>` : `· ${carga.get(j.cedula) || 0} esta semana`}</span></li>`).join("")
                || '<li class="role">Ninguno registrado.</li>'}</ul>
            ${yo.rol === "ADMINISTRADOR" ? `<a class="link" href="participantes.html?nuevo=JUEZ&tipo=${esc(t.codigo)}">+ Agregar ${esc(t.nombre.toLowerCase())}</a>` : ""}
        </article>`;
    }).join("");
}

["search", "districtFilter", "onlyActive"].forEach(id => $(id).addEventListener("input", () => sesion.then(dibujar)));
cargar().catch(mostrarError);
