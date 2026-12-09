const formulario = document.getElementById("form-login");
const campoEmail = document.getElementById("email");
const campoSenha = document.getElementById("senha");
const botaoLogin = document.getElementById("btn-login");
const textoBotao = document.getElementById("texto-botao");
const botaoSenha = document.getElementById("mostrar-senha");
const mensagemErro = document.getElementById("mensagem-erro");
const textoErro = document.getElementById("texto-erro");

function atualizarIcones() {
    if (window.lucide) {
        lucide.createIcons({
            attrs: {
                "aria-hidden": "true"
            }
        });
    }
}

botaoSenha.addEventListener("click", () => {
    const mostrar = campoSenha.type === "password";

    campoSenha.type = mostrar ? "text" : "password";

    botaoSenha.setAttribute(
        "aria-label",
        mostrar ? "Ocultar senha" : "Mostrar senha"
    );

    botaoSenha.setAttribute(
        "aria-pressed",
        String(mostrar)
    );

    botaoSenha.innerHTML = mostrar
        ? '<i data-lucide="eye-off"></i>'
        : '<i data-lucide="eye"></i>';

    atualizarIcones();
});

function exibirErro(mensagem) {
    textoErro.textContent = mensagem;
    mensagemErro.hidden = false;
}

function limparErro() {
    mensagemErro.hidden = true;
    textoErro.textContent = "";
}

campoEmail.addEventListener("input", limparErro);
campoSenha.addEventListener("input", limparErro);

function carregando(estado) {
    botaoLogin.disabled = estado;
    campoEmail.disabled = estado;
    campoSenha.disabled = estado;
    botaoSenha.disabled = estado;

    textoBotao.textContent = estado
        ? "Entrando..."
        : "Entrar";

    formulario.setAttribute(
        "aria-busy",
        String(estado)
    );
}

function decodificarToken(token) {
    try {
        const partes = token.split(".");

        if (partes.length !== 3) {
            throw new Error();
        }

        const base64 = partes[1]
            .replace(/-/g, "+")
            .replace(/_/g, "/");

        const preenchido = base64.padEnd(
            Math.ceil(base64.length / 4) * 4,
            "="
        );

        const bytes = Uint8Array.from(
            atob(preenchido),
            caractere => caractere.charCodeAt(0)
        );

        return JSON.parse(
            new TextDecoder().decode(bytes)
        );

    } catch {
        throw new Error("Token de acesso inválido.");
    }
}

formulario.addEventListener("submit", async evento => {
    evento.preventDefault();

    limparErro();

    const email = campoEmail.value.trim();
    const senha = campoSenha.value;

    if (!email || !senha) {
        exibirErro("Informe seu e-mail e sua senha.");
        return;
    }

    carregando(true);

    try {
        const resultado = await API.login(email, senha);

        const dadosToken = decodificarToken(resultado.token);

        if (dadosToken.perfil !== "ANALISTA") {
            throw new Error(
                "Acesso exclusivo para analistas."
            );
        }

        if (!dadosToken.exp ||
            dadosToken.exp * 1000 <= Date.now()) {
            throw new Error(
                "Token de acesso expirado."
            );
        }

        const nome = dadosToken.nome
            ?? resultado.nome
            ?? "Analista";

        sessionStorage.setItem(
            "sentinela_analista_nome",
            nome
        );

        sessionStorage.setItem(
            "sentinela_analista_email",
            dadosToken.sub || email
        );

        window.location.replace("index.html");

    } catch (erro) {
        API.logout();

        sessionStorage.removeItem(
            "sentinela_analista_nome"
        );

        sessionStorage.removeItem(
            "sentinela_analista_email"
        );

        exibirErro(
            erro.message || "Não foi possível realizar o login."
        );

    } finally {
        carregando(false);
    }
});

atualizarIcones();