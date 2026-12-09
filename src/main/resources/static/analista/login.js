const form = document.getElementById("form-login");
const campoEmail = document.getElementById("email");
const campoSenha = document.getElementById("senha");
const mensagemErro = document.getElementById("mensagem-erro");
const textoErro = document.getElementById("texto-erro");
const mostrarSenha = document.getElementById("mostrar-senha");

const tema = localStorage.getItem("sentinela_analista_tema") || "light";

document.documentElement.dataset.theme = tema;

mostrarSenha.addEventListener("click", () => {
    const visivel = campoSenha.type === "password";

    campoSenha.type = visivel ? "text" : "password";

    mostrarSenha.setAttribute("aria-pressed", String(visivel));

    mostrarSenha.setAttribute(
        "aria-label",
        visivel ? "Ocultar senha" : "Mostrar senha"
    );

    mostrarSenha.innerHTML = visivel
        ? '<i data-lucide="eye-off"></i>'
        : '<i data-lucide="eye"></i>';

    window.lucide?.createIcons();
});

form.addEventListener("submit", evento => {
    evento.preventDefault();

    mensagemErro.hidden = true;

    const email = campoEmail.value.trim().toLowerCase();
    const senha = campoSenha.value;

    if (email !== "analista@sentinela.com" || senha !== "Sentinela123") {
        textoErro.textContent = "E-mail ou senha inválidos.";
        mensagemErro.hidden = false;
        return;
    }

    sessionStorage.setItem(
        "sentinela_analista_token",
        "demonstracao"
    );

    sessionStorage.setItem(
        "sentinela_analista_nome",
        "Thayna"
    );

    sessionStorage.setItem(
        "sentinela_analista_email",
        email
    );

    window.location.replace("index.html");
});

window.lucide?.createIcons();