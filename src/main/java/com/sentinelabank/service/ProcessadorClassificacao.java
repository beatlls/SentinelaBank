package com.sentinelabank.service;

import com.sentinelabank.dto.AnaliseInvestigacaoRequest;
import com.sentinelabank.dto.PrevisaoRequest;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.repository.InvestigacaoRepository;
import com.sentinelabank.repository.TransacaoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "sentinela.ml.habilitado", havingValue = "true", matchIfMissing = true)
public class ProcessadorClassificacao {

    private static final Logger log = LoggerFactory.getLogger(ProcessadorClassificacao.class);
    private static final PageRequest LOTE = PageRequest.of(0, 10);

    private final TransacaoRepository transacoes;
    private final InvestigacaoRepository investigacoes;
    private final TransacaoService transacaoService;
    private final FraudeService fraudeService;
    private final TransactionTemplate leitura;
    private final TransactionTemplate escrita;
    private long ultimaTransacao;
    private long ultimaInvestigacao;

    public ProcessadorClassificacao(TransacaoRepository transacoes, InvestigacaoRepository investigacoes,
                                   TransacaoService transacaoService, FraudeService fraudeService,
                                   PlatformTransactionManager gerenciador) {
        this.transacoes = transacoes;
        this.investigacoes = investigacoes;
        this.transacaoService = transacaoService;
        this.fraudeService = fraudeService;
        this.leitura = new TransactionTemplate(gerenciador);
        this.leitura.setReadOnly(true);
        this.escrita = new TransactionTemplate(gerenciador);
    }

    @Scheduled(fixedDelayString = "${sentinela.ml.intervalo-ms:5000}",
            initialDelayString = "${sentinela.ml.intervalo-ms:5000}")
    public synchronized void processarPendencias() {
        var idsTransacoes = transacoes.idsPendentes(ClassificacaoFraude.NAO_CLASSIFICADA, ultimaTransacao, LOTE);
        idsTransacoes.forEach(this::processarTransacao);
        ultimaTransacao = idsTransacoes.size() < LOTE.getPageSize() ? 0 : idsTransacoes.getLast();

        var idsInvestigacoes = investigacoes.idsPendentes(ultimaInvestigacao, LOTE);
        idsInvestigacoes.forEach(this::processarInvestigacao);
        ultimaInvestigacao = idsInvestigacoes.size() < LOTE.getPageSize() ? 0 : idsInvestigacoes.getLast();
    }

    private void processarTransacao(Long id) {
        try {
            var request = leitura.execute(status -> transacoes.findById(id)
                    .filter(t -> t.getClassificacao() == ClassificacaoFraude.NAO_CLASSIFICADA)
                    .map(t -> {
                        var dataHora = t.getDataHora();
                        long total = transacoes.countByContaIdAndDataHoraBetween(
                                t.getConta().getId(), dataHora.minusHours(24), dataHora);
                        return new PrevisaoRequest(t.getValor().doubleValue(), dataHora.toString(), total);
                    }).orElse(null));
            if (request != null) {
                var previsao = fraudeService.analisar(request);
                transacaoService.salvarClassificacao(id, previsao);
            }
        } catch (RuntimeException ex) {
            log.warn("Classificação da transação {} segue pendente ({}).", id, ex.getClass().getSimpleName());
        }
    }

    private void processarInvestigacao(Long id) {
        try {
            var request = leitura.execute(status -> prepararInvestigacao(id));
            if (request != null) {
                var risco = fraudeService.analisarInvestigacao(request);
                escrita.executeWithoutResult(status -> investigacoes.findBloqueadaById(id)
                        .ifPresent(i -> i.registrarRiscoAutomatico(risco)));
            }
        } catch (RuntimeException ex) {
            log.warn("Análise da investigação {} segue pendente ({}).", id, ex.getClass().getSimpleName());
        }
    }

    private AnaliseInvestigacaoRequest prepararInvestigacao(Long id) {
        var investigacao = investigacoes.findById(id).orElse(null);
        if (investigacao == null || investigacao.getRiscoAutomatico() != null) {
            return null;
        }
        var vinculadas = investigacao.getTransacoes();
        long suspeitas = 0;
        Set<Long> contas = new HashSet<>();
        var contasPorCartao = new HashMap<String, Set<Long>>();
        for (var transacao : vinculadas) {
            if (transacao.getClassificacao() == ClassificacaoFraude.NAO_CLASSIFICADA) {
                return null;
            }
            if (transacao.getClassificacao() == ClassificacaoFraude.SUSPEITA) {
                suspeitas++;
                Long contaId = transacao.getConta().getId();
                contas.add(contaId);
                String cartao = transacao.getIdentificadorCartao();
                if (cartao != null && !cartao.isBlank()) {
                    contasPorCartao.computeIfAbsent(cartao, ignorado -> new HashSet<>()).add(contaId);
                }
            }
        }
        boolean padrao = contasPorCartao.values().stream().anyMatch(ids -> ids.size() > 1);
        return new AnaliseInvestigacaoRequest(vinculadas.size(), suspeitas, contas.size(), padrao);
    }
}
