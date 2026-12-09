/* =========================================
   SENTINELABANK - LOGIN DO ANALISTA
   ========================================= */

const formulario = document.getElementById("form-login");

const campoEmail = document.getElementById("email");

const campoSenha = document.getElementById("senha");

const botaoLogin = document.getElementById("btn-login");

const textoBotao = document.getElementById("texto-botao");

const botaoSenha = document.getElementById("mostrar-senha");

const mensagemErro = document.getElementById("mensagem-erro");

const textoErro = document.getElementById("texto-erro");


/* 1. ATUALIZAR ÍCONES */

function atualizarIcones() {

    if (window.lucide) {

        lucide.createIcons({
            attrs: {
                "aria-hidden": "true"
            }
        });

    }
}


/* 2. MOSTRAR OU OCULTAR SENHA */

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


/* 3. EXIBIR MENSAGEM DE ERRO */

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


/* 4. ESTADO DE CARREGAMENTO */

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


/* 5. REALIZAR LOGIN */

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

        // Validação visual do perfil.
        // A autorização real deve ser feita pelo backend.

        const perfil = resultado.perfil
            ?? resultado.usuario?.perfil
            ?? resultado.analista?.perfil;

        if (perfil !== "ANALISTA") {

            API.logout();

            throw new Error(
                "Não foi possível confirmar o perfil de analista."
            );

        }

        const nome = resultado.nome
            ?? resultado.usuario?.nome
            ?? resultado.analista?.nome
            ?? "Analista";

        sessionStorage.setItem(
            "sentinela_analista_nome",
            nome
        );

        window.location.replace("index.html");

    } catch (erro) {

        API.logout();

        exibirErro(
            erro.message || "Não foi possível realizar o login."
        );

    } finally {

        carregando(false);

    }

});


/* 6. INICIALIZAÇÃO */

atualizarIcones();