package com.sentinelabank.tools;

import com.sentinelabank.dto.AlertaResponse;
import com.sentinelabank.dto.ContaResponse;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.exception.AcessoNegadoException;
import com.sentinelabank.service.AlertaService;
import com.sentinelabank.service.ContaService;
import com.sentinelabank.service.TransacaoService;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.sentinelabank.dto.FiltroTransacao;
import com.sentinelabank.dto.InvestigacaoResponse;
import com.sentinelabank.dto.InvestigacaoRelatorio;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.repository.UsuarioRepository;
import com.sentinelabank.service.InvestigacaoService;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

@Component
public class SentinelaTools {

    public static final String EMAIL_LOGADO = "emailLogado";

    private final AlertaService alertaService;
    private final TransacaoService transacaoService;
    private final ContaService contaService;
    private final UsuarioRepository usuarios;
    private final InvestigacaoService investigacoes;

    public SentinelaTools(AlertaService alertaService,
                          TransacaoService transacaoService,
                          ContaService contaService, UsuarioRepository usuarios, InvestigacaoService investigacoes) {
        this.usuarios = usuarios;
        this.investigacoes = investigacoes;
        this.alertaService = alertaService;
        this.transacaoService = transacaoService;
        this.contaService = contaService;
    }

    @Tool(description = "Mostra os dados e o status (ativa ou desativada) da conta do lojista que está conversando")
    public ContaResponse consultarMinhaConta(ToolContext toolContext) {
        return contaService.buscarMinhaConta(emailLogado(toolContext));
    }

    @Tool(description = "Lista os alertas de fraude da conta do lojista. O campo 'visualizado' diz se ele já viu o alerta")
    public List<AlertaResponse> listarMeusAlertas(ToolContext toolContext) {
        return alertaService.listarPorConta(idDaMinhaConta(toolContext));
    }

    @Tool(description = "Lista as transações da conta do lojista, com valor, forma de pagamento, classificação e score de fraude")
    public List<TransacaoResponse> listarMinhasTransacoes(ToolContext toolContext) {
        return transacaoService.listarPorConta(idDaMinhaConta(toolContext));
    }

    @Tool(description = "Consulta uma transação do lojista pelo ID e informa se ela é suspeita de fraude")
    public TransacaoResponse consultarTransacao(@ToolParam(description = "ID da transação") Long transacaoId, ToolContext toolContext) {
        TransacaoResponse transacao = transacaoService.buscarPorId(transacaoId);

        if (!transacao.contaId().equals(idDaMinhaConta(toolContext))) {
            throw new AcessoNegadoException("Desculpe, essa transação não pertence à sua conta.");
        }
        return transacao;
    }

    private void exigirAnalista(ToolContext contexto) {
        String email = emailLogado(contexto);
        if (email == null || email.isBlank()) throw new AcessoNegadoException("Usuário não autenticado.");
        usuarios.findByEmail(email.toLowerCase(java.util.Locale.ROOT))
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()) && u.possuiPerfil(PerfilUsuario.ANALISTA))
                .orElseThrow(() -> new AcessoNegadoException("Consulta exclusiva do analista."));
    }

    @Tool(description = "Analista: lista contas comerciais e seus status")
    public List<ContaResponse> listarContasAnalista(ToolContext contexto) {
        exigirAnalista(contexto);
        return contaService.listar(emailLogado(contexto), null);
    }

    @Tool(description = "Analista: consulta transações por classificação e status. Use null para filtros não solicitados")
    public List<TransacaoResponse> listarTransacoesAnalista(
            @ToolParam(required = false, description = "Classificação, por exemplo SUSPEITA") ClassificacaoFraude classificacao,
            @ToolParam(required = false, description = "Status, por exemplo BLOQUEADA, LIBERADA ou EM_ANALISE") StatusTransacao status,
            ToolContext contexto) {
        exigirAnalista(contexto);
        return transacaoService.listar(List.of(), new FiltroTransacao(null, null, classificacao, status));
    }

    @Tool(description = "Analista: calcula quantidade e valor total exato das transações filtradas")
    public Map<String, Object> resumirTransacoesAnalista(
            @ToolParam(required = false, description = "Classificação, por exemplo SUSPEITA") ClassificacaoFraude classificacao,
            @ToolParam(required = false, description = "Status, por exemplo BLOQUEADA") StatusTransacao status,
            ToolContext contexto) {
        var lista = listarTransacoesAnalista(classificacao, status, contexto);
        return Map.of("quantidade", lista.size(), "valorTotal", lista.stream().map(TransacaoResponse::valor).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Tool(description = "Analista: consulta uma transação pelo ID interno")
    public TransacaoResponse consultarTransacaoAnalista(@ToolParam(description = "ID interno") Long id, ToolContext contexto) {
        exigirAnalista(contexto);
        return transacaoService.buscarPorId(id);
    }

    @Tool(description = "Analista: lista alertas de fraude")
    public List<AlertaResponse> listarAlertasAnalista(ToolContext contexto) {
        exigirAnalista(contexto);
        return alertaService.listarTodos();
    }

    @Tool(description = "Analista: lista investigações e seus status")
    public List<InvestigacaoResponse> listarInvestigacoesAnalista(ToolContext contexto) {
        exigirAnalista(contexto);
        return investigacoes.listar();
    }

    @Tool(description = "Analista: consulta relatório e transações vinculadas a uma investigação")
    public InvestigacaoRelatorio consultarRelatorioAnalista(@ToolParam(description = "ID da investigação") Long id, ToolContext contexto) {
        exigirAnalista(contexto);
        return investigacoes.relatorio(id);
    }

    private String emailLogado(ToolContext toolContext) {
        return (String) toolContext.getContext().get(EMAIL_LOGADO);
    }

    private Long idDaMinhaConta(ToolContext toolContext) {
        return contaService.buscarContaDoLojista(emailLogado(toolContext)).getId();
    }
}
