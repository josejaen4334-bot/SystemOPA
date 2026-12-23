// Guía del SPA: resumen del Sistema Penal Acusatorio panameño, armado con los mismos catálogos que usa el sistema.
let cat;
const PESTANAS = [["etapas", "Etapas del proceso"], ["audiencias", "Tipos de audiencia"], ["jueces", "Jueces"], ["oficina", "Oficina Judicial"],
    ["reglas", "Reglas de la agenda"], ["distritos", "Distritos y fuentes"]];
let activa = "etapas";

const REGLAS = [
    ["Sala", "Una sala no puede tener dos audiencias que se traslapen en el tiempo. Dos audiencias que solo se tocan (una termina a las 9:00 y otra empieza a las 9:00) no chocan."],
    ["Juez", "Un juez no puede estar en dos audiencias a la vez. En un tribunal de juicio (3 jueces) cada integrante se valida por separado."],
    ["Auxiliar", "Ningún auxiliar (de sala, ayudante, seguridad, intérprete…) puede atender dos audiencias traslapadas. Toda audiencia necesita un Auxiliar de Sala; en las comarcas, un Oficial Mayor o Escribiente."],
    ["Fiscal y defensor", "Tampoco pueden estar en dos audiencias a la vez."],
    ["Competencia", "El tipo de juez debe corresponder al tipo de audiencia (por ejemplo, solo un Juez de Garantías preside una formulación de imputación) y la cantidad de jueces debe ser la que exige la ley."],
    ["Imparcialidad", "El juez que conoció la investigación no preside la audiencia de acusación ni integra el tribunal de juicio (CPP, principio de imparcialidad)."],
    ["Sala de jurados", "El juicio con jurado solo se agenda en una sala de jurados."],
    ["Personal activo", "Solo personal con estado laboral «Activo» se puede asignar. Jubilados, suspendidos o con licencia quedan fuera."],
    ["Estados", "Pendiente, Confirmada y Realizada ocupan sala y personal. Suspendida y Cancelada los liberan. Reactivar una audiencia suspendida vuelve a validar los cruces."],
    ["Advertencias", "Fuera de horario (08:00 a 17:00), fines de semana, feriados, plazo legal excedido, poca anticipación, falta de fiscal o defensor, imputado detenido sin agente de seguridad, distrito distinto y duración atípica. Se pueden guardar confirmando."]
];

function dibujar() {
    $("tabs").innerHTML = PESTANAS.map(([id, texto]) => `<button type="button" class="${id === activa ? "on" : ""}" data-tab="${id}">${esc(texto)}</button>`).join("");
    const caja = $("guia");
    if (activa === "etapas") {
        caja.innerHTML = `<div class="catalog">${cat.etapas.map(e => `<article class="card"><h3><span class="badge etapa-${esc(e.codigo)}">${esc(e.nombre)}</span></h3>
            <p>${esc(e.descripcion)}</p><ul>${cat.tiposAudiencia.filter(t => t.etapa === e.codigo).map(t => `<li>${esc(t.nombre)}</li>`).join("")}</ul></article>`).join("")}</div>`;
    } else if (activa === "audiencias") {
        caja.innerHTML = `<div class="card table-wrap"><table class="data"><thead><tr><th>Audiencia</th><th>Etapa</th><th>Duración</th><th>Plazo</th><th>Jueces</th><th>Quién la preside</th><th>Fundamento</th></tr></thead><tbody>
            ${cat.tiposAudiencia.map(t => `<tr><td><b>${esc(t.nombre)}</b><div class="cell-parties">${esc(t.descripcion)}</div></td>
            <td><span class="badge etapa-${esc(t.etapa)}">${esc(nombreDe(cat.etapas, t.etapa))}</span></td><td>${t.duracionMin} min</td>
            <td>${t.plazoMaxDias != null ? "hasta " + t.plazoMaxDias + " d" : "—"}${t.urgente ? ' <span class="badge bad">Urgente</span>' : ""}</td>
            <td>${t.juecesRequeridos}</td><td>${t.tiposJuez.map(c => esc(nombreDe(cat.tiposJuez, c))).join(", ")}</td><td class="cell-parties">${esc(t.fundamento || "")}</td></tr>`).join("")}</tbody></table></div>`;
    } else if (activa === "jueces") {
        caja.innerHTML = `<div class="catalog">${cat.tiposJuez.map(t => `<article class="card"><h3>${esc(t.nombre)} <span class="badge">${t.colegiado ? "Tribunal de " + t.integrantes : "Juez único"}</span></h3>
            <p>${esc(t.descripcion)}</p><ul>${t.competencia.map(c => `<li>${esc(c)}</li>`).join("")}</ul><p class="source">${esc(t.fundamento || "")}</p></article>`).join("")}</div>`;
    } else if (activa === "oficina") {
        caja.innerHTML = `<div class="catalog">${cat.tiposAuxiliar.map(t => `<article class="card"><h3>${esc(t.nombre)}
            ${t.asignableAudiencia ? '<span class="badge ok">Asiste a audiencias</span>' : '<span class="badge">Gestión</span>'}</h3>
            <p><b>${esc(t.seccion)}</b></p><p>${esc(t.descripcion)}</p><ul>${t.funciones.map(f => `<li>${esc(f)}</li>`).join("")}</ul><p class="source">${esc(t.fuente || "")}</p></article>`).join("")}</div>`;
    } else if (activa === "reglas") {
        caja.innerHTML = `<div class="card"><h2>Lo que el sistema valida antes de guardar una audiencia</h2><ul>${REGLAS.map(([t, d]) => `<li><b>${esc(t)}.</b> ${esc(d)}</li>`).join("")}</ul>
            <p class="hint">Horario de audiencias: ${esc(cat.horario.inicio)} a ${esc(cat.horario.fin)}. Las audiencias urgentes (legalización de aprehensión, hábeas corpus…) se atienden en turno de disponibilidad también de noche y en fines de semana.</p></div>`;
    } else {
        caja.innerHTML = `<div class="card table-wrap"><table class="data"><thead><tr><th>Distrito judicial</th><th>Provincias y comarcas</th><th>SPA vigente desde</th></tr></thead><tbody>
            ${cat.distritos.map(d => `<tr><td>${esc(d.nombre)}</td><td>${esc(d.provincias.join(", "))}</td><td>${esc(d.implementacion)}</td></tr>`).join("")}</tbody></table></div>
            <div class="card" style="margin-top:1rem"><h2>Fuentes</h2><ul>${cat.fuentes.map(f => `<li><a href="${esc(f.url)}" target="_blank" rel="noopener noreferrer">${esc(f.titulo)}</a></li>`).join("")}</ul></div>`;
    }
}

$("tabs").addEventListener("click", e => { if (e.target.dataset.tab) { activa = e.target.dataset.tab; dibujar(); } });
catalogos().then(c => { cat = c; dibujar(); }).catch(mostrarError);
