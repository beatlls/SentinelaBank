package com.sentinelabank.dto;

import com.sentinelabank.entity.Investigacao;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.StatusInvestigacao;
import com.sentinelabank.enums.RiscoInvestigacao;

import java.time.LocalDateTime;
import java.util.List;

public record InvestigacaoResponse(Long id, String titulo, String descricao, Long analistaId,
                                  StatusInvestigacao status, LocalDateTime dataAbertura,
                                  LocalDateTime dataConclusao, String parecer, List<Long> contaIds,
                                  List<Long> transacaoIds, boolean analiseAutomaticaSolicitada,
                                  RiscoInvestigacao riscoAutomatico) {

    public static InvestigacaoResponse from(Investigacao investigacao) {
        var transacoes = investigacao.getTransacoes();
        return new InvestigacaoResponse(investigacao.getId(), investigacao.getTitulo(), investigacao.getDescricao(),
                investigacao.getAnalista().getId(), investigacao.getStatus(), investigacao.getDataAbertura(),
                investigacao.getDataConclusao(), investigacao.getParecer(),
                transacoes.stream().map(t -> t.getConta().getId()).distinct().sorted().toList(),
                transacoes.stream().map(Transacao::getId).sorted().toList(),
                Boolean.TRUE.equals(investigacao.getAnaliseAutomaticaSolicitada()), investigacao.getRiscoAutomatico());
    }
}
