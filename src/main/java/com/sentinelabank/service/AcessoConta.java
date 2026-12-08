package com.sentinelabank.service;

import com.sentinelabank.repository.AlertaRepository;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.TransacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("acessoConta")
@RequiredArgsConstructor
public class AcessoConta {

    private final ContaRepository contas;
    private final TransacaoRepository transacoes;
    private final AlertaRepository alertas;

    public boolean titular(Long contaId, String email) {
        return contas.existsByIdAndTitularEmail(contaId, email);
    }

    public boolean titularDaTransacao(Long id, String email) {
        return transacoes.existsByIdAndContaTitularEmail(id, email);
    }

    public boolean titularDoAlerta(Long id, String email) {
        return alertas.existsByIdAndTransacaoContaTitularEmail(id, email);
    }
}
