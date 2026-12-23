// Panel Principal: indicadores, gráfica semanal y próximas audiencias.
async function cargarPanel() {
    const [causas, audiencias, personal, salas, avisos] = await Promise.all(
        ["/api/causas", "/api/audiencias", "/api/directorio?activos=true", "/api/salas", "/api/notificaciones"].map(u => api(u)));

    const ahora = new Date();
    const hoy = isoFecha(ahora);
    const horaActual = ahora.toTimeString().slice(0, 5);
    const lunes = lunesDe(ahora);
    const dias = Array.from({ length: 7 }, (_, i) => isoFecha(sumarDias(lunes, i)));
    const semana = audiencias.filter(a => dias.includes(a.fecha) && a.estado !== "CANCELADA");

    const tarjetas = [
        ["Causas activas", causas.filter(c => c.estado === "ACTIVA").length, "causas.html"],
        ["Audiencias esta semana", semana.length, "administradores.html"],
        ["Jueces activos", personal.filter(p => p.rol === "JUEZ").length, "jueces.html"],
        ["Auxiliares activos", personal.filter(p => p.rol === "AUXILIAR").length, "auxiliares.html"],
        ["Salas disponibles", salas.filter(s => s.activa !== false).length, "salas.html"],
        ["Avisos sin leer", avisos.filter(a => !a.leida).length, "notificaciones.html"]
    ];
    $("stats").innerHTML = tarjetas.map(([texto, n, url]) =>
        `<a class="card stat" href="${url}"><span>${texto}</span><strong>${n}</strong></a>`).join("");

    // La alerta depende de los cruces reales, no de si el aviso se leyó
    const cruces = audiencias.filter(a => a.conflicto && a.fecha >= dias[0]);
    $("conflictBanner").hidden = !cruces.length;
    if (cruces.length) {
        $("conflictBanner").innerHTML = `<span>🛑 ${cruces.length === 1 ? "Hay 1 conflicto" : "Hay " + cruces.length + " conflictos"} de horario. ${esc(cruces[0].conflicto)}</span>
            <a href="administradores.html?semana=${cruces[0].fecha}">Revisar en la agenda →</a>`;
    }

    const nombres = ["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"];
    const conteo = dias.map(d => semana.filter(a => a.fecha === d).length);
    const maximo = Math.max(1, ...conteo);
    $("chart").innerHTML = conteo.map((n, i) => `<div class="chart-day">
        <span>${n}</span><div class="chart-bar" style="height:${n / maximo * 75}%"></div><span>${nombres[i]}</span></div>`).join("");

    const proximas = audiencias
        .filter(a => a.estado !== "CANCELADA" && a.estado !== "SUSPENDIDA")
        .filter(a => a.fecha > hoy || (a.fecha === hoy && hora(a.hora) >= horaActual))
        .slice(0, 5);
    $("upcoming").innerHTML = proximas.map(a => `<li><b>${hora(a.hora)}</b> · ${esc(a.tipoNombre || a.titulo)}
        <small>${esc(fechaLarga(a.fecha))} · ${esc(a.causa)} · Sala ${esc(a.sala)}${a.juez ? " · " + esc(a.juez) : ""}</small></li>`).join("")
        || '<li class="empty">No hay audiencias próximas.</li>';
}
cargarPanel().catch(mostrarError);
