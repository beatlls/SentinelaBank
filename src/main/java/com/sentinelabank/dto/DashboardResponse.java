package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        Indicadores consolidado,
        List<Estabelecimento> estabelecimentos,
        List<EvolucaoDiaria> evolucaoSuspeitas,
        List<PadraoEntreContas> padroes
) {
    public record Indicadores(long totalTransacoes, long quantidadeSuspeitas, BigDecimal valorSuspeitas,
                              @Schema(description = "Suspeitas divididas pelo total de transações, entre 0 e 1")
                              BigDecimal proporcaoSuspeitas) {}

    public record Estabelecimento(Long contaId, String nomeEstabelecimento, Indicadores indicadores) {}

    public record EvolucaoDiaria(LocalDate data, long quantidadeSuspeitas, BigDecimal valorSuspeitas) {}

    public record PadraoEntreContas(String regra, String identificadorCartao, List<Long> contaIds, long ocorrencias) {}
}
