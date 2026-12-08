package com.sentinelabank.dto;

import java.util.List;

public record InvestigacaoRelatorio(InvestigacaoResponse investigacao, List<TransacaoResponse> transacoes) {}
