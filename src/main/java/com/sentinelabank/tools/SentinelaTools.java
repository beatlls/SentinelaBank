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

import java.util.List;

@Component
public class SentinelaTools {

    public static final String EMAIL_LOGADO = "emailLogado";

    private final AlertaService alertaService;
    private final TransacaoService transacaoService;
    private final ContaService contaService;

    public SentinelaTools(AlertaService alertaService,
                          TransacaoService transacaoService,
                          ContaService contaService) {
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

    private String emailLogado(ToolContext toolContext) {
        return (String) toolContext.getContext().get(EMAIL_LOGADO);
    }

    private Long idDaMinhaConta(ToolContext toolContext) {
        return contaService.buscarContaDoLojista(emailLogado(toolContext)).getId();
    }
}
