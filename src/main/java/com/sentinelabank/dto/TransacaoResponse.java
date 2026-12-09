package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.OrigemClassificacao;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.StatusTransacao;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Dados da transação e resultado da análise de fraude")
public record TransacaoResponse(

        Long id,
        String identificadorExterno,
        BigDecimal valor,
        LocalDateTime dataHora,
        FormaPagamento formaPagamento,
        ClassificacaoFraude classificacao,
        @Schema(description = "Score entre 0 e 1, ausente enquanto a transação está pendente", minimum = "0", maximum = "1", example = "0.90")
        Double scoreFraude,
        StatusTransacao status,
        String identificadorCartao,
        @Schema(description = "ID da conta comercial", example = "1")
        Long contaId,
        @Schema(description = "Origem do resultado. Ausente em transações pendentes ou anteriores a este campo.")
        OrigemClassificacao origemClassificacao) {
    public static TransacaoResponse from(Transacao transacao) {
        return new TransacaoResponse(transacao.getId(), transacao.getIdentificadorExterno(), transacao.getValor(),
                transacao.getDataHora(), transacao.getFormaPagamento(), transacao.getClassificacao(),
                transacao.getScoreFraude(), transacao.getStatus(), transacao.getIdentificadorCartao(),
                transacao.getConta().getId(), transacao.getOrigemClassificacao());
    }
}
