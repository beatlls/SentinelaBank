package com.sentinelabank.dto;

public record AnaliseInvestigacaoRequest(long totalTransacoes, long transacoesSuspeitas,
                                         long contasComSuspeitas, boolean cartaoSuspeitoEmMultiplasContas) {}
