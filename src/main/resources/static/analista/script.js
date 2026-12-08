/* =========================================
   SENTINELABANK - PORTAL DO ANALISTA
   FUNCIONALIDADES DO FRONT-END
   ========================================= */


/* 1. FUNÇÕES AUXILIARES */

const $ = (id) => document.getElementById(id);

const $$ = (selector) => document.querySelectorAll(selector);

function formatarMoeda(valor) {
    return new Intl.NumberFormat("pt-BR", {
        style: "currency",
        currency: "BRL"
    }).format(valor);
}

function formatarData(data) {
    return new Intl.DateTimeFormat("pt-BR", {
        dateStyle: "short",
        timeStyle: "short"
    }).format(new Date(data));
}

function escapar(valor) {
    return String(valor ?? "Não informado")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function normalizar(valor) {
    return String(valor ?? "")
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase();
}

function atualizarIcones() {
    if (window.lucide) {
        lucide.createIcons({
            attrs: {
                "aria-hidden": "true"
            }
        });
    }
}


/* 2. DADOS FICTÍCIOS PARA DEMONSTRAÇÃO */

// Estes dados serão substituídos pela API Java.

const contas = [
    {
        id: 1,
        numero: "CT-001",
        nome: "Cliente Demonstração 01",
        documento: "CPF DEMO 001",
        telefone: "Não informado",
        email: "cliente01@example.com",
        endereco: "São Paulo - SP",
        nomeMae: "Não informado",
        socio: "Não se aplica",
        cpfSocio: "Não se aplica",
        site: "Não informado",
        categoriaPrincipal: "Comércio",
        categoriaSecundaria: "Varejo",
        identificacaoFatura: "CLIENTE01",
        saldo: 40400,
        bloqueado: true,
        responsavel: "Thayna",
        situacao: "EM_ANDAMENTO",
        valorSuspeito: 30000,
        inicioAnalise: "2026-12-05T14:20:00"
    },
    {
        id: 2,
        numero: "CT-002",
        nome: "Cliente Demonstração 02",
        documento: "CNPJ DEMO 002",
        telefone: "Não informado",
        email: "cliente02@example.com",
        endereco: "São Paulo - SP",
        nomeMae: "Não se aplica",
        socio: "Não informado",
        cpfSocio: "Não informado",
        site: "Não informado",
        categoriaPrincipal: "Serviços",
        categoriaSecundaria: "Consultoria",
        identificacaoFatura: "CLIENTE02",
        saldo: 6000,
        bloqueado: true,
        responsavel: "Maria Giovanna",
        situacao: "ABERTA",
        valorSuspeito: 6000,
        inicioAnalise: "2026-12-06T09:30:00"
    },
    {
        id: 3,
        numero: "CT-003",
        nome: "Cliente Demonstração 03",
        documento: "CPF DEMO 003",
        telefone: "Não informado",
        email: "cliente03@example.com",
        endereco: "São Paulo - SP",
        nomeMae: "Não informado",
        socio: "Não se aplica",
        cpfSocio: "Não se aplica",
        site: "Não informado",
        categoriaPrincipal: "Comércio",
        categoriaSecundaria: "Alimentação",
        identificacaoFatura: "CLIENTE03",
        saldo: 4400,
        bloqueado: true,
        responsavel: "Thayna",
        situacao: "EM_ANDAMENTO",
        valorSuspeito: 4400,
        inicioAnalise: "2026-12-07T11:00:00"
    }
];

const transacoes = [
    {
        id: 1,
        identificador: "TX001",
        contaId: 1,
        valor: 900,
        tipo: "ENTRADA",
        remetente: "Pagador demonstração",
        destinatario: "Cliente Demonstração 01",
        dataHora: "2026-12-05T09:00:00",
        formaPagamento: "PIX",
        classificacao: "SEM_INDICIO",
        status: "LIBERADA",
        score: 0.10
    },
    {
        id: 2,
        identificador: "TX002",
        contaId: 1,
        valor: 500,
        tipo: "SAIDA",
        remetente: "Cliente Demonstração 01",
        destinatario: "Fornecedor demonstração",
        dataHora: "2026-12-05T10:30:00",
        formaPagamento: "DEBITO",
        classificacao: "SEM_INDICIO",
        status: "LIBERADA",
        score: 0.10
    },
    {
        id: 3,
        identificador: "TX003",
        contaId: 1,
        valor: 30000,
        tipo: "ENTRADA",
        remetente: "Pagador demonstração",
        destinatario: "Cliente Demonstração 01",
        dataHora: "2026-12-05T14:20:00",
        formaPagamento: "CREDITO",
        classificacao: "SUSPEITA",
        status: "EM_ANALISE",
        score: 0.90
    },
    {
        id: 4,
        identificador: "TX004",
        contaId: 1,
        valor: 10000,
        tipo: "ENTRADA",
        remetente: "Pagador demonstração",
        destinatario: "Cliente Demonstração 01",
        dataHora: "2026-12-05T16:40:00",
        formaPagamento: "PIX",
        classificacao: "SEM_INDICIO",
        status: "LIBERADA",
        score: 0.10
    },
    {
        id: 5,
        identificador: "TX005",
        contaId: 2,
        valor: 6000,
        tipo: "ENTRADA",
        remetente: "Pagador demonstração",
        destinatario: "Cliente Demonstração 02",
        dataHora: "2026-12-06T09:30:00",
        formaPagamento: "PIX",
        classificacao: "SUSPEITA",
        status: "EM_ANALISE",
        score: 0.90
    },
    {
        id: 6,
        identificador: "TX006",
        contaId: 3,
        valor: 4400,
        tipo: "ENTRADA",
        remetente: "Pagador demonstração",
        destinatario: "Cliente Demonstração 03",
        dataHora: "2026-12-07T11:00:00",
        formaPagamento: "CREDITO",
        classificacao: "SUSPEITA",
        status: "EM_ANALISE",
        score: 0.85
    }
];

const alertas = [
    {
        id: 1,
        transacaoId: 3,
        mensagem: "Transação suspeita identificada: TX003",
        dataHora: "2026-12-05T14:20:00",
        visualizado: false
    },
    {
        id: 2,
        transacaoId: 5,
        mensagem: "Transação suspeita identificada: TX005",
        dataHora: "2026-12-06T09:30:00",
        visualizado: false
    },
    {
        id: 3,
        transacaoId: 6,
        mensagem: "Transação suspeita identificada: TX006",
        dataHora: "2026-12-07T11:00:00",
        visualizado: false
    }
];

const relatorios = [];

const selecionadas = new Set();

let contaAtual = null;
let acaoConfirmacao = null;
let modalAtual = null;
let focoAnterior = null;


/* 3. BADGES DE STATUS */

const statusConfig = {
    SEM_INDICIO: ["Sem indício", "success", "circle-check"],
    LIBERADA: ["Liberada", "success", "circle-check"],
    EM_ANALISE: ["Em análise", "warning", "clock"],
    ABERTA: ["Aberta", "warning", "clock"],
    EM_ANDAMENTO: ["Em andamento", "warning", "clock"],
    SUSPEITA: ["Suspeita", "error", "triangle-alert"],
    BLOQUEADA: ["Bloqueada", "error", "lock"],
    PENDENTE_CLASSIFICACAO: ["Pendente", "info", "info"],
    NAO_CLASSIFICADA: ["Não classificada", "info", "info"],
    CONCLUIDA: ["Concluída", "info", "circle-check"]
};

function criarBadge(status) {

    const config = statusConfig[status]
        || ["Não informado", "info", "info"];

    return `
        <span class="status-badge status-${config[1]}">
            <i data-lucide="${config[2]}"></i>
            ${config[0]}
        </span>
    `;
}

function formaPagamento(valor) {
    return {
        PIX: "Pix",
        CREDITO: "Crédito",
        DEBITO: "Débito"
    }[valor] || "Não informado";
}

function valorTransacao(transacao) {
    const sinal = transacao.tipo === "SAIDA" ? "− " : "+ ";
    return sinal + formatarMoeda(transacao.valor);
}


/* 4. NAVEGAÇÃO ENTRE TELAS */

function navegar(pagina, alterarHash = true) {

    const destino = $("page-" + pagina);

    if (!destino) return;

    $$(".page").forEach(section => {
        section.hidden = section !== destino;
    });

    $$(".nav-item[data-page]").forEach(item => {

        const ativo = item.dataset.page === pagina;

        item.classList.toggle("active", ativo);

        if (ativo) {
            item.setAttribute("aria-current", "page");
        } else {
            item.removeAttribute("aria-current");
        }
    });

    fecharPaineis();

    if (alterarHash && location.hash !== "#" + pagina) {
        history.pushState(null, "", "#" + pagina);
    }

    const titulo = destino.querySelector("h1");

    if (titulo) {
        document.title = titulo.textContent.trim()
            + " | SentinelaBank";
    }

    $("conteudo-principal").focus({
        preventScroll: true
    });

    window.scrollTo(0, 0);

    atualizarIcones();
}

function fecharPaineis() {

    $("menu-completo").hidden = true;
    $("painel-notificacoes").hidden = true;

    $("btn-menu").setAttribute("aria-expanded", "false");
    $("btn-mais").setAttribute("aria-expanded", "false");
    $("btn-notificacoes").setAttribute("aria-expanded", "false");
}

function alternarMenu() {

    const abrir = $("menu-completo").hidden;

    fecharPaineis();

    $("menu-completo").hidden = !abrir;

    $("btn-menu").setAttribute("aria-expanded", String(abrir));
    $("btn-mais").setAttribute("aria-expanded", String(abrir));
}

$("btn-menu").addEventListener("click", () => {

    if (
        window.matchMedia(
            "(width >= 64em) and (width < 80em) and (height > 31.25em)"
        ).matches
    ) {
        const expandido = $("app")
            .classList.toggle("sidebar-expanded");

        $("btn-menu").setAttribute(
            "aria-expanded",
            String(expandido)
        );

        return;
    }

    alternarMenu();
});

$("btn-mais").addEventListener("click", alternarMenu);

window.addEventListener("popstate", () => {
    navegar(location.hash.slice(1) || "dashboard", false);
});


/* 5. DASHBOARD */

function renderizarDashboard() {

    const suspeitas = transacoes.filter(
        t => t.classificacao === "SUSPEITA"
    );

    const abertas = contas.filter(
        c => c.situacao !== "CONCLUIDA"
    );

    const concluidas = contas.filter(
        c => c.situacao === "CONCLUIDA"
    );

    const bloqueadas = contas.filter(c => c.bloqueado);

    const totalBloqueado = bloqueadas.reduce(
        (total, conta) => total + conta.saldo, 0
    );

    const valorSuspeito = suspeitas.reduce(
        (total, transacao) => total + transacao.valor, 0
    );

    $("total-concluidas").textContent = concluidas.length;
    $("total-em-analise").textContent = abertas.length;
    $("total-contas-suspeitas").textContent = bloqueadas.length;
    $("total-bloqueado").textContent = formatarMoeda(totalBloqueado);

    $("total-transacoes").textContent = transacoes.length;
    $("total-suspeitas").textContent = suspeitas.length;
    $("valor-suspeito").textContent = formatarMoeda(valorSuspeito);

    const percentual = transacoes.length
        ? suspeitas.length / transacoes.length
        : 0;

    $("percentual-suspeitas").textContent =
        new Intl.NumberFormat("pt-BR", {
            style: "percent",
            maximumFractionDigits: 2
        }).format(percentual);

    $("dashboard-casos").innerHTML = abertas.length
        ? abertas.map(conta => `
            <tr>
                <td data-label="Conta">
                    <button type="button"
                            class="btn btn-tertiary"
                            data-conta="${conta.id}">
                        ${escapar(conta.numero)}
                    </button>
                </td>

                <td data-label="Responsável">
                    ${escapar(conta.responsavel)}
                </td>

                <td data-label="Valor suspeito"
                    class="amount-medium">
                    ${formatarMoeda(conta.valorSuspeito)}
                </td>

                <td data-label="Situação">
                    ${criarBadge(conta.situacao)}
                </td>
            </tr>
        `).join("")
        : `<tr><td colspan="4">Nenhum caso em aberto.</td></tr>`;

    atualizarIcones();
}


/* 6. ESTADO VAZIO */

function estadoVazio(mensagem) {

    return `
        <div class="empty-state">
            <i data-lucide="inbox"></i>
            <p>${escapar(mensagem)}</p>
        </div>
    `;
}


/* 7. ANÁLISES EM ABERTO */

function renderizarAnalises() {

    const busca = normalizar($("busca-analises").value);
    const responsavel = $("filtro-analista").value;
    const situacao = $("filtro-situacao").value;

    const filtradas = contas.filter(conta => {

        const texto = normalizar(
            conta.nome + " " +
            conta.documento + " " +
            conta.numero
        );

        return conta.situacao !== "CONCLUIDA"
            && texto.includes(busca)
            && (!responsavel || conta.responsavel === responsavel)
            && (!situacao || conta.situacao === situacao);
    });

    $("lista-analises").innerHTML = filtradas.length
        ? `
            <div class="transaction-list">
                ${filtradas.map(conta => `
                    <article class="transaction-item">

                        <div class="transaction-item-header">
                            <h3>${escapar(conta.nome)}</h3>
                            ${criarBadge(conta.situacao)}
                        </div>

                        <p>Conta: ${escapar(conta.numero)}</p>

                        <p>
                            Responsável:
                            ${escapar(conta.responsavel)}
                        </p>

                        <p class="amount-medium">
                            ${formatarMoeda(conta.valorSuspeito)}
                        </p>

                        <button type="button"
                                class="btn btn-secondary"
                                data-conta="${conta.id}">
                            Analisar conta
                        </button>

                    </article>
                `).join("")}
            </div>
        `
        : estadoVazio("Nenhuma análise encontrada.");

    atualizarIcones();
}

$("busca-analises").addEventListener("input", renderizarAnalises);
$("filtro-analista").addEventListener("change", renderizarAnalises);
$("filtro-situacao").addEventListener("change", renderizarAnalises);


/* 8. LISTA DE CONTAS */

function renderizarContas() {

    const busca = normalizar($("busca-contas").value);

    const filtradas = contas.filter(conta =>
        normalizar(
            conta.nome + " " +
            conta.documento + " " +
            conta.numero
        ).includes(busca)
    );

    $("lista-contas").innerHTML = filtradas.length
        ? `
            <div class="transaction-list">
                ${filtradas.map(conta => `
                    <article class="transaction-item">

                        <div class="transaction-item-header">
                            <h3>${escapar(conta.nome)}</h3>

                            ${criarBadge(
            conta.bloqueado
                ? "SUSPEITA"
                : "LIBERADA"
        )}
                        </div>

                        <p>${escapar(conta.numero)}</p>
                        <p>${escapar(conta.documento)}</p>

                        <button type="button"
                                class="btn btn-secondary"
                                data-conta="${conta.id}">
                            Ver detalhes
                        </button>

                    </article>
                `).join("")}
            </div>
        `
        : estadoVazio("Nenhuma conta encontrada.");

    atualizarIcones();
}

$("busca-contas").addEventListener("input", renderizarContas);


/* 9. DETALHES DO CLIENTE */

function campoDetalhe(rotulo, valor) {

    return `
        <div class="form-group">
            <span class="label-medium text-secondary">
                ${escapar(rotulo)}
            </span>

            <strong style="overflow-wrap: anywhere">
                ${escapar(valor)}
            </strong>
        </div>
    `;
}

function abrirConta(id) {

    const conta = contas.find(c => c.id === Number(id));

    if (!conta) return;

    contaAtual = conta;

    navegar("contas");

    $("detalhes-conta").hidden = false;

    $("dados-cadastrais").innerHTML = [
        campoDetalhe("Nome", conta.nome),
        campoDetalhe("CPF ou CNPJ", conta.documento),
        campoDetalhe("Telefone", conta.telefone),
        campoDetalhe("E-mail principal", conta.email),
        campoDetalhe("Endereço", conta.endereco),
        campoDetalhe("Nome da mãe", conta.nomeMae),
        campoDetalhe("Nome do sócio", conta.socio),
        campoDetalhe("CPF do sócio", conta.cpfSocio),
        campoDetalhe("Conta digital", conta.numero)
    ].join("");

    $("dados-comerciais").innerHTML = [
        campoDetalhe("Site", conta.site),
        campoDetalhe("Categoria principal", conta.categoriaPrincipal),
        campoDetalhe("Categoria secundária", conta.categoriaSecundaria),
        campoDetalhe("Identificação da fatura", conta.identificacaoFatura)
    ].join("");

    $("saldo-total").textContent = formatarMoeda(conta.saldo);

    $("saldo-bloqueado").textContent = formatarMoeda(
        conta.bloqueado ? conta.saldo : 0
    );

    $("saldo-disponivel").textContent = formatarMoeda(
        conta.bloqueado ? 0 : conta.saldo
    );

    $("status-recebimentos").innerHTML = `
        <span class="status-badge status-success">
            <i data-lucide="circle-check"></i>
            Permitidos
        </span>
    `;

    const movimentacoes = transacoes.filter(
        t => t.contaId === conta.id
    );

    $("movimentacoes-conta").innerHTML = `
        <div class="section-header">

            <p>Movimentações financeiras do cliente</p>

            <button type="button"
                    class="btn btn-secondary"
                    data-relatorio-conta="${conta.id}">
                Criar relatório
            </button>

        </div>

        ${criarTabelaTransacoes(movimentacoes)}

        <div class="button-group"
             style="margin-top: 16px">

            <button type="button"
                    class="btn btn-primary"
                    data-relatorio-selecionadas>
                Relatório das selecionadas
            </button>

            ${conta.situacao !== "CONCLUIDA" ? `
                <button type="button"
                        class="btn btn-secondary"
                        data-concluir="${conta.id}">
                    Concluir investigação
                </button>
            ` : ""}

        </div>
    `;

    atualizarSelecao();
    atualizarIcones();

    $("detalhes-conta").scrollIntoView({
        block: "start"
    });
}

$("voltar-contas").addEventListener("click", () => {

    $("detalhes-conta").hidden = true;
    contaAtual = null;

    $("busca-contas").focus();
});


/* 10. TABELA DE TRANSAÇÕES */

function criarTabelaTransacoes(lista) {

    if (!lista.length) {
        return estadoVazio("Nenhuma transação encontrada.");
    }

    return `
        <div class="table-container">

            <table class="data-table">

                <caption class="sr-only">
                    Movimentações financeiras
                </caption>

                <thead>
                    <tr>
                        <th scope="col">Selecionar</th>
                        <th scope="col">Transação</th>
                        <th scope="col">Data e hora</th>
                        <th scope="col">Valor</th>
                        <th scope="col">Remetente</th>
                        <th scope="col">Destinatário</th>
                        <th scope="col">Resultado do modelo</th>
                        <th scope="col">Status atual</th>
                    </tr>
                </thead>

                <tbody>

                    ${lista.map(t => `
                        <tr>

                            <td data-label="Selecionar">

                                <label class="checkbox-wrapper">

                                    <input type="checkbox"
                                           data-selecionar="${t.id}"
                                           aria-label="Selecionar ${escapar(t.identificador)}"
                                           ${selecionadas.has(t.id) ? "checked" : ""}>

                                </label>

                            </td>

                            <td data-label="Transação">

                                <button type="button"
                                        class="btn btn-tertiary"
                                        data-transacao="${t.id}">
                                    ${escapar(t.identificador)}
                                </button>

                            </td>

                            <td data-label="Data e hora">
                                ${formatarData(t.dataHora)}
                            </td>

                            <td data-label="Valor"
                                class="amount-medium text-right">
                                ${valorTransacao(t)}
                            </td>

                            <td data-label="Remetente">
                                ${escapar(t.remetente)}
                            </td>

                            <td data-label="Destinatário">
                                ${escapar(t.destinatario)}
                            </td>

                            <td data-label="Resultado do modelo">
                                ${criarBadge(t.classificacao)}
                            </td>

                            <td data-label="Status atual">
                                ${criarBadge(t.status)}
                            </td>

                        </tr>
                    `).join("")}

                </tbody>

            </table>

        </div>
    `;
}


/* 11. FILTROS DE TRANSAÇÕES */

function renderizarTransacoes() {

    const busca = normalizar($("busca-transacoes").value);
    const inicio = $("data-inicial").value;
    const fim = $("data-final").value;
    const status = $("filtro-transacao").value;

    const filtradas = transacoes.filter(t => {

        const data = t.dataHora.slice(0, 10);

        return normalizar(t.identificador).includes(busca)
            && (!inicio || data >= inicio)
            && (!fim || data <= fim)
            && (!status || t.status === status);
    });

    $("lista-transacoes").innerHTML =
        criarTabelaTransacoes(filtradas);

    atualizarSelecao();
    atualizarIcones();
}

$("busca-transacoes").addEventListener(
    "input", renderizarTransacoes
);

["data-inicial", "data-final", "filtro-transacao"]
    .forEach(id => {
        $(id).addEventListener("change", renderizarTransacoes);
    });


/* 12. DETALHES DA TRANSAÇÃO */

function abrirTransacao(id) {

    const transacao = transacoes.find(
        t => t.id === Number(id)
    );

    if (!transacao) return;

    $("detalhes-transacao").innerHTML = `
        <div class="form-grid">

            ${campoDetalhe("Identificador", transacao.identificador)}

            ${campoDetalhe("Valor", valorTransacao(transacao))}

            ${campoDetalhe("Data e hora", formatarData(transacao.dataHora))}

            ${campoDetalhe("Forma de pagamento", formaPagamento(transacao.formaPagamento))}

            ${campoDetalhe("Remetente", transacao.remetente)}

            ${campoDetalhe("Destinatário", transacao.destinatario)}

            ${campoDetalhe(
        "Score simulado de fraude",
        new Intl.NumberFormat("pt-BR", {
            style: "percent"
        }).format(transacao.score)
    )}

        </div>

        <div class="form-group">

            <span class="label-medium">
                Resultado do modelo
            </span>

            ${criarBadge(transacao.classificacao)}

        </div>

        <div class="form-group">

            <span class="label-medium">
                Status atual
            </span>

            ${criarBadge(transacao.status)}

        </div>

        <button type="button"
                class="btn btn-primary"
                data-relatorio-transacao="${transacao.id}">
            Criar relatório
        </button>
    `;

    abrirModal("modal-transacao");
}


/* 13. CHECKBOXES E SELEÇÃO */

function atualizarSelecao() {

    $("total-selecionadas").textContent =
        selecionadas.size + " transações selecionadas";

    $("btn-relatorio-selecionadas").disabled =
        selecionadas.size === 0;

    $$("[data-relatorio-selecionadas]").forEach(botao => {
        botao.disabled = selecionadas.size === 0;
    });

    $$("[data-selecionar]").forEach(checkbox => {

        checkbox.checked = selecionadas.has(
            Number(checkbox.dataset.selecionar)
        );
    });
}

document.addEventListener("change", evento => {

    const checkbox = evento.target.closest("[data-selecionar]");

    if (!checkbox) return;

    const id = Number(checkbox.dataset.selecionar);

    if (checkbox.checked) {
        selecionadas.add(id);
    } else {
        selecionadas.delete(id);
    }

    atualizarSelecao();
});


/* 14. CRIAÇÃO DE RELATÓRIOS */

$("btn-cancelar-relatorio").addEventListener("click", () => {

    $("form-relatorio").reset();

    selecionadas.clear();

    atualizarSelecao();

    navegar("dashboard");

    mostrarToast("Criação de relatório cancelada.", "info");

});

function prepararRelatorio(ids = [], contaId = null) {

    const escolhidas = transacoes.filter(
        t => ids.includes(t.id)
    );

    const contasIds = [...new Set(
        escolhidas.map(t => t.contaId)
    )];

    if (contasIds.length > 1) {
        mostrarToast(
            "Selecione transações da mesma conta para este relatório.",
            "warning"
        );
        return;
    }

    const conta = contas.find(
        c => c.id === (contaId ?? contasIds[0])
    );

    if (modalAtual) {
        fecharModal(modalAtual);
    }

    navegar("relatorios");

    $("conta-relatorio").value = conta?.numero || "";

    $("transacoes-relatorio").value = escolhidas
        .map(t => t.identificador)
        .join(", ");

    $("titulo-relatorio").focus();
}

function renderizarRelatorios() {

    $("lista-relatorios").innerHTML = relatorios.length
        ? relatorios.map(relatorio => `
            <article class="card section">

                <div class="section-header">

                    <h3>${escapar(relatorio.titulo)}</h3>

                    ${criarBadge("CONCLUIDA")}

                </div>

                <p>Conta: ${escapar(relatorio.conta)}</p>

                <p>
                    Transações:
                    ${escapar(relatorio.transacoes || "Não selecionadas")}
                </p>

                <p>Analista: ${escapar(relatorio.analista)}</p>

                <p>${formatarData(relatorio.data)}</p>

                <div class="form-group">

                    <strong>Parecer</strong>

                    <p style="white-space: pre-wrap">
                        ${escapar(relatorio.parecer)}
                    </p>

                </div>

            </article>
        `).join("")
        : estadoVazio("Nenhum relatório registrado.");

    atualizarIcones();
}

$("form-relatorio").addEventListener("submit", evento => {

    evento.preventDefault();

    const titulo = $("titulo-relatorio").value.trim();
    const conta = $("conta-relatorio").value.trim();
    const parecer = $("parecer-relatorio").value.trim();

    if (!titulo || !conta || !parecer) {

        mostrarToast(
            "Preencha todos os campos obrigatórios.",
            "error"
        );

        return;
    }

    if (!contas.some(c => c.numero === conta)) {

        mostrarToast(
            "Informe uma conta existente, como CT-001.",
            "error"
        );

        return;
    }

    relatorios.push({
        id: Date.now(),
        titulo,
        conta,
        parecer,
        transacoes: $("transacoes-relatorio").value,
        analista: $("nome-analista").textContent.trim(),
        data: new Date().toISOString()
    });

    evento.target.reset();

    selecionadas.clear();

    atualizarSelecao();
    renderizarRelatorios();

    mostrarToast(
        "Relatório registrado na demonstração.",
        "success"
    );
});


/* 15. HISTÓRICO */

function renderizarHistorico() {

    $("lista-historico").innerHTML = contas.map(conta => {

        const identificadores = transacoes
            .filter(t =>
                t.contaId === conta.id
                && t.classificacao === "SUSPEITA"
            )
            .map(t => t.identificador)
            .join(", ");

        return `
            <tr>

                <td data-label="ID do cliente">
                    ${escapar(conta.numero)}
                </td>

                <td data-label="Transação">
                    ${escapar(identificadores)}
                </td>

                <td data-label="Início da análise">
                    ${formatarData(conta.inicioAnalise)}
                </td>

                <td data-label="Responsável">
                    ${escapar(conta.responsavel)}
                </td>

                <td data-label="Situação">
                    ${criarBadge(conta.situacao)}
                </td>

            </tr>
        `;
    }).join("");

    atualizarIcones();
}


/* 16. MODAIS ACESSÍVEIS */

function abrirModal(id) {

    focoAnterior = document.activeElement;

    modalAtual = id;

    $(id).hidden = false;

    $("app").inert = true;

    document.querySelector(".bottom-nav").inert = true;

    document.body.style.overflow = "hidden";

    atualizarIcones();

    const primeiro = $(id).querySelector(
        "button:not(:disabled), input, textarea"
    );

    primeiro?.focus();
}

function fecharModal(id) {

    $(id).hidden = true;

    $("app").inert = false;

    document.querySelector(".bottom-nav").inert = false;

    document.body.style.overflow = "";

    modalAtual = null;

    focoAnterior?.focus();
}

document.addEventListener("keydown", evento => {

    if (evento.key === "Escape") {

        if (modalAtual) {
            fecharModal(modalAtual);
        } else {
            fecharPaineis();
        }
    }

    if (evento.key === "Tab" && modalAtual) {

        const elementos = [...$(modalAtual).querySelectorAll(
            "button:not(:disabled), input:not(:disabled), textarea:not(:disabled), a[href]"
        )].filter(elemento => elemento.getClientRects().length);

        const primeiro = elementos[0];
        const ultimo = elementos[elementos.length - 1];

        if (evento.shiftKey && document.activeElement === primeiro) {

            evento.preventDefault();
            ultimo?.focus();

        } else if (!evento.shiftKey && document.activeElement === ultimo) {

            evento.preventDefault();
            primeiro?.focus();
        }
    }
});


/* 17. CONCLUIR INVESTIGAÇÃO */

function confirmarConclusao(id) {

    const conta = contas.find(c => c.id === Number(id));

    if (!conta) return;

    $("titulo-confirmacao").textContent =
        "Concluir investigação";

    $("texto-confirmacao").textContent =
        "Registre o parecer para concluir a investigação da conta "
        + conta.numero + ". O bloqueio financeiro não será alterado.";

    $("grupo-parecer").hidden = false;

    $("parecer-confirmacao").value = "";

    $("btn-confirmar-acao").disabled = true;

    acaoConfirmacao = () => {

        const parecer = $("parecer-confirmacao").value.trim();

        if (!parecer) return;

        conta.situacao = "CONCLUIDA";

        relatorios.push({
            id: Date.now(),
            titulo: "Conclusão de investigação",
            conta: conta.numero,
            parecer,
            transacoes: "",
            analista: $("nome-analista").textContent.trim(),
            data: new Date().toISOString()
        });

        fecharModal("modal-confirmacao");

        renderizarDashboard();
        renderizarAnalises();
        renderizarHistorico();
        renderizarRelatorios();

        abrirConta(conta.id);

        mostrarToast(
            "Investigação concluída na demonstração.",
            "success"
        );
    };

    abrirModal("modal-confirmacao");
}

$("parecer-confirmacao").addEventListener("input", () => {

    $("btn-confirmar-acao").disabled =
        !$("parecer-confirmacao").value.trim();
});

$("btn-confirmar-acao").addEventListener("click", () => {
    acaoConfirmacao?.();
});


/* 18. NOTIFICAÇÕES */

function renderizarNotificacoes() {

    const quantidade = alertas.filter(
        alerta => !alerta.visualizado
    ).length;

    $("contador-alertas").textContent = quantidade;

    $("contador-alertas").hidden = quantidade === 0;

    $("btn-notificacoes").setAttribute(
        "aria-label",
        quantidade + " alertas não vistos"
    );

    $("lista-notificacoes").innerHTML = alertas.length
        ? alertas.map(alerta => `
            <article class="notification-item
                ${alerta.visualizado ? "" : "unread"}">

                <strong>${escapar(alerta.mensagem)}</strong>

                <span class="caption">
                    ${formatarData(alerta.dataHora)}
                </span>

                <button type="button"
                        class="btn btn-tertiary"
                        data-alerta="${alerta.id}">
                    Ver transação
                </button>

            </article>
        `).join("")
        : estadoVazio("Nenhum alerta disponível.");

    atualizarIcones();
}

$("btn-notificacoes").addEventListener("click", () => {

    const abrir = $("painel-notificacoes").hidden;

    fecharPaineis();

    $("painel-notificacoes").hidden = !abrir;

    $("btn-notificacoes").setAttribute(
        "aria-expanded",
        String(abrir)
    );
});

$("fechar-notificacoes").addEventListener("click", () => {

    fecharPaineis();

    $("btn-notificacoes").focus();
});

function abrirAlerta(id) {

    const alerta = alertas.find(a => a.id === Number(id));

    if (!alerta) return;

    alerta.visualizado = true;

    renderizarNotificacoes();

    fecharPaineis();

    $("btn-notificacoes").focus();

    abrirTransacao(alerta.transacaoId);
}


/* 19. TOASTS */

function mostrarToast(mensagem, tipo = "neutral") {

    const icones = {
        success: "circle-check",
        warning: "triangle-alert",
        error: "circle-x",
        info: "info",
        neutral: "info"
    };

    const toast = document.createElement("div");

    toast.className = "toast toast-" + tipo;

    toast.setAttribute(
        "role",
        tipo === "error" ? "alert" : "status"
    );

    toast.innerHTML = `
        <i class="toast-icon"
           data-lucide="${icones[tipo] || "info"}"></i>

        <span style="flex: 1">
            ${escapar(mensagem)}
        </span>

        <button type="button"
                class="icon-button"
                style="color: inherit"
                aria-label="Fechar mensagem">

            <i data-lucide="x"></i>

        </button>
    `;

    $("toast-container").appendChild(toast);

    toast.querySelector("button")
        .addEventListener("click", () => toast.remove());

    if (tipo !== "error") {
        setTimeout(() => toast.remove(), 5000);
    }

    atualizarIcones();
}


/* 20. ASSISTENTE VIRTUAL */

function adicionarMensagem(texto, tipo) {

    const mensagem = document.createElement("div");

    mensagem.className = "chat-message " + tipo;

    mensagem.textContent = texto;

    $("chat-mensagens").appendChild(mensagem);

    mensagem.scrollIntoView({
        block: "nearest"
    });
}

$("form-chat").addEventListener("submit", evento => {

    evento.preventDefault();

    const pergunta = $("chat-pergunta").value.trim();

    if (!pergunta) return;

    adicionarMensagem(pergunta, "user");

    $("chat-pergunta").value = "";

    adicionarMensagem(
        "A assistente ainda não está conectada ao serviço de inteligência artificial. Esta tela é uma demonstração.",
        "assistant"
    );
});

$$(".chat-suggestions .chip").forEach(chip => {

    chip.addEventListener("click", () => {

        $("chat-pergunta").value = chip.textContent.trim();

        $("chat-pergunta").focus();
    });
});


/* 21. EVENTOS DOS BOTÕES */

document.addEventListener("click", evento => {

    const botao = evento.target.closest(
        "button, a[data-page]"
    );

    if (!botao) return;

    const dados = botao.dataset;

    if (dados.page) {

        evento.preventDefault();

        navegar(dados.page);

    } else if (dados.conta) {

        abrirConta(dados.conta);

    } else if (dados.transacao) {

        abrirTransacao(dados.transacao);

    } else if (dados.alerta) {

        abrirAlerta(dados.alerta);

    } else if (dados.closeModal) {

        fecharModal(dados.closeModal);

    } else if (dados.relatorioConta) {

        prepararRelatorio([], Number(dados.relatorioConta));

    } else if (dados.relatorioTransacao) {

        prepararRelatorio([Number(dados.relatorioTransacao)]);

    } else if (
        botao.id === "btn-relatorio-selecionadas"
        || botao.hasAttribute("data-relatorio-selecionadas")
    ) {

        prepararRelatorio([...selecionadas]);

    } else if (dados.concluir) {

        confirmarConclusao(dados.concluir);
    }
});

$("btn-sair").addEventListener("click", () => {

    mostrarToast(
        "A autenticação ainda não está integrada ao portal.",
        "info"
    );
});


/* 22. INICIALIZAÇÃO DO SISTEMA */

function iniciarSistema() {

    renderizarDashboard();
    renderizarAnalises();
    renderizarContas();
    renderizarTransacoes();
    renderizarRelatorios();
    renderizarHistorico();
    renderizarNotificacoes();

    navegar(location.hash.slice(1) || "dashboard", false);

    atualizarIcones();
}

iniciarSistema();