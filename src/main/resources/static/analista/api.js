const API = (() => {
    const CHAVE_TOKEN = "sentinela_analista_token";
    const obterToken = () => sessionStorage.getItem(CHAVE_TOKEN);
    const estaAutenticado = () => Boolean(obterToken());

    function logout() {
        sessionStorage.removeItem(CHAVE_TOKEN);
        sessionStorage.removeItem("sentinela_analista_nome");
    }

    async function requisicao(
        endpoint,
        metodo = "GET",
        corpo = null,
        autenticado = true
    ) {
        const headers = {
            Accept: "application/json"
        };

        if (autenticado) {
            const token = obterToken();

            if (!token) {
                throw new Error("Faça login para continuar.");
            }

            headers.Authorization = "Bearer " + token;
        }

        const config = {
            method: metodo,
            headers,
            cache: "no-store"
        };

        if (corpo !== null) {
            headers["Content-Type"] = "application/json";
            config.body = JSON.stringify(corpo);
        }

        let resposta;

        try {
            resposta = await fetch(endpoint, config);
        } catch {
            throw new Error(
                "Não foi possível conectar ao servidor."
            );
        }

        let resultado = null;

        try {
            resultado = JSON.parse(await resposta.text());
        } catch {}

        if (resposta.status === 401) {
            if (autenticado) {
                logout();
                throw new Error("Sessão expirada ou inválida.");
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

        return Object.hasOwn(resultado, "dados")
            ? resultado.dados
            : resultado;
    }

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

        sessionStorage.setItem(
            CHAVE_TOKEN,
            resultado.token
        );

        return resultado;
    }

    function criarParametros(filtros = {}) {
        const p = new URLSearchParams();

        for (const [chave, valor] of Object.entries(filtros)) {
            if (valor == null || valor === "") {
                continue;
            }

            for (const item of Array.isArray(valor) ? valor : [valor]) {
                p.append(chave, item);
            }
        }

        return p.size ? "?" + p.toString() : "";
    }

    const id = encodeURIComponent;

    return {
        login,
        logout,
        obterToken,
        estaAutenticado,

        listarContas: (ativo = null) =>
            requisicao(
                "/contas" + criarParametros({ ativo })
            ),

        buscarConta: n =>
            requisicao("/contas/" + id(n)),

        listarTransacoes: (filtros = {}) =>
            requisicao(
                "/transacoes" + criarParametros(filtros)
            ),

        buscarTransacao: n =>
            requisicao("/transacoes/" + id(n)),

        listarTransacoesPorConta: (n, filtros = {}) =>
            requisicao(
                "/transacoes/conta/"
                + id(n)
                + criarParametros(filtros)
            ),

        listarAlertas: () =>
            requisicao("/alertas"),

        listarAlertasPorConta: n =>
            requisicao("/alertas/conta/" + id(n)),

        visualizarAlerta: n =>
            requisicao(
                "/alertas/" + id(n) + "/visualizar",
                "PATCH"
            ),

        listarInvestigacoes: () =>
            requisicao("/investigacoes"),

        buscarInvestigacao: n =>
            requisicao("/investigacoes/" + id(n)),

        abrirInvestigacao: (titulo, descricao, transacaoIds) =>
            requisicao(
                "/investigacoes",
                "POST",
                { titulo, descricao, transacaoIds }
            ),

        iniciarInvestigacao: n =>
            requisicao(
                "/investigacoes/" + id(n) + "/iniciar",
                "PATCH"
            ),

        concluirInvestigacao: (n, parecer) =>
            requisicao(
                "/investigacoes/" + id(n) + "/concluir",
                "PATCH",
                { parecer }
            ),

        buscarRelatorio: n =>
            requisicao(
                "/investigacoes/" + id(n) + "/relatorio"
            ),

        buscarDashboard: (
            contaIds,
            inicio = null,
            fim = null
        ) => {
            if (
                !Array.isArray(contaIds)
                || new Set(contaIds).size < 2
            ) {
                throw new Error(
                    "Selecione pelo menos duas contas distintas."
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
    };
})();