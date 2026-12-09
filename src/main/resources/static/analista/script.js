
const $ = id => {
    const elemento = document.getElementById(id);

    if (!elemento) {
        throw new Error(`Elemento HTML não encontrado: ${id}`);
    }

    return elemento;
};

const $$ = selector => document.querySelectorAll(selector);

const modoDemonstracao = true;

if (!sessionStorage.getItem("sentinela_analista_token")) {
    window.location.replace("login.html");
}

const contas = [];
const transacoes = [];
const alertas = [];
const investigacoes = [];
const relatorios = [];
const selecionadas = new Set();

let contaAtual = null;
let modalAtual = null;
let focoAnterior = null;
let acaoConfirmacao = null;

function formatarMoeda(valor) {
    if (valor == null || !Number.isFinite(Number(valor))) {
        return "Não informado";
    }

    return new Intl.NumberFormat("pt-BR", {
        style: "currency",
        currency: "BRL"
    }).format(valor);
}

function formatarData(data) {
    if (!data || !Number.isFinite(new Date(data).getTime())) {
        return "Não informado";
    }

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
    const sinal = transacao.tipo === "SAIDA"
        ? "− "
        : transacao.tipo === "ENTRADA"
            ? "+ "
            : "";

    return sinal + formatarMoeda(transacao.valor);
}

function estadoVazio(mensagem) {
    return `
        <div class="empty-state">
            <i data-lucide="inbox"></i>
            <p>${escapar(mensagem)}</p>
        </div>
    `;
}

function estadoCarregando() {
    return `
        <div aria-busy="true" aria-label="Carregando">
            <div class="skeleton skeleton-row"></div>
            <div class="skeleton skeleton-row"></div>
            <div class="skeleton skeleton-row"></div>
        </div>
    `;
}

function estadoErro(mensagem) {
    return `
        <div class="error-state">
            <i data-lucide="triangle-alert"></i>
            <p>${escapar(mensagem)}</p>
            <button type="button"
                    class="btn btn-secondary"
                    data-recarregar>
                Tentar novamente
            </button>
        </div>
    `;
}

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

function carregarDemonstracao() {
    // Base inteiramente simulada. Documentos e telefones deliberadamente inválidos.
    const clientes = [
        ["104582-7", "Mariana Ribeiro", "Bella Moda", "Moda", "Helena Ribeiro"],
        ["208391-4", "Rafael Almeida", "Tech Express", "Tecnologia", "Lúcia Almeida"],
        ["305724-9", "Camila Martins", "Empório Martins", "Alimentação", "Sônia Martins"],
        ["407816-2", "Lucas Ferreira", "LF Eletrônicos", "Eletrônicos", "Vera Ferreira"],
        ["502943-6", "Juliana Costa", "Studio JC", "Beleza", "Marta Costa"],
        ["609157-3", "Beatriz Santos", "BS Cosméticos", "Cosméticos", "Clara Santos"],
        ["701836-5", "Fernanda Oliveira", "Flor de Liz", "Floricultura", "Rosa Oliveira"],
        ["803492-1", "Bruno Carvalho", "BC Informática", "Informática", "Alice Carvalho"],
        ["905267-8", "Amanda Rodrigues", "Espaço Amanda", "Serviços", "Laura Rodrigues"],
        ["106834-0", "Pedro Mendes", "Mendes Autopeças", "Autopeças", "Irene Mendes"]
    ];
    const codigosTransacao = ["583927104826", "729481630592", "416837295104", "935172846203", "268491735820", "223005401501", "911856239313", "367469214295", "251282538206", "214832269481", "914655221101", "700832336208", "748913461122", "136171878809", "198912225902", "354342113419", "763595448017", "714294294451", "886833016361", "871590378377", "561902006518", "590573056992", "407473554860", "933251567391", "275259659197", "566854953850", "406404042870", "336890980656", "941629821539", "213114812281", "517010168081", "491257417623", "481597082643", "390355792387", "150711229823", "605645347792", "235447068293", "187525138707", "424493543665", "790757033266", "498837994177", "312933106111", "176040557040", "826046287257", "947087372942", "517045625552", "599410093881", "277660601409", "488136971784", "835339233454"];
    const codigoTransacao = id => codigosTransacao[id - 1];
    const socios = ["Eduardo Ribeiro", "Patrícia Almeida", "André Martins", "Carolina Ferreira", "Felipe Costa", "Daniel Santos", "Marcelo Oliveira", "Renata Carvalho", "Thiago Rodrigues", "Paula Mendes"];
    const ruas = ["Alameda das Magnólias", "Rua dos Ipês", "Rua das Acácias", "Alameda dos Cedros", "Rua das Violetas", "Rua dos Jasmins", "Alameda das Palmeiras", "Rua das Hortênsias", "Rua dos Lírios", "Rua das Orquídeas"];
    const riscos = {1: [30000, .90], 2: [6000, .95], 3: [4400, .85], 6: [12800, .98], 8: [7200, .88]};
    const pagadores = ["Gabriel Duarte", "Isabela Nunes", "Diego Ramos", "Lívia Rocha", "Renato Lopes"];
    clientes.forEach(([numero, nome, estabelecimento, categoria, nomeMae], i) => {
        const id = i + 1;
        const risco = riscos[id];
        const concluida = id === 6 || id === 8;
        const slug = `cliente${id}`;
        contas.push({id, numero, nome, estabelecimento, nomeMae,
            documento: `000.000.000-${String(id).padStart(2, "0")}`,
            telefone: `(00) 90000-${String(id).padStart(4, "0")}`,
            email: `${slug}@example.invalid`, site: `https://${slug}.example.invalid`,
            endereco: `${ruas[i]}, ${100 + id * 17} - Jardim Aurora - São Paulo/SP`,
            socio: socios[i], cpfSocio: `000.000.001-${String(id).padStart(2, "0")}`,
            categoriaPrincipal: "Comércio e serviços", categoriaSecundaria: categoria,
            identificacaoFatura: estabelecimento.toUpperCase(), ativo: id !== 10,
            saldo: risco ? risco[0] + 10400 : 1800 + id * 735,
            bloqueado: Boolean(risco && !concluida), suspeita: Boolean(risco),
            responsavel: risco ? "Coraline" : null,
            situacao: risco ? (concluida ? "CONCLUIDA" : id === 2 ? "ABERTA" : "EM_ANDAMENTO") : null,
            valorSuspeito: risco?.[0] || 0,
            inicioAnalise: risco ? "2026-12-07T11:00:00" : null
        });
        for (let j = 0; j < 5; j++) {
            const tid = i * 5 + j + 1;
            const suspeita = Boolean(risco && j === 2);
            const saida = j === 1 || j === 4;
            transacoes.push({id: tid, identificador: codigoTransacao(tid), contaId: id,
                valor: suspeita ? risco[0] : id === 1 ? [900,500,30000,10000,250][j] : 120 + id * 73 + j * 115.5,
                tipo: saida ? "SAIDA" : "ENTRADA",
                remetente: saida ? nome : pagadores[(i+j)%5],
                destinatario: saida ? ["Distribuidora Horizonte", "Comercial Aurora", "Atacado Primavera", "Distribuidora Cedro", "Comercial Estrela"][i%5] : nome,
                dataHora: `2026-12-0${5+j%3}T${["09:00","10:30","14:20","16:40","19:15"][j]}:00`,
                formaPagamento: ["PIX","DEBITO","CREDITO","PIX","DEBITO"][j],
                classificacao: suspeita ? "SUSPEITA" : "SEM_INDICIO",
                status: suspeita && !concluida ? "EM_ANALISE" : "LIBERADA",
                score: suspeita ? risco[1] : (5 + (i+j)%8)/100,
                identificadorCartao: j === 0 || j === 3 ? null : `•••• ${String(3100 + tid * 37)}`
            });
        }
        if (concluida) relatorios.push({id: id, titulo: `Análise da conta ${numero}`, conta: numero,
            parecer: "Movimentação revisada e investigação encerrada após análise documental.",
            transacoes: codigoTransacao(i*5+3), analista: contas[i].responsavel, data: "2026-12-08T15:00:00"});
    });
    transacoes.filter(t => t.classificacao === "SUSPEITA").forEach((t,i) => {
        alertas.push({id:i+1, transacaoId:t.id, mensagem:"Transação suspeita identificada: " + t.identificador,
            dataHora:t.dataHora, visualizado:i%2 === 1});
    });
}

function navegar(pagina, alterarHash = true) {
    const destino = document.getElementById("page-" + pagina);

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

    fecharModal();
    fecharPaineis();

    if (alterarHash && location.hash !== "#" + pagina) {
        history.pushState(null, "", "#" + pagina);
    }

    const titulo = destino.querySelector("h1");

    if (titulo) {
        document.title =
            titulo.textContent.trim() + " | SentinelaBank";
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

$("btn-menu").addEventListener("click", alternarMenu);

$("btn-mais").addEventListener("click", alternarMenu);

window.addEventListener("popstate", () => {
    navegar(location.hash.slice(1) || "dashboard", false);
});
async function carregarDados() {
    if (modoDemonstracao) {
        carregarDemonstracao();
        return;
    }

    if (!API.estaAutenticado()) {
        window.location.replace("login.html");
        return;
    }

    const [
        dadosContas,
        dadosTransacoes,
        dadosAlertas,
        dadosInvestigacoes
    ] = await Promise.all([
        API.listarContas(),
        API.listarTransacoes(),
        API.listarAlertas(),
        API.listarInvestigacoes()
    ]);

    transacoes.splice(
        0,
        transacoes.length,
        ...dadosTransacoes.map(t => ({
            id: t.id,
            identificador: t.identificadorExterno,
            contaId: t.contaId,
            valor: Number(t.valor),
            dataHora: t.dataHora,
            formaPagamento: t.formaPagamento,
            classificacao: t.classificacao,
            status: t.status,
            score: t.scoreFraude,
            identificadorCartao: t.identificadorCartao
        }))
    );

    investigacoes.splice(
        0,
        investigacoes.length,
        ...dadosInvestigacoes
    );

    contas.splice(
        0,
        contas.length,
        ...dadosContas.map(c => {
            const casos = investigacoes.filter(
                i => i.contaIds.includes(c.id)
            );

            const caso = casos.find(
                i => i.status !== "CONCLUIDA"
            ) || casos[0];

            const suspeitas = transacoes.filter(
                t => t.contaId === c.id
                    && t.classificacao === "SUSPEITA"
            );

            return {
                id: c.id,
                numero: c.numero,
                nome: c.titularNome,
                estabelecimento: c.nomeEstabelecimento,
                documento: c.documento,
                email: c.titularEmail,
                titularId: c.titularId,
                ativo: c.ativo,
                saldo: null,
                bloqueado: null,
                suspeita: suspeitas.length > 0,
                responsavel: caso
                    ? "Analista " + caso.analistaId
                    : "Não informado",
                situacao: caso?.status,
                investigacaoId: caso?.id,
                inicioAnalise: caso?.dataAbertura,
                valorSuspeito: suspeitas.reduce(
                    (total, t) => total + t.valor,
                    0
                )
            };
        })
    );

    alertas.splice(
        0,
        alertas.length,
        ...dadosAlertas.map(a => ({
            id: a.id,
            transacaoId: a.transacaoId,
            mensagem: a.mensagem,
            dataHora: a.dataCriacao,
            visualizado: a.visualizado
        }))
    );

    relatorios.splice(
        0,
        relatorios.length,
        ...investigacoes
            .filter(i => i.status === "CONCLUIDA")
            .map(i => ({
                id: i.id,
                titulo: i.titulo,
                conta: contas
                    .filter(c => i.contaIds.includes(c.id))
                    .map(c => c.numero)
                    .join(", "),
                parecer: i.parecer,
                transacoes: transacoes
                    .filter(t => i.transacaoIds.includes(t.id))
                    .map(t => t.identificador)
                    .join(", "),
                analista: "Analista " + i.analistaId,
                data: i.dataConclusao
            }))
    );

    const nome = sessionStorage.getItem(
        "sentinela_analista_nome"
    ) || "Analista";

    $("nome-analista").textContent = nome;

    if ($("saudacao-nome")) {
        $("saudacao-nome").textContent = nome;
    }
}

function renderizarDashboard() {
    const suspeitas = transacoes.filter(
        t => t.classificacao === "SUSPEITA"
    );

    const abertas = contas.filter(
        c => c.situacao
            && c.situacao !== "CONCLUIDA"
    );

    const concluidas = modoDemonstracao
        ? contas.filter(c => c.situacao === "CONCLUIDA")
        : investigacoes.filter(i => i.status === "CONCLUIDA");

    const emAnalise = modoDemonstracao
        ? abertas
        : investigacoes.filter(
            i => i.status === "ABERTA"
                || i.status === "EM_ANDAMENTO"
        );

    const contasSuspeitas = new Set(
        suspeitas.map(t => t.contaId)
    );

    const totalBloqueado = contas
        .filter(c => c.bloqueado === true)
        .reduce(
            (total, c) => total + Number(c.saldo),
            0
        );

    const valorSuspeito = suspeitas.reduce(
        (total, t) => total + Number(t.valor),
        0
    );

    $("total-concluidas").textContent = concluidas.length;
    $("total-em-analise").textContent = emAnalise.length;

    $("total-contas-suspeitas").textContent =
        contasSuspeitas.size;

    $("total-bloqueado").textContent = modoDemonstracao
        ? formatarMoeda(totalBloqueado)
        : "Não informado";

    $("total-transacoes").textContent = transacoes.length;
    $("total-suspeitas").textContent = suspeitas.length;

    $("valor-suspeito").textContent =
        formatarMoeda(valorSuspeito);

    const percentual = transacoes.length
        ? suspeitas.length / transacoes.length
        : 0;

    $("percentual-suspeitas").textContent =
        new Intl.NumberFormat("pt-BR", {
            style: "percent",
            maximumFractionDigits: 2
        }).format(percentual);

    $("dashboard-casos").innerHTML = abertas.length
        ? abertas.map(c => `
            <tr>
                <td data-label="Conta">
                    <button type="button"
                            class="btn btn-tertiary"
                            data-conta="${c.id}">
                        ${escapar(c.numero)}
                    </button>
                </td>

                <td data-label="Responsável">
                    ${escapar(c.responsavel)}
                </td>

                <td data-label="Valor suspeito"
                    class="amount-medium">
                    ${formatarMoeda(c.valorSuspeito)}
                </td>

                <td data-label="Situação">
                    ${criarBadge(c.situacao)}
                </td>
            </tr>
        `).join("")
        : `<tr>
               <td colspan="4">
                   Nenhum caso em aberto.
               </td>
           </tr>`;

    atualizarIcones();
}

function renderizarAnalises() {
    const busca = normalizar(
        $("busca-analises").value
    );

    const responsavel = $("filtro-analista").value;
    const situacao = $("filtro-situacao").value;

    const filtradas = contas.filter(c => {
        const texto = normalizar(
            c.nome + " "
            + c.documento + " "
            + c.numero
        );

        return (
                c.situacao === "ABERTA"
                || c.situacao === "EM_ANDAMENTO"
                || (!c.situacao && c.suspeita)
            )
            && texto.includes(busca)
            && (!responsavel || c.responsavel === responsavel)
            && (!situacao || c.situacao === situacao);
    });

    $("lista-analises").innerHTML = filtradas.length
        ? `
            <div class="transaction-list">
                ${filtradas.map(c => `
                    <article class="transaction-item">
                        <div class="transaction-item-header">
                            <h3>${escapar(c.nome)}</h3>
                            ${criarBadge(
            c.situacao || "SUSPEITA"
        )}
                        </div>

                        <p>
                            Conta: ${escapar(c.numero)}
                        </p>

                        <p>
                            Responsável:
                            ${escapar(c.responsavel)}
                        </p>

                        <p class="amount-medium">
                            ${formatarMoeda(c.valorSuspeito)}
                        </p>

                        <button type="button"
                                class="btn btn-secondary"
                                data-conta="${c.id}">
                            Analisar conta
                        </button>
                    </article>
                `).join("")}
            </div>
        `
        : estadoVazio("Nenhuma análise encontrada.");

    atualizarIcones();
}

$("busca-analises").addEventListener(
    "input",
    renderizarAnalises
);

$("filtro-analista").addEventListener(
    "change",
    renderizarAnalises
);

$("filtro-situacao").addEventListener(
    "change",
    renderizarAnalises
);

function renderizarContas() {
    const busca = normalizar(
        $("busca-contas").value
    );

    const filtradas = contas.filter(c =>
        normalizar(
            c.nome + " "
            + c.documento + " "
            + c.numero
        ).includes(busca)
    );

    $("lista-contas").innerHTML = filtradas.length
        ? `
            <div class="transaction-list">
                ${filtradas.map(c => `
                    <article class="transaction-item">
                        <div class="transaction-item-header">
                            <h3>${escapar(c.nome)}</h3>

                            ${criarBadge(
            c.suspeita || c.bloqueado
                ? "SUSPEITA"
                : "SEM_INDICIO"
        )}
                        </div>

                        <p>${escapar(c.numero)}</p>
                        <p>${escapar(c.documento)}</p>

                        <button type="button"
                                class="btn btn-secondary"
                                data-conta="${c.id}">
                            Ver detalhes
                        </button>
                    </article>
                `).join("")}
            </div>
        `
        : estadoVazio("Nenhuma conta encontrada.");

    atualizarIcones();
}

$("busca-contas").addEventListener(
    "input",
    renderizarContas
);

function abrirConta(id) {
    const conta = contas.find(
        c => c.id === Number(id)
    );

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
        campoDetalhe(
            "Estabelecimento",
            conta.estabelecimento
        ),
        campoDetalhe("Site", conta.site),
        campoDetalhe(
            "Categoria principal",
            conta.categoriaPrincipal
        ),
        campoDetalhe(
            "Categoria secundária",
            conta.categoriaSecundaria
        ),
        campoDetalhe(
            "Identificação da fatura",
            conta.identificacaoFatura
        )
    ].join("");

    $("saldo-total").textContent =
        formatarMoeda(conta.saldo);

    $("saldo-bloqueado").textContent =
        modoDemonstracao
            ? formatarMoeda(
                conta.bloqueado ? conta.saldo : 0
            )
            : "Não informado";

    $("saldo-disponivel").textContent =
        modoDemonstracao
            ? formatarMoeda(
                conta.bloqueado ? 0 : conta.saldo
            )
            : "Não informado";

    $("status-recebimentos").innerHTML =
        modoDemonstracao
            ? `
                <span class="status-badge status-success">
                    <i data-lucide="circle-check"></i>
                    Permitidos
                </span>
            `
            : criarBadge(null);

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

        <div class="filter-bar">${seletorMovimentacao("conta")}</div>
        ${criarTabelaTransacoes(movimentacoes, "conta")}

        <div class="button-group"
             style="margin-top: 16px">

            <button type="button"
                    class="btn btn-primary"
                    data-relatorio-selecionadas>
                Relatório das selecionadas
            </button>

            ${
        (
            modoDemonstracao
            && conta.situacao !== "CONCLUIDA"
        )
        || (
            !modoDemonstracao
            && conta.investigacaoId
            && conta.situacao === "EM_ANDAMENTO"
        )
            ? `
                    <button type="button"
                            class="btn btn-secondary"
                            data-concluir="${conta.id}">
                        Concluir investigação
                    </button>
                `
            : ""
    }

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
const filtrosMovimentacao = { geral: "", conta: "" };
function seletorMovimentacao(contexto) {
    const filtro = filtrosMovimentacao[contexto];
    return `<div class="form-group"><label for="movimentacao-${contexto}">Entrada / Saída</label><select id="movimentacao-${contexto}" class="form-control" data-filtro-movimentacao="${contexto}"><option value="" ${!filtro ? "selected" : ""}>Todos</option><option value="ENTRADA" ${filtro === "ENTRADA" ? "selected" : ""}>Entrada</option><option value="SAIDA" ${filtro === "SAIDA" ? "selected" : ""}>Saída</option></select></div>`;
}
$("busca-transacoes").closest(".form-group").insertAdjacentHTML("afterend", seletorMovimentacao("geral"));
function criarTabelaTransacoes(lista, contexto = "geral") {
    const filtro = filtrosMovimentacao[contexto];
    lista = lista.filter(t => !filtro || t.tipo === filtro);

    return `
        <div class="table-container">
            <table class="data-table">
                <thead>
                    <tr>
                        <th>Selecionar</th>
                        <th>Transação</th>
                        <th>Data e hora</th>
                        <th>Remetente</th>
                        <th>Destinatário</th>
                        <th>Valor</th>
                        <th>Modalidade</th>
                        <th>Resultado do modelo</th>
                        <th>Status atual</th>
                    </tr>
                </thead>

                <tbody>
                    ${lista.length ? lista.map(t => `
                        <tr>
                            <td data-label="Selecionar">
                                <input
                                    type="checkbox"
                                    data-selecionar-transacao="${t.id}"
                                    aria-label="Selecionar transação ${escapar(t.identificador)}"
                                    ${selecionadas.has(t.id) ? "checked" : ""}
                                >
                            </td>

                            <td data-label="Transação">
                                <button
                                    type="button"
                                    class="btn btn-tertiary"
                                    data-transacao="${t.id}">
                                    ${escapar(t.identificador)}
                                </button>
                            </td>

                            <td data-label="Data e hora">
                                ${formatarData(t.dataHora)}
                            </td>

                            <td data-label="Remetente">
                                ${escapar(t.remetente)}
                            </td>

                            <td data-label="Destinatário">
                                ${escapar(t.destinatario)}
                            </td>

                            <td data-label="Valor"
                                class="amount-medium">
                                ${valorTransacao(t)}
                            </td>

                            <td data-label="Modalidade">
                                ${formaPagamento(t.formaPagamento)}
                            </td>

                            <td data-label="Resultado do modelo">
                                ${criarBadge(t.classificacao)}
                            </td>

                            <td data-label="Status atual">
                                ${criarBadge(t.status)}
                            </td>
                        </tr>
                    `).join("") : `<tr><td colspan="9">Nenhuma transação encontrada.</td></tr>`}
                </tbody>
            </table>
        </div>
    `;
}

document.addEventListener("change", evento => {
    const seletor = evento.target.closest("[data-filtro-movimentacao]");
    if (!seletor) return;
    const contexto = seletor.dataset.filtroMovimentacao;
    filtrosMovimentacao[contexto] = seletor.value;
    if (contexto === "geral") renderizarTransacoes();
    else {
        const conta = contas.find(c => c.id === contaAtual) || contaAtual;
        const id = typeof conta === "object" ? conta?.id : conta;
        const tabela = $("movimentacoes-conta").querySelector(".table-container");
        tabela.outerHTML = criarTabelaTransacoes(transacoes.filter(t => t.contaId === id), "conta");
        atualizarSelecao();
        atualizarIcones();
    }
    document.querySelector(`[data-filtro-movimentacao="${contexto}"]`)?.focus();
});

function renderizarTransacoes() {
    const busca = normalizar(
        $("busca-transacoes").value
    );

    const inicio = $("data-inicial").value;
    const fim = $("data-final").value;
    const status = $("filtro-transacao").value;

    if (inicio && fim && inicio > fim) {
        $("lista-transacoes").innerHTML =
            estadoVazio("A data inicial não pode ser maior que a final.");

        atualizarIcones();
        return;
    }

    const filtradas = transacoes.filter(t => {
        const conta = contas.find(
            c => c.id === t.contaId
        );

        const texto = normalizar([
            t.identificador,
            t.remetente,
            t.destinatario,
            conta?.nome,
            conta?.numero,
            formaPagamento(t.formaPagamento)
        ].join(" "));

        const data = String(t.dataHora || "").slice(0, 10);

        return texto.includes(busca)
            && (!inicio || data >= inicio)
            && (!fim || data <= fim)
            && (!status || t.status === status);
    });

    $("lista-transacoes").innerHTML =
        criarTabelaTransacoes(filtradas);

    atualizarSelecao();
    atualizarIcones();
}

[
    "busca-transacoes",
    "data-inicial",
    "data-final",
    "filtro-transacao"
].forEach(id => {
    $(id).addEventListener(
        id === "busca-transacoes" ? "input" : "change",
        renderizarTransacoes
    );
});

function atualizarSelecao() {
    $("total-selecionadas").textContent =
        `${selecionadas.size} transações selecionadas`;

    $("btn-relatorio-selecionadas").disabled =
        selecionadas.size === 0;

    $$("[data-relatorio-selecionadas]").forEach(botao => {
        botao.disabled = selecionadas.size === 0;
    });

    $$("[data-selecionar-transacao]").forEach(input => {
        input.checked = selecionadas.has(
            Number(input.dataset.selecionarTransacao)
        );
    });
}

document.addEventListener("change", evento => {
    const input = evento.target.closest(
        "[data-selecionar-transacao]"
    );

    if (!input) return;

    const id = Number(
        input.dataset.selecionarTransacao
    );

    if (input.checked) {
        selecionadas.add(id);
    } else {
        selecionadas.delete(id);
    }

    atualizarSelecao();
});

function abrirTransacao(id) {
    const transacao = transacoes.find(
        t => t.id === Number(id)
    );

    if (!transacao) return;

    const conta = contas.find(
        c => c.id === transacao.contaId
    );

    const score = transacao.score == null
        ? "Não informado"
        : new Intl.NumberFormat("pt-BR", {
            style: "percent",
            maximumFractionDigits: 2
        }).format(transacao.score);

    $("detalhes-transacao").innerHTML = `
        <div class="form-grid">
            ${campoDetalhe(
        "Identificador",
        transacao.identificador
    )}

            ${campoDetalhe(
        "Conta",
        conta?.numero
    )}

            ${campoDetalhe(
        "Cliente",
        conta?.nome
    )}

            ${campoDetalhe(
        "Valor",
        valorTransacao(transacao)
    )}

            ${campoDetalhe(
        "Data e hora",
        formatarData(transacao.dataHora)
    )}

            ${campoDetalhe(
        "Modalidade",
        formaPagamento(transacao.formaPagamento)
    )}

            ${campoDetalhe(
        "Remetente",
        transacao.remetente
    )}

            ${campoDetalhe(
        "Destinatário",
        transacao.destinatario
    )}

            ${campoDetalhe(
        "Identificador do cartão",
        transacao.identificadorCartao
    )}

            ${campoDetalhe(
        "Score de fraude",
        score
    )}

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
        </div>

        <div class="form-actions">
            <button
                type="button"
                class="btn btn-primary"
                data-relatorio-transacao="${transacao.id}">
                Criar relatório
            </button>
        </div>
    `;

    abrirModal("modal-transacao");
    atualizarIcones();
}

function preencherContasRelatorio() {
    $("conta-relatorio").innerHTML = `
        <option value="">Selecione uma conta</option>

        ${contas.map(c => `
            <option value="${c.id}">
                ${escapar(c.numero)} — ${escapar(c.nome)}
            </option>
        `).join("")}
    `;
}

function preencherTransacoesRelatorio() {
    const contaId = Number($("conta-relatorio").value);
    $("transacoes-relatorio").innerHTML = transacoes.filter(t => t.contaId === contaId).map(t => `<option value="${t.id}" ${selecionadas.has(t.id) ? "selected" : ""}>${escapar(t.identificador)} — ${formatarMoeda(t.valor)}</option>`).join("");
}
$("transacoes-relatorio").addEventListener("change", () => {
    selecionadas.clear();
    for (const opcao of $("transacoes-relatorio").selectedOptions) selecionadas.add(Number(opcao.value));
    atualizarSelecao();
});

function prepararRelatorio(ids = [], contaId = null) {
    const escolhidas = transacoes.filter(
        t => ids.includes(t.id)
    );

    const contasSelecionadas = new Set(
        escolhidas.map(t => t.contaId)
    );

    if (contasSelecionadas.size > 1) {
        mostrarToast(
            "Selecione transações da mesma conta para este relatório.",
            "warning"
        );

        return;
    }

    fecharModal();

    preencherContasRelatorio();

    $("form-relatorio").reset();
    preencherTransacoesRelatorio();

    selecionadas.clear();

    escolhidas.forEach(t => {
        selecionadas.add(t.id);
    });

    const idConta = contaId
        ?? escolhidas[0]?.contaId;

    if (idConta != null) {
        $("conta-relatorio").value =
            String(idConta);
    }

    preencherTransacoesRelatorio();

    atualizarSelecao();

    navegar("relatorios");

    $("titulo-relatorio").focus();
}

$("conta-relatorio").addEventListener("change", () => {
    const contaId = Number(
        $("conta-relatorio").value
    );

    const escolhidas = transacoes.filter(
        t => selecionadas.has(t.id)
            && t.contaId === contaId
    );

    selecionadas.clear();

    escolhidas.forEach(t => {
        selecionadas.add(t.id);
    });

    preencherTransacoesRelatorio();

    atualizarSelecao();
});

$("btn-relatorio-selecionadas").addEventListener(
    "click",
    () => prepararRelatorio([...selecionadas])
);

$("btn-cancelar-relatorio").addEventListener("click", () => {
    $("form-relatorio").reset();
    preencherTransacoesRelatorio();

    selecionadas.clear();

    atualizarSelecao();

    navegar("dashboard");

    mostrarToast(
        "Criação de relatório cancelada.",
        "info"
    );
});

function abrirRelatorio(indice, registro = null) {
    const r = registro || relatorios[indice];
    if (!r) return;
    let modal = document.getElementById("modal-relatorio");
    if (!modal) {
        modal = document.createElement("div");
        modal.id = "modal-relatorio";
        modal.className = "modal-overlay";
        modal.hidden = true;
        document.body.appendChild(modal);
    }
    modal.innerHTML = `
        <section class="modal" role="dialog" aria-modal="true" aria-labelledby="titulo-modal-relatorio" style="max-height:90vh;overflow-y:auto">
            <div class="modal-header">
                <h2 id="titulo-modal-relatorio">${escapar(r.titulo)}</h2>
                <button type="button" class="icon-button" data-close-modal="modal-relatorio" aria-label="Fechar relatório"><i data-lucide="x"></i></button>
            </div>
            <div style="overflow-wrap:anywhere">
                <p>${criarBadge(r.situacao || "CONCLUIDA")}</p>
                <p><strong>Conta:</strong> ${escapar(r.conta)}</p>
                <p><strong>Transações:</strong> ${escapar(r.transacoes)}</p>
                <p><strong>Analista:</strong> ${escapar(r.analista)}</p>
                <p><strong>Data:</strong> ${formatarData(r.data)}</p>
                <h3>Parecer da investigação</h3>
                <p style="white-space:pre-wrap">${escapar(r.parecer)}</p>
            </div>
            <div class="modal-footer"><button type="button" class="btn btn-secondary" data-close-modal="modal-relatorio">Fechar</button></div>
        </section>`;
    abrirModal("modal-relatorio");
}

function renderizarRelatorios() {
    $("lista-relatorios").innerHTML = relatorios.length
        ? relatorios.map((r, indice) => `
            <article class="card" style="cursor:pointer" data-card-relatorio="${indice}">
                <div class="section-header">
                    <h3>${escapar(r.titulo)}</h3>
                    ${criarBadge("CONCLUIDA")}
                </div>
                <p><strong>Conta:</strong> ${escapar(r.conta)}</p>
                <p><strong>Analista:</strong> ${escapar(r.analista)}</p>
                <p><strong>Data:</strong> ${formatarData(r.data)}</p>
                <button type="button" class="btn btn-primary" data-ver-relatorio="${indice}">Visualizar relatório</button>
            </article>
        `).join("")
        : estadoVazio("Nenhum relatório registrado.");
    atualizarIcones();
}

$("lista-relatorios").addEventListener("click", evento => {
    const card = evento.target.closest("[data-card-relatorio]");
    if (card) abrirRelatorio(Number(card.dataset.cardRelatorio));
});

$("form-relatorio").addEventListener(
    "submit",
    async evento => {
        evento.preventDefault();

        const titulo = $("titulo-relatorio")
            .value.trim();

        const contaId = Number(
            $("conta-relatorio").value
        );

        const parecer = $("parecer-relatorio")
            .value.trim();

        const conta = contas.find(
            c => c.id === contaId
        );

        if (!titulo || !conta || !parecer) {
            mostrarToast(
                "Preencha todos os campos obrigatórios.",
                "warning"
            );

            return;
        }

        if (titulo.length > 150 || parecer.length > 2000) {
            mostrarToast(
                "O título deve ter até 150 caracteres e o parecer até 2.000.",
                "warning"
            );

            return;
        }

        const escolhidas = transacoes.filter(
            t => selecionadas.has(t.id)
                && t.contaId === contaId
        );

        if (!escolhidas.length) {
            mostrarToast(
                "Selecione pelo menos uma transação antes de continuar.",
                "warning"
            );

            return;
        }

        const botao = $("btn-salvar-relatorio");
        const textoOriginal = botao.textContent;

        botao.disabled = true;
        botao.textContent = "Salvando...";

        try {
            if (modoDemonstracao) {
                relatorios.unshift({
                    id: Date.now(),
                    titulo,
                    conta: conta.numero,
                    parecer,
                    transacoes: escolhidas
                        .map(t => t.identificador)
                        .join(", "),
                    analista: $("nome-analista").textContent,
                    data: new Date().toISOString()
                });

                mostrarToast(
                    "Relatório criado com sucesso.",
                    "success"
                );
            } else {
                await API.abrirInvestigacao(
                    titulo,
                    parecer,
                    escolhidas.map(t => t.id)
                );

                mostrarToast(
                    "Investigação aberta. O relatório final será gerado após a conclusão.",
                    "success"
                );
            }

            $("form-relatorio").reset();
            preencherTransacoesRelatorio();

            selecionadas.clear();

            atualizarSelecao();

            if (!modoDemonstracao) {
                await recarregarDados();
            } else {
                renderizarRelatorios();
                renderizarHistorico();
                renderizarDashboard();
            }

            navegar(
                modoDemonstracao
                    ? "relatorios"
                    : "analises"
            );
        } catch (erro) {
            mostrarToast(
                erro.message,
                "error"
            );
        } finally {
            botao.disabled = false;
            botao.textContent = textoOriginal;
        }
    }
);

function confirmarConclusao(contaId) {
    const conta = contas.find(
        c => c.id === Number(contaId)
    );

    if (!conta) return;

    $("titulo-confirmacao").textContent =
        "Concluir investigação";

    $("texto-confirmacao").textContent =
        "Informe o parecer final da investigação da conta "
        + conta.numero + ".";

    $("grupo-parecer").hidden = false;

    $("parecer-confirmacao").value = "";

    $("btn-confirmar-acao").disabled = true;

    acaoConfirmacao = async () => {
        const parecer = $("parecer-confirmacao")
            .value.trim();

        if (!parecer) return;

        if (parecer.length > 2000) {
            throw new Error(
                "O parecer deve ter até 2.000 caracteres."
            );
        }

        if (modoDemonstracao) {
            conta.situacao = "CONCLUIDA";

            relatorios.unshift({
                id: Date.now(),
                titulo: "Investigação da conta " + conta.numero,
                conta: conta.numero,
                parecer,
                transacoes: transacoes
                    .filter(t =>
                        t.contaId === conta.id
                        && t.classificacao === "SUSPEITA"
                    )
                    .map(t => t.identificador)
                    .join(", "),
                analista: $("nome-analista").textContent,
                data: new Date().toISOString()
            });
        } else {
            if (!conta.investigacaoId) {
                throw new Error(
                    "Nenhuma investigação vinculada à conta."
                );
            }

            await API.concluirInvestigacao(
                conta.investigacaoId,
                parecer
            );
        }

        fecharModal();

        mostrarToast(
            "Investigação concluída com sucesso.",
            "success"
        );

        if (modoDemonstracao) {
            renderizarDashboard();
            renderizarAnalises();
            renderizarContas();
            renderizarRelatorios();
            renderizarHistorico();
        } else {
            await recarregarDados();
        }

        abrirConta(conta.id);
    };

    abrirModal("modal-confirmacao");
}

$("parecer-confirmacao").addEventListener("input", () => {
    $("btn-confirmar-acao").disabled =
        !$("parecer-confirmacao").value.trim();
});

$("btn-confirmar-acao").addEventListener(
    "click",
    async () => {
        if (!acaoConfirmacao) return;

        const botao = $("btn-confirmar-acao");

        botao.disabled = true;

        try {
            await acaoConfirmacao();
        } catch (erro) {
            mostrarToast(
                erro.message,
                "error"
            );

            botao.disabled = false;
        }
    }
);
let registrosHistorico = [];
function renderizarHistorico() {
    const registros = modoDemonstracao
        ? contas.filter(c => c.situacao).map(c => ({
            cliente: c.numero,
            transacoes: transacoes
                .filter(t =>
                    t.contaId === c.id
                    && t.classificacao === "SUSPEITA"
                )
                .map(t => t.identificador)
                .join(", "),
            inicio: c.inicioAnalise,
            responsavel: c.responsavel,
            situacao: c.situacao
        }))
        : investigacoes.map(i => ({
            cliente: (i.contaIds || []).join(", "),
            transacoes: transacoes
                .filter(t =>
                    (i.transacaoIds || []).includes(t.id)
                )
                .map(t => t.identificador)
                .join(", "),
            inicio: i.dataAbertura,
            responsavel: i.analistaId
                ? "Analista " + i.analistaId
                : "Não atribuído",
            situacao: i.status
        }));

    registrosHistorico = registros;
    $("lista-historico").innerHTML = registros.length
        ? registros.map((r, indice) => {
            return `
            <tr>
                <td data-label="ID do cliente">
                    ${escapar(r.cliente)}
                </td>

                <td data-label="Transação">
                    ${String(r.transacoes || "").split(", ").map(codigo => {
                const t = transacoes.find(t => t.identificador === codigo);
                return t ? `<button type="button" class="btn btn-tertiary" data-transacao="${t.id}">${escapar(codigo)}</button>` : escapar(codigo);
            }).join(" ")}
                </td>

                <td data-label="Início da análise">
                    ${formatarData(r.inicio)}
                </td>

                <td data-label="Responsável">
                    ${escapar(r.responsavel)}
                </td>

                <td data-label="Situação">
                    ${criarBadge(r.situacao)}
                    <button type="button" class="btn btn-tertiary" data-historico-relatorio="${indice}">Visualizar relatório</button>
                </td>
            </tr>
        `; }).join("")
        : `
            <tr>
                <td colspan="5">
                    Nenhuma investigação registrada.
                </td>
            </tr>
        `;

    atualizarIcones();
}

$("lista-historico").addEventListener("click", evento => {
    const botao = evento.target.closest("[data-historico-relatorio]");
    if (!botao) return;
    const registro = registrosHistorico[Number(botao.dataset.historicoRelatorio)];
    if (!registro) return;
    const salvo = relatorios.find(r => r.conta === registro.cliente);
    abrirRelatorio(-1, {titulo: `Análise da conta ${registro.cliente}`, conta: registro.cliente,
        transacoes: registro.transacoes, analista: registro.responsavel || "Não atribuído", data: registro.inicio,
        parecer: "Parecer final ainda não registrado.", ...salvo, situacao: registro.situacao});
});

function renderizarNotificacoes() {
    const naoVisualizados = alertas.filter(
        a => !a.visualizado
    ).length;

    $("contador-alertas").textContent =
        naoVisualizados;

    $("contador-alertas").hidden =
        naoVisualizados === 0;

    $("btn-notificacoes").setAttribute(
        "aria-label",
        `${naoVisualizados} alertas não vistos`
    );

    const ordenados = [...alertas].sort(
        (a, b) =>
            new Date(b.dataHora)
            - new Date(a.dataHora)
    );

    $("lista-notificacoes").innerHTML =
        ordenados.length
            ? ordenados.map(a => `
                <button
                    type="button"
                    class="notification-item ${a.visualizado ? "" : "unread"}"
                    data-alerta="${a.id}">

                    <strong>
                        ${escapar(a.mensagem)}
                    </strong>

                    <span class="caption">
                        ${formatarData(a.dataHora)}
                    </span>
                </button>
            `).join("")
            : estadoVazio("Nenhuma notificação.");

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

$("fechar-notificacoes").addEventListener(
    "click",
    fecharPaineis
);

async function abrirAlerta(id) {
    const alerta = alertas.find(
        a => a.id === Number(id)
    );

    if (!alerta) return;

    if (modoDemonstracao) {
        alerta.visualizado = true;
    }

    renderizarNotificacoes();

    fecharPaineis();

    abrirTransacao(alerta.transacaoId);
}

function abrirModal(id) {
    const modal = $(id);

    if (!modal) return;

    if (modalAtual) {
        fecharModal();
    }

    focoAnterior = document.activeElement;

    modalAtual = modal;

    modal.hidden = false;

    document.body.style.overflow = "hidden";

    const app = $("app");

    if (!app.contains(modal)) {
        app.inert = true;
    }

    const primeiroCampo = modal.querySelector(
        "button:not([disabled]), input, textarea, select, [tabindex='0']"
    );

    primeiroCampo?.focus();

    atualizarIcones();
}

function fecharModal() {
    if (!modalAtual) return;

    modalAtual.hidden = true;

    modalAtual = null;

    $("app").inert = false;

    document.body.style.overflow = "";

    acaoConfirmacao = null;

    if (focoAnterior?.isConnected) {
        focoAnterior.focus();
    }

    focoAnterior = null;
}

document.addEventListener("keydown", evento => {
    if (evento.key === "Escape") {
        if (modalAtual) {
            fecharModal();
        } else {
            fecharPaineis();
        }

        return;
    }

    if (evento.key !== "Tab" || !modalAtual) {
        return;
    }

    const elementos = [
        ...modalAtual.querySelectorAll(
            "button:not([disabled]), input:not([disabled]), textarea:not([disabled]), select:not([disabled]), a[href], [tabindex='0']"
        )
    ].filter(elemento =>
        elemento.getClientRects().length > 0
    );

    if (!elementos.length) return;

    const primeiro = elementos[0];

    const ultimo = elementos[elementos.length - 1];

    if (
        evento.shiftKey
        && document.activeElement === primeiro
    ) {
        evento.preventDefault();

        ultimo.focus();
    } else if (
        !evento.shiftKey
        && document.activeElement === ultimo
    ) {
        evento.preventDefault();

        primeiro.focus();
    }
});

function mostrarToast(mensagem, tipo = "info") {
    const icones = {
        success: "circle-check",
        error: "circle-x",
        warning: "triangle-alert",
        info: "info"
    };

    const toast = document.createElement("div");

    toast.className = `toast toast-${tipo}`;

    toast.setAttribute(
        "role",
        tipo === "error" ? "alert" : "status"
    );

    toast.innerHTML = `
        <i
            class="toast-icon"
            data-lucide="${icones[tipo] || "info"}">
        </i>

        <span>${escapar(mensagem)}</span>

        <button
            type="button"
            class="icon-button"
            aria-label="Fechar mensagem">

            <i data-lucide="x"></i>
        </button>
    `;

    $("toast-container").appendChild(toast);

    toast.querySelector("button")
        .addEventListener("click", () => {
            toast.remove();
        });

    if (tipo !== "error") {
        setTimeout(() => toast.remove(), 5000);
    }

    atualizarIcones();
}

let conversaId = null;

let chatOcupado = false;

function adicionarMensagem(texto, autor) {
    const mensagem = document.createElement("div");

    mensagem.className =
        `chat-message ${autor}`;

    mensagem.textContent = texto;

    $("chat-mensagens").appendChild(mensagem);

    mensagem.scrollIntoView({
        block: "nearest"
    });
}

function respostaDemonstracao(pergunta) {
    const texto = normalizar(pergunta);
    if (/\b(obrigad[oa]|valeu|agradeco)\b/.test(texto)) return "Por nada, Coraline! Estou à disposição. 🛡️";
    if (/\b(tchau|ate logo|ate mais|boa noite,? ate)\b/.test(texto)) return "Até mais, Coraline! Conte comigo nas próximas investigações.";
    if (/\b(tudo\s+bem|td\s+bem|tudo\s+otimo|como vai|como voce esta|tudo certo)\b/.test(texto)) return "Tudo bem, Coraline! E com você? Estou pronto para ajudar nas investigações.";
    if (/\b(ola|oi|opa|bom dia|boa tarde|boa noite|e ai)\b/.test(texto)) return "Olá, Coraline! Como posso ajudar você hoje?";
    if (/\b(quem e voce|seu nome|o que voce faz|ajuda)\b/.test(texto)) return "Sou o Sensen, seu parceiro de investigação! Posso consultar alertas, transações e scores de fraude.";
    const conta = contas.find(c => c.id === 1);
    const minhas = transacoes.filter(t => t.contaId === conta?.id);
    const avisos = alertas.filter(a => minhas.some(t => t.id === a.transacaoId));
    const prefixo = `Conta ${conta?.numero || "não informada"}: `;
    const detalhe = t => `${t.identificador} (ID ${t.id}) — ${formatarMoeda(t.valor)} | ${formaPagamento(t.formaPagamento)} | ${statusConfig[t.classificacao]?.[0] || t.classificacao} | Score: ${Math.round(t.score * 100)}%`;
    const codigo = texto.match(/\b(\d{12})\b/);
    if (codigo) {
        const t = minhas.find(t => t.identificador === codigo[1]);
        return prefixo + (t ? detalhe(t) : "Transação não encontrada nesta conta.");
    }
    const id = texto.match(/(?:tx0*|#|\bid\s*|transacao\s+)(\d+)/i);
    if (id) {
        const t = minhas.find(t => t.id === Number(id[1]));
        return prefixo + (t ? detalhe(t) : "Transação não encontrada nesta conta.");
    }
    if (texto.includes("score")) {
        return prefixo + (minhas.length
            ? "Scores de fraude das transações:\n" + minhas.map(t => `${t.identificador} (ID ${t.id}) — Score: ${t.score != null && Number.isFinite(Number(t.score)) ? Math.round(Number(t.score) * 100) + "%" : "Não informado"}`).join("\n")
            : "Nenhuma transação encontrada nesta conta.");
    }
    if (texto.includes("alerta")) {
        const naoVistos = avisos.filter(a => !a.visualizado);
        if (texto.includes("nao visualiz")) return prefixo + `Você possui ${naoVistos.length} alerta(s) ainda não visualizado(s).`;
        return prefixo + `Você tem ${avisos.length} alerta(s), sendo ${naoVistos.length} não visualizado(s).`;
    }
    if (texto.includes("status") && texto.includes("conta")) return prefixo + (conta?.ativo ? "A conta está ativa." : "A conta está desativada.") + (conta?.bloqueado ? " Há saldo bloqueado." : "");
    if (texto.includes("especific") || texto.includes("consultar uma transacao")) return prefixo + "Informe o ID da transação. Exemplo: consultar transação 3.";
    if (texto.includes("suspeit")) {
        const lista = minhas.filter(t => t.classificacao === "SUSPEITA");
        return prefixo + (lista.length ? lista.map(detalhe).join("\n") : "Nenhuma transação suspeita encontrada.");
    }
    if (texto.includes("transa")) return prefixo + [...minhas].sort((a,b) => b.dataHora.localeCompare(a.dataHora)).map(detalhe).join("\n");
    return "Coraline, posso ajudar com alertas, contas e transações. Experimente uma das perguntas sugeridas.";
}

async function enviarMensagem(pergunta) {
    const texto = pergunta.trim();

    if (!texto || chatOcupado) return;

    chatOcupado = true;

    adicionarMensagem(texto, "user");

    $("chat-pergunta").value = "";

    $("chat-digitando").hidden = false;

    const botao = $("form-chat").querySelector(
        "button[type='submit']"
    );

    if (botao) {
        botao.disabled = true;
    }

    try {
        if (modoDemonstracao) {
            await new Promise(
                resolve => setTimeout(resolve, 600)
            );

            adicionarMensagem(
                respostaDemonstracao(texto),
                "assistant"
            );

            return;
        }

        const token = API.obterToken();

        if (!token) {
            throw new Error(
                "Faça login para utilizar o assistente."
            );
        }

        const resposta = await fetch("/api/chat", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json",
                "Authorization": "Bearer " + token
            },
            body: JSON.stringify({
                mensagem: texto,
                conversaId
            })
        });

        if (resposta.status === 401) {
            API.logout();

            window.location.replace("login.html");

            return;
        }

        if (!resposta.ok) {
            throw new Error(
                "O assistente está indisponível no momento."
            );
        }

        const dados = await resposta.json();

        if (!dados.resposta) {
            throw new Error(
                "Nenhuma resposta foi recebida."
            );
        }

        conversaId = dados.conversaId;

        adicionarMensagem(
            dados.resposta,
            "assistant"
        );
    } catch (erro) {
        adicionarMensagem(
            erro.message,
            "assistant"
        );
    } finally {
        chatOcupado = false;

        $("chat-digitando").hidden = true;

        if (botao) {
            botao.disabled = false;
        }

        $("chat-pergunta").focus();
    }
}

if (modoDemonstracao && !$("chat-mensagens").children.length) {
    adicionarMensagem("Olá, Coraline! Sou o Sensen, seu parceiro de investigação. Como posso ajudar você hoje?", "assistant");
}

$("form-chat").addEventListener(
    "submit",
    evento => {
        evento.preventDefault();

        enviarMensagem(
            $("chat-pergunta").value
        );
    }
);

$$(".chat-suggestions .chip").forEach(botao => {
    botao.addEventListener("click", () => {
        enviarMensagem(
            botao.textContent.trim()
        );
    });
});

$("btn-sair").addEventListener("click", () => {
    sessionStorage.removeItem("sentinela_analista_token");
    sessionStorage.removeItem("sentinela_analista_nome");
    sessionStorage.removeItem("sentinela_analista_email");
    window.location.replace("login.html");
});

document.addEventListener("click", async evento => {
    const elemento = evento.target.closest(
        "button, a"
    );

    if (!elemento) return;

    const dados = elemento.dataset;

    if (dados.page) {
        evento.preventDefault();

        navegar(dados.page);

        return;
    }

    if (dados.closeModal !== undefined) {
        fecharModal();

        return;
    }

    if (dados.conta !== undefined) {
        abrirConta(dados.conta);

        return;
    }

    if (dados.transacao !== undefined) {
        abrirTransacao(dados.transacao);

        return;
    }

    if (dados.alerta !== undefined) {
        await abrirAlerta(dados.alerta);

        return;
    }

    if (dados.relatorioTransacao !== undefined) {
        prepararRelatorio([
            Number(dados.relatorioTransacao)
        ]);

        return;
    }

    if (dados.relatorioConta !== undefined) {
        const contaId = Number(
            dados.relatorioConta
        );

        const ids = transacoes
            .filter(t =>
                t.contaId === contaId
                && t.classificacao === "SUSPEITA"
            )
            .map(t => t.id);

        prepararRelatorio(ids, contaId);

        return;
    }

    if (dados.relatorioSelecionadas !== undefined) {
        prepararRelatorio([...selecionadas]);

        return;
    }

    if (dados.concluir !== undefined) {
        confirmarConclusao(dados.concluir);

        return;
    }

    if (dados.iniciar !== undefined) {
        try {
            elemento.disabled = true;

            await API.iniciarInvestigacao(
                Number(dados.iniciar)
            );

            await recarregarDados();

            mostrarToast(
                "Investigação iniciada.",
                "success"
            );
        } catch (erro) {
            mostrarToast(
                erro.message,
                "error"
            );
        } finally {
            elemento.disabled = false;
        }

        return;
    }

    if (dados.recarregar !== undefined) {
        await recarregarDados();
    }
});

function renderizarTudo() {
    renderizarDashboard();

    renderizarAnalises();

    renderizarContas();

    renderizarTransacoes();

    renderizarRelatorios();

    renderizarHistorico();

    renderizarNotificacoes();

    preencherContasRelatorio();

    atualizarSelecao();

    atualizarIcones();
}

async function recarregarDados() {
    if (modoDemonstracao) {
        renderizarTudo();

        return;
    }

    if (!API.estaAutenticado()) {
        window.location.replace("login.html");

        return;
    }

    const listas = [
        "lista-analises",
        "lista-contas",
        "lista-transacoes",
        "lista-relatorios"
    ];

    listas.forEach(id => {
        $(id).innerHTML = estadoCarregando();
    });

    const indicadores = [
        "total-concluidas",
        "total-em-analise",
        "total-contas-suspeitas",
        "total-bloqueado",
        "total-transacoes",
        "total-suspeitas",
        "valor-suspeito",
        "percentual-suspeitas"
    ];

    indicadores.forEach(id => {
        $(id).textContent = "—";
    });

    try {
        await carregarDados();

        renderizarTudo();
    } catch (erro) {
        if (!API.estaAutenticado()) {
            window.location.replace("login.html");

            return;
        }

        listas.forEach(id => {
            $(id).innerHTML =
                estadoErro(erro.message);
        });

        $("dashboard-casos").innerHTML = `
            <tr>
                <td colspan="4">
                    ${estadoErro(erro.message)}
                </td>
            </tr>
        `;

        $("lista-historico").innerHTML = `
            <tr>
                <td colspan="5">
                    ${estadoErro(erro.message)}
                </td>
            </tr>
        `;

        mostrarToast(
            erro.message,
            "error"
        );

        atualizarIcones();
    }
}

async function iniciarSistema() {
    if (
        !modoDemonstracao
        && !API.estaAutenticado()
    ) {
        window.location.replace("login.html");

        return;
    }

    const pagina =
        location.hash.slice(1) || "dashboard";

    navegar(
        document.getElementById("page-" + pagina)
            ? pagina
            : "dashboard",
        false
    );

    if (modoDemonstracao) {
        carregarDemonstracao();

        renderizarTudo();
    } else {
        await recarregarDados();
    }
}

iniciarSistema();

function aplicarTema(tema) {
    document.documentElement.dataset.theme = tema;

    localStorage.setItem("sentinela_analista_tema", tema);

    const botao = $("btn-tema");
    const escuro = tema === "dark";

    botao.innerHTML = escuro
        ? '<i data-lucide="sun"></i>'
        : '<i data-lucide="moon"></i>';

    botao.setAttribute(
        "aria-label",
        escuro ? "Ativar tema claro" : "Ativar tema escuro"
    );

    atualizarIcones();
}

$("btn-tema").addEventListener("click", () => {
    const temaAtual = document.documentElement.dataset.theme;

    aplicarTema(temaAtual === "dark" ? "light" : "dark");
});

function carregarPerfil() {
    const nome = modoDemonstracao
        ? "Coraline"
        : sessionStorage.getItem("sentinela_analista_nome") || "Analista";

    const email = modoDemonstracao
        ? "analista@example.com"
        : sessionStorage.getItem("sentinela_analista_email") || "Não informado";

    $("nome-analista").textContent = nome;
    $("nome-perfil").textContent = nome;
    $("email-perfil").textContent = email;
    $("saudacao-nome").textContent = nome;

    const iniciais = nome
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map(parte => parte.charAt(0).toUpperCase())
        .join("");

    $("avatar-analista").textContent = iniciais;
    $("avatar-perfil").textContent = iniciais;
}

function fecharPerfil() {
    $("painel-perfil").hidden = true;

    $("btn-perfil").setAttribute("aria-expanded", "false");
}

$("btn-perfil").addEventListener("click", () => {
    const abrir = $("painel-perfil").hidden;

    fecharPaineis();

    carregarPerfil();

    $("painel-perfil").hidden = !abrir;

    $("btn-perfil").setAttribute(
        "aria-expanded",
        String(abrir)
    );
});

document.addEventListener("click", evento => {
    if (!$("perfil-wrapper").contains(evento.target)) {
        fecharPerfil();
    }
});

document.addEventListener("keydown", evento => {
    if (evento.key === "Escape" && !$("painel-perfil").hidden) {
        fecharPerfil();
        $("btn-perfil").focus();
    }
});

$("btn-sair-perfil").addEventListener("click", () => {
    $("btn-sair").click();
});



const temaSalvo = localStorage.getItem("sentinela_analista_tema");

aplicarTema(temaSalvo === "dark" ? "dark" : "light");

carregarPerfil();

window.matchMedia("(min-width: 1100px)").addEventListener("change", fecharPaineis);
document.addEventListener("click", e => { if (!$("menu-completo").hidden && !$("menu-completo").contains(e.target) && !$("btn-menu").contains(e.target) && !$("btn-mais").contains(e.target)) fecharPaineis(); });

window.addEventListener("pageshow", () => {
    if (!sessionStorage.getItem("sentinela_analista_token")) {
        window.location.replace("login.html");
    }
});