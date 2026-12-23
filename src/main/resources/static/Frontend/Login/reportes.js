// Reportes: cifras, distribuciones por periodo, CSV e impresión.
let causas = [];
let cat = { etapas: [] };
let audiencias = [];

function enPeriodo() {
    const desde = $("from").value;
    const hasta = $("to").value;
    return audiencias.filter(a => (!desde || a.fecha >= desde) && (!hasta || a.fecha <= hasta));
}

function barras(id, lista, clave) {
    const conteo = {};
    lista.forEach(x => { const k = clave(x) || "Sin dato"; conteo[k] = (conteo[k] || 0) + 1; });
    $(id).innerHTML = Object.entries(conteo).sort((a, b) => b[1] - a[1]).map(([nombre, n]) => {
        const porcentaje = Math.round(n / lista.length * 100);
        return `<div class="bar-row"><div class="bar-label"><span>${esc(nombre)}</span><span>${n} · ${porcentaje}%</span></div>
            <div class="bar-track"><div class="bar-fill" style="width:${porcentaje}%"></div></div></div>`;
    }).join("") || '<p class="empty">Sin datos.</p>';
}

function dibujar() {
    const lista = enPeriodo();
    const confirmadas = lista.filter(a => a.estado === "CONFIRMADA" || a.estado === "REALIZADA").length;
    const horas = lista.filter(a => a.estado !== "CANCELADA" && a.estado !== "SUSPENDIDA").reduce((total, a) => total + a.duracion, 0) / 60;
    $("stats").innerHTML = [
        ["Total de causas", causas.length],
        ["Audiencias del periodo", lista.length],
        ["Confirmadas o realizadas", lista.length ? Math.round(confirmadas / lista.length * 100) + "%" : "—"],
        ["Suspendidas o canceladas", lista.filter(a => a.estado === "SUSPENDIDA" || a.estado === "CANCELADA").length],
        ["Horas programadas", horas.toFixed(1)]
    ].map(([texto, n]) => `<div class="card stat"><span>${texto}</span><strong>${n}</strong></div>`).join("");

    barras("byMatter", causas, c => nombreDe(cat.etapas, c.etapa));
    barras("byState", lista, a => nombreDe(cat.estadosAudiencia, a.estado));
    const vivas = lista.filter(a => a.estado !== "CANCELADA");
    const juecesLista = vivas.flatMap(a => (a.jueces || []).map(j => ({ nombre: j.nombre })));
    barras("byJudge", juecesLista, j => j.nombre);
    barras("byRoom", vivas, a => "Sala " + a.sala);
    barras("byType", lista, a => a.tipoNombre);
    barras("byStage", lista, a => nombreDe(cat.etapas, a.etapa));
}

$("csvCases").addEventListener("click", () => descargarCSV("reporte-causas.csv",
    [["Expediente", "Partes", "Delito", "Etapa", "Distrito", "Imputado detenido", "Estado"],
     ...causas.map(c => [c.numero, c.titulo, c.delito, nombreDe(cat.etapas, c.etapa), nombreDe(cat.distritos, c.distritoJudicial), c.imputadoDetenido ? "Sí" : "No", bonito(c.estado)])]));
$("csvHearings").addEventListener("click", () => descargarCSV("reporte-audiencias.csv",
    [["Fecha", "Hora", "Minutos", "Expediente", "Tipo de audiencia", "Jueces", "Auxiliares", "Fiscal", "Defensor", "Sala", "Estado"],
     ...enPeriodo().map(a => [a.fecha, hora(a.hora), a.duracion, a.causa, a.tipoNombre, (a.jueces || []).map(j => j.nombre).join(" / "),
         (a.auxiliares || []).map(x => x.nombre).join(" / "), a.fiscal ? a.fiscal.nombre : "", a.defensor ? a.defensor.nombre : "", a.sala, nombreDe(cat.estadosAudiencia, a.estado)])]));
$("printBtn").addEventListener("click", () => window.print());
$("clear").addEventListener("click", () => { $("from").value = $("to").value = ""; dibujar(); });
["from", "to"].forEach(id => $(id).addEventListener("change", dibujar));

Promise.all([api("/api/causas"), api("/api/audiencias"), catalogos()])
    .then(([c, a, k]) => { causas = c; audiencias = a; cat = k; dibujar(); })
    .catch(mostrarError);
