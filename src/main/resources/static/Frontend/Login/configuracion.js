// Configuración: preferencias locales y cambio de contraseña.
const prefsForm = $("prefsForm");
const casillas = ["finDeSemana", "contador", "compacta"];

function mostrarPrefs() {
    const prefs = leerPrefs();
    prefsForm.elements.duracion.value = prefs.duracion;
    prefsForm.elements.sala.value = prefs.sala;
    casillas.forEach(c => (prefsForm.elements[c].checked = prefs[c]));
    document.body.classList.toggle("compact", prefs.compacta);
}

function guardarPrefs(prefs, mensaje) {
    try {
        localStorage.setItem("opa.prefs", JSON.stringify(prefs));
    } catch (e) {
        return toast("Este navegador no permite guardar preferencias.", true);
    }
    mostrarPrefs();

// Cuenta con clave temporal: se obliga a cambiarla antes de usar el sistema
if (new URLSearchParams(location.search).get("cambiarClave") === "1") {
    $("subtitle").textContent = "Su clave es temporal: debe cambiarla para continuar.";
    $("subtitle").classList.add("form-error");
    $("passwordForm").elements.actual.focus();
}
    actualizarMenu().catch(mostrarError);
    toast(mensaje);
}

prefsForm.addEventListener("submit", e => {
    e.preventDefault();
    const campos = prefsForm.elements;
    const prefs = { duracion: Number(campos.duracion.value), sala: campos.sala.value.trim() };
    casillas.forEach(c => (prefs[c] = campos[c].checked));
    guardarPrefs(prefs, "Preferencias guardadas.");
});
$("resetPrefs").addEventListener("click", () => guardarPrefs(PREFS_BASE, "Preferencias restablecidas."));

$("passwordForm").addEventListener("submit", async e => {
    e.preventDefault();
    const form = e.target;
    const { actual, nueva, repetir } = form.elements;
    $("formError").textContent = "";
    if (nueva.value !== repetir.value) {
        $("formError").textContent = "Las contraseñas nuevas no coinciden.";
        return;
    }
    try {
        await api("/api/cuenta/password", "PUT", { actual: actual.value, nueva: nueva.value });
        form.reset();
        toast("Contraseña actualizada.");
        const perfil = await api("/api/me");
        if (new URLSearchParams(location.search).get("cambiarClave") === "1") {
            setTimeout(() => (window.location.href = paginaInicio(perfil)), 900);
        }
    } catch (error) {
        $("formError").textContent = error.message;
    }
});

mostrarPrefs();
