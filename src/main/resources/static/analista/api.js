/* =========================================
   SENTINELABANK - PORTAL DO ANALISTA
   COMUNICAÇÃO COM O BACKEND
   ========================================= */

const API = (() => {

    /* 1. CONFIGURAÇÃO */

    const BASE_URL = "";

    const CHAVE_TOKEN = "sentinela_analista_token";


    /* 2. AUTENTICAÇÃO JWT */

    function salvarToken(token) {
        sessionStorage.setItem(CHAVE_TOKEN, token);
    }

    function obterToken() {
        return sessionStorage.getItem(CHAVE_TOKEN);
    }

    function removerToken() {
        sessionStorage.removeItem(CHAVE_TOKEN);
    }

    function estaAutenticado() {
        return Boolean(obterToken());
    }


    /* 3. FUNÇÃO PRINCIPAL DE REQUISIÇÕES */

    async function requisicao(
        endpoint,
        metodo = "GET",
        corpo = null,
        autenticado = true
    ) {

        const headers = {
            "Accept": "application/json"
        };

        const token = obterToken();

        if (autenticado) {

            if (!token) {
                throw new Error("Faça login para continuar.");
            }

            headers["Authorization"] = "Bearer " + token;
        }

        const configuracao = {
            method: metodo,
            headers: headers,
            cache: "no-store"
        };

        if (corpo !== null) {

            headers["Content-Type"] = "application/json";

            configuracao.body = JSON.stringify(corpo);
        }

        let resposta;

        try {

            resposta = await fetch(
                BASE_URL + endpoint,
                configuracao
            );

        } catch (erro) {

            throw new Error(
                "Não foi possível conectar ao servidor."
            );
        }

        const texto = await resposta.text();

        let resultado = null;

        if (texto) {

            try {
                resultado = JSON.parse(texto);
            } catch {
                resultado = null;
            }
        }

        if (resposta.status === 401) {

            if (autenticado) {

                removerToken();

                throw new Error(
                    "Sessão expirada ou inválida. Faça login novamente."
                );
            }

            throw new Error("E-mail ou senha inválidos.");
        }

        if (resposta.status === 403) {

            throw new Error(
                "Você não possui permissão para esta operação."
            );
        }

        if (!resposta.ok) {

            throw new Error(
                resultado?.mensagem
                || resultado?.detail
                || resultado?.message
                || "Erro na operação: " + resposta.status
            );
        }

        if (resposta.status === 204) {
            return null;
        }

        if (resultado === null) {

            throw new Error(
                "O servidor retornou uma resposta inesperada."
            );
        }

        // O backend utiliza ResultModel:
        // status, mensagem e dados.

        if (Object.hasOwn(resultado, "dados")) {
            return resultado.dados;
        }

        return resultado;
    }


    /* 4. LOGIN E LOGOUT */

    async function login(email, senha) {

        const resultado = await requisicao(
            "/auth/login",
            "POST",
            { email, senha },
            false
        );

        if (!resultado?.token) {

            throw new Error(
                "Token de autenticação não recebido."
            );
        }

        salvarToken(resultado.token);

        return resultado;
    }

    function logout() {
        removerToken();
    }


    /* 5. PARÂMETROS DE FILTROS */

    function criarParametros(filtros = {}) {

        const parametros = new URLSearchParams();

        Object.entries(filtros).forEach(([chave, valor]) => {

            if (
                valor === null
                || valor === undefined
                || valor === ""
            ) {
                return;
            }

            if (Array.isArray(valor)) {

                valor.forEach(item => {
                    parametros.append(chave, item);
                });

            } else {

                parametros.append(chave, valor);
            }
        });

        const consulta = parametros.toString();

        return consulta ? "?" + consulta : "";
    }


    /* 6. CONTAS */

    function listarContas(ativo = null) {

        return requisicao(
            "/contas" + criarParametros({ ativo })
        );
    }

    function buscarConta(id) {

        return requisicao(
            "/contas/" + encodeURIComponent(id)
        );
    }


    /* 7. TRANSAÇÕES */

    function listarTransacoes(filtros = {}) {

        return requisicao(
            "/transacoes" + criarParametros(filtros)
        );
    }

    function buscarTransacao(id) {

        return requisicao(
            "/transacoes/" + encodeURIComponent(id)
        );
    }

    function listarTransacoesPorConta(
        contaId,
        filtros = {}
    ) {

        return requisicao(
            "/transacoes/conta/"
            + encodeURIComponent(contaId)
            + criarParametros(filtros)
        );
    }


    /* 8. ALERTAS */

    function listarAlertas() {

        return requisicao("/alertas");
    }

    function listarAlertasPorConta(contaId) {

        return requisicao(
            "/alertas/conta/"
            + encodeURIComponent(contaId)
        );
    }

    function visualizarAlerta(id) {

        return requisicao(
            "/alertas/"
            + encodeURIComponent(id)
            + "/visualizar",
            "PATCH"
        );
    }


    /* 9. INVESTIGAÇÕES */

    function listarInvestigacoes() {

        return requisicao("/investigacoes");
    }

    function buscarInvestigacao(id) {

        return requisicao(
            "/investigacoes/" + encodeURIComponent(id)
        );
    }

    function abrirInvestigacao(
        titulo,
        descricao,
        transacaoIds
    ) {

        return requisicao(
            "/investigacoes",
            "POST",
            {
                titulo,
                descricao,
                transacaoIds
            }
        );
    }

    function iniciarInvestigacao(id) {

        return requisicao(
            "/investigacoes/"
            + encodeURIComponent(id)
            + "/iniciar",
            "PATCH"
        );
    }

    function concluirInvestigacao(id, parecer) {

        return requisicao(
            "/investigacoes/"
            + encodeURIComponent(id)
            + "/concluir",
            "PATCH",
            { parecer }
        );
    }


    /* 10. RELATÓRIOS */

    function buscarRelatorio(id) {

        return requisicao(
            "/investigacoes/"
            + encodeURIComponent(id)
            + "/relatorio"
        );
    }


    /* 11. DASHBOARD */

    function buscarDashboard(
        contaIds,
        inicio = null,
        fim = null
    ) {

        if (!Array.isArray(contaIds) || !contaIds.length) {

            throw new Error(
                "Selecione pelo menos uma conta."
            );
        }

        return requisicao(
            "/dashboards/conjunto"
            + criarParametros({
                contaIds,
                inicio,
                fim
            })
        );
    }


    /* 12. FUNÇÕES DISPONÍVEIS PARA O FRONT-END */

    return {

        login,
        logout,
        obterToken,
        estaAutenticado,

        listarContas,
        buscarConta,

        listarTransacoes,
        buscarTransacao,
        listarTransacoesPorConta,

        listarAlertas,
        listarAlertasPorConta,
        visualizarAlerta,

        listarInvestigacoes,
        buscarInvestigacao,
        abrirInvestigacao,
        iniciarInvestigacao,
        concluirInvestigacao,

        buscarRelatorio,
        buscarDashboard

    };

})();