package com.sentinelabank.dto;

import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.enums.TipoMovimentacao;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransacaoResponse(

        Long id,
        String identificadorExterno,
        BigDecimal valor,
        LocalDateTime dataHora,
        FormaPagamento formaPagamento,
        ClassificacaoFraude classificacao,
        Double scoreFraude,
        StatusTransacao status,
        String identificadorCartao,
        Long contaId,
        TipoMovimentacao tipoMovimentacao,
        String remetente,
        String destinatario) {
}