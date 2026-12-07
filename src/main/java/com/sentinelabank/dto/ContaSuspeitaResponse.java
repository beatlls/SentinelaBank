package com.sentinelabank.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ContaSuspeitaResponse(
        Long contaId,
        String numeroConta,
        String nomeEstabelecimento,
        Long quantidadeTransacoesSuspeitas,
        BigDecimal valorTotalSuspeito,
        LocalDateTime ultimaTransacaoSuspeita) {
}
