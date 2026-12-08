package com.sentinelabank.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Situação da transação", enumAsRef = true)
public enum StatusTransacao {
    PENDENTE_CLASSIFICACAO, LIBERADA, EM_ANALISE, BLOQUEADA
}
