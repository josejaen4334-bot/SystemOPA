// Notificaciones: listar, filtrar, crear, marcar como leídas y eliminar.
let avisos = [];

async function cargar() {
    avisos = await api("/api/notificaciones");
    dibujar();
    await actualizarMenu();
}

function dibujar() {
    const filtro = $("filter").value;
    const sinLeer = avisos.filter(a => !a.leida).length;
    $("subtitle").textContent = `${sinLeer} sin leer de ${avisos.length}`;
    $("readAll").disabled = !sinLeer;
    $("notices").innerHTML = avisos
        .filter(a => !filtro || (filtro === "unread" ? !a.leida : a.tipo === filtro))
        .map(a => `<article class="card notice${a.tipo === "ALERTA" ? " alert" : ""}${a.leida ? " read" : ""}">
            <h2>${a.tipo === "ALERTA" ? "⚠ " : ""}${esc(a.titulo)}</h2>
            <p>${esc(a.mensaje)}</p>
            <small>${esc(new Date(a.fechaHora).toLocaleString("es-PA"))}</small>
            <div>
                ${a.leida ? "" : `<button class="link" data-read="${a.id}">Marcar como leída</button>`}
                <button class="link danger" data-delete="${a.id}">Eliminar</button>
            </div>
        </article>`).join("") || '<p class="empty">No hay avisos.</p>';
}

alGuardar(async datos => {
    await api("/api/notificaciones", "POST", datos);
    await cargar();
    toast("Aviso creado.");
});

$("notices").addEventListener("click", async e => {
    const { read, delete: borrar } = e.target.dataset;
    try {
        if (read) await api(`/api/notificaciones/${read}/leida`, "PUT");
        else if (borrar && confirm("¿Eliminar este aviso?")) await api("/api/notificaciones/" + borrar, "DELETE");
        else return;
        await cargar();
    } catch (error) {
        mostrarError(error);
    }
});

$("readAll").addEventListener("click", () => api("/api/notificaciones/leidas", "PUT").then(cargar).catch(mostrarError));
$("addBtn").addEventListener("click", () => abrirFormulario("Nuevo aviso", {}));
$("filter").addEventListener("change", dibujar);

cargar().catch(mostrarError);
