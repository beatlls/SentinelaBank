package com.sentinelabank.service;

import com.sentinelabank.dto.PrevisaoRequest;
import com.sentinelabank.dto.PrevisaoResponse;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.repository.TransacaoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class FraudeService {

    private static final Logger log = LoggerFactory.getLogger(FraudeService.class);
    private static final BigDecimal LIMITE_PLANO_B = new BigDecimal("3500");

    private final TransacaoRepository transacaoRepository;
    private final RestClient restClient;
    private final boolean mlHabilitado;

    public FraudeService(TransacaoRepository transacaoRepository,
                         @Value("${sentinela.ml.url:http://localhost:8000}") String urlApi,
                         @Value("${sentinela.ml.habilitado:true}") boolean mlHabilitado,
                         @Value("${sentinela.ml.timeout-ms:2000}") long timeoutMs) {
        this.transacaoRepository = transacaoRepository;
        this.mlHabilitado = mlHabilitado;

        // Sem timeout, uma API travada travaria o cadastro da transação.
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofMillis(timeoutMs));
        fabrica.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(urlApi)
                .requestFactory(fabrica)
                .build();
    }

    /** Devolve a probabilidade de fraude, entre 0 e 1. */
    public double analisar(Transacao transacao) {
        if (!mlHabilitado) {
            return planoB(transacao);
        }
        try {
            PrevisaoResponse resposta = restClient.post()
                    .uri("/prever")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(montarRequisicao(transacao))
                    .retrieve()
                    .body(PrevisaoResponse.class);

            if (resposta == null || resposta.probabilidade() == null) {
                throw new IllegalStateException("Resposta vazia da API de ML");
            }
            return resposta.probabilidade();
        } catch (RuntimeException e) {
            // API fora do ar, lenta ou com erro: o sistema continua funcionando.
            log.warn("API de ML indisponível ({}). Usando o plano B.", e.getMessage());
            return planoB(transacao);
        }
    }

    private PrevisaoRequest montarRequisicao(Transacao transacao) {
        LocalDateTime dataHora = transacao.getDataHora();
        // A transação atual já foi salva antes desta chamada, então entra na contagem.
        // Isso bate com o dataset: lá, transacoes_24h vai de 1 a 8 (a própria conta).
        long transacoes24h = transacaoRepository.countByContaIdAndDataHoraBetween(
                transacao.getConta().getId(), dataHora.minusHours(24), dataHora);

        return new PrevisaoRequest(
                transacao.getValor().doubleValue(),
                dataHora.toString(),
                transacoes24h);
    }

    /** Regra antiga, usada quando a API Python não responde. */
    private double planoB(Transacao transacao) {
        if (transacao.getValor().compareTo(LIMITE_PLANO_B) >= 0) {
            return 0.90;
        }
        return 0.10;
    }
}
