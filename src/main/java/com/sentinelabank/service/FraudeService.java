package com.sentinelabank.service;

import com.sentinelabank.dto.AnaliseInvestigacaoRequest;
import com.sentinelabank.dto.PrevisaoRequest;
import com.sentinelabank.dto.PrevisaoResponse;
import com.sentinelabank.enums.RiscoInvestigacao;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;

@Service
public class FraudeService {

    private static final BigDecimal LIMITE_SIMULACAO = new BigDecimal("3500");
    private final RestClient restClient;
    private final boolean mlHabilitado;

    public FraudeService(@Value("${sentinela.ml.url:http://localhost:8000}") String urlApi,
                         @Value("${sentinela.ml.habilitado:true}") boolean mlHabilitado,
                         @Value("${sentinela.ml.timeout-ms:2000}") long timeoutMs) {
        this.mlHabilitado = mlHabilitado;
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofMillis(timeoutMs));
        fabrica.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder().baseUrl(urlApi).requestFactory(fabrica).build();
    }

    public boolean mlHabilitado() {
        return mlHabilitado;
    }

    public PrevisaoResponse simular(BigDecimal valor) {
        boolean suspeita = valor.compareTo(LIMITE_SIMULACAO) >= 0;
        return new PrevisaoResponse(suspeita, suspeita ? 0.90 : 0.10);
    }

    public PrevisaoResponse analisar(PrevisaoRequest request) {
        var resposta = consultar("/prever", request, PrevisaoResponse.class);
        if (resposta.suspeita() == null || resposta.probabilidade() == null
                || !Double.isFinite(resposta.probabilidade())
                || resposta.probabilidade() < 0 || resposta.probabilidade() > 1) {
            throw new IllegalStateException("Resposta de classificação inválida.");
        }
        return resposta;
    }

    public RiscoInvestigacao analisarInvestigacao(AnaliseInvestigacaoRequest request) {
        var resposta = consultar("/prever/investigacoes", request, PrevisaoInvestigacao.class);
        if (resposta.risco() == null) {
            throw new IllegalStateException("Resposta de análise de investigação inválida.");
        }
        return resposta.risco();
    }

    private <T> T consultar(String rota, Object request, Class<T> tipo) {
        T resposta = restClient.post().uri(rota).contentType(MediaType.APPLICATION_JSON)
                .body(request).retrieve().body(tipo);
        if (resposta == null) {
            throw new IllegalStateException("Resposta vazia do serviço Python.");
        }
        return resposta;
    }

    private record PrevisaoInvestigacao(RiscoInvestigacao risco) {}
}
