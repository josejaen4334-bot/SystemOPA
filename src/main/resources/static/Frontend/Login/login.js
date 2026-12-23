document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("loginForm");
    const cedulaInput = document.getElementById("cedula");
    const passwordInput = document.getElementById("password");
    const togglePasswordBtn = document.getElementById("togglePassword");
    const eyeOpen = document.getElementById("eyeOpen");
    const eyeClosed = document.getElementById("eyeClosed");
    const errorBox = document.getElementById("errorBox");
    const errorText = document.getElementById("errorText");
    const submitBtn = document.getElementById("submitBtn");
    const submitContent = document.getElementById("submitContent");

    // Mostrar / ocultar contraseña
    togglePasswordBtn.addEventListener("click", function () {
        const isPassword = passwordInput.type === "password";
        passwordInput.type = isPassword ? "text" : "password";
        eyeOpen.style.display = isPassword ? "none" : "block";
        eyeClosed.style.display = isPassword ? "block" : "none";
        togglePasswordBtn.setAttribute(
            "aria-label",
            isPassword ? "Ocultar contraseña" : "Mostrar contraseña"
        );
    });

    function showError(message) {
        errorText.textContent = message;
        errorBox.style.display = "flex";
    }

    function hideError() {
        errorBox.style.display = "none";
        errorText.textContent = "";
    }

    function setLoading(isLoading) {
        submitBtn.disabled = isLoading;
        if (isLoading) {
            submitContent.innerHTML = `
        <svg width="16" height="16" viewBox="0 0 16 16" fill="none" class="spinner">
          <circle cx="8" cy="8" r="6" stroke="rgba(154,163,175,0.4)" stroke-width="2" />
          <path d="M8 2A6 6 0 0 1 14 8" stroke="#9aa3af" stroke-width="2" stroke-linecap="round" />
        </svg>
        Verificando credenciales...
      `;
        } else {
            submitContent.innerHTML = `
        <svg width="14" height="14" viewBox="0 0 14 14" fill="none">
          <rect x="1" y="6" width="9" height="7" rx="1.2" stroke="#060d1a" stroke-width="1.4" />
          <path d="M3.5 6V4.5C3.5 2.843 4.843 1.5 6.5 1.5H7.5C9.157 1.5 10.5 2.843 10.5 4.5V6" stroke="#060d1a" stroke-width="1.4" stroke-linecap="round" />
        </svg>
        Ingresar al Sistema
      `;
        }
    }

    form.addEventListener("submit", function (e) {
        e.preventDefault();
        hideError();

        const cedula = cedulaInput.value.trim();
        const password = passwordInput.value; // no se recorta: las claves pueden llevar espacios

        if (!cedula || !password) {
            showError("Debe completar todos los campos obligatorios.");
            return;
        }

        setLoading(true);

        // Mismo origen que la página (no hay URL fija) + token CSRF leído de la cookie
        fetch("/api/login", {
            method: "POST",
            credentials: "same-origin",
            headers: {
                "Content-Type": "application/json",
                "X-XSRF-TOKEN": getCookie("XSRF-TOKEN")
            },
            body: JSON.stringify({ cedula, password })
        })
            .then(async response => {
                if (response.status === 429) {
                    throw new Error("Demasiados intentos fallidos. Espere unos minutos e intente de nuevo.");
                }
                if (!response.ok) {
                    throw new Error("Credenciales no válidas. Verifique su cédula y contraseña.");
                }
                return response.json();
            })
            .then(perfil => {
                // Gestión (administrador y coordinador) va al panel; el resto, a su propia agenda
                const gestion = perfil.rol === "ADMINISTRADOR" || perfil.rol === "COORDINADOR";
                if (perfil.debeCambiarClave) {
                    window.location.href = "configuracion.html?cambiarClave=1";
                } else {
                    window.location.href = gestion ? "panel.html" : "mi-agenda.html";
                }
            })
            .catch((error) => {
                setLoading(false);
                showError(error.message || "No se pudo iniciar sesión.");
            });
    });
});

function getCookie(name) {
    const match = document.cookie.match(new RegExp("(?:^|; )" + name + "=([^;]*)"));
    return match ? decodeURIComponent(match[1]) : "";
}
