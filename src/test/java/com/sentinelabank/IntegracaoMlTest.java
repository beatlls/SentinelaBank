package com.sentinelabank;

import com.sentinelabank.config.DadosTeste;
import com.sentinelabank.dto.TransacaoRequest;
import com.sentinelabank.entity.Investigacao;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.OrigemClassificacao;
import com.sentinelabank.enums.RiscoInvestigacao;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.repository.AlertaRepository;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.InvestigacaoRepository;
import com.sentinelabank.repository.TransacaoRepository;
import com.sentinelabank.repository.UsuarioRepository;
import com.sentinelabank.service.ProcessadorClassificacao;
import com.sentinelabank.service.TransacaoService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "SENTINELA_JWT_SECRET=c2VncmVkby1maWN0aWNpby1hcGVuYXMtcGFyYS10ZXN0ZXM=",
        "spring.datasource.url=jdbc:h2:mem:ml-integracao-teste",
        "sentinela.ml.habilitado=true",
        "sentinela.ml.intervalo-ms=3600000"
})
@Import(DadosTeste.class)
class IntegracaoMlTest {

    private static final AtomicInteger modo = new AtomicInteger(503);
    private static final AtomicReference<String> pedidoTransacao = new AtomicReference<>();
    private static final AtomicReference<String> pedidoInvestigacao = new AtomicReference<>();
    private static final HttpServer servidor = iniciarServidor();

    @Autowired private TransacaoService transacaoService;
    @Autowired private ProcessadorClassificacao processador;
    @Autowired private ContaRepository contas;
    @Autowired private TransacaoRepository transacoes;
    @Autowired private AlertaRepository alertas;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private InvestigacaoRepository investigacoes;

    @DynamicPropertySource
    static void configurar(DynamicPropertyRegistry registry) {
        registry.add("sentinela.ml.url", () -> "http://127.0.0.1:" + servidor.getAddress().getPort());
    }

    @AfterAll
    static void encerrar() {
        servidor.stop(0);
    }

    @Test
    void falhaMantemPendenteEARecuperacaoGravaScoreOriginalAlertaERiscoDoCaso() {
        Long contaId = contas.findByTitularEmail("lojista@teste.com").orElseThrow().getId();
        var data = LocalDateTime.of(2026, 12, 9, 16, 40);
        var primeira = transacaoService.registrar(new TransacaoRequest(
                "ml-1", new BigDecimal("7000"), data, FormaPagamento.PIX, null, contaId));
        transacaoService.registrar(new TransacaoRequest(
                "ml-2", new BigDecimal("6000"), data, FormaPagamento.PIX, null, contaId));
        var analista = usuarios.findByEmail("analista@teste.com").orElseThrow();
        var caso = new Investigacao("Caso de teste", "Classificação automática", analista,
                List.of(transacoes.findById(primeira.id()).orElseThrow()));
        caso.iniciar();
        caso.concluir("Parecer humano preservado.");
        Long casoId = investigacoes.save(caso).getId();

        assertThat(pedidoTransacao.get()).isNull();
        processador.processarPendencias();
        assertThat(transacaoService.buscarPorId(primeira.id()).status()).isEqualTo(StatusTransacao.PENDENTE_CLASSIFICACAO);
        assertThat(transacaoService.buscarPorId(primeira.id()).scoreFraude()).isNull();
        assertThat(alertas.findByTransacaoContaId(contaId)).isEmpty();
        assertThat(pedidoInvestigacao.get()).isNull();

        modo.set(422);
        processador.processarPendencias();
        assertThat(transacaoService.buscarPorId(primeira.id()).scoreFraude()).isNull();

        modo.set(200);
        processador.processarPendencias();
        processador.processarPendencias();
        var resultado = transacaoService.buscarPorId(primeira.id());
        assertThat(pedidoTransacao.get()).contains("\"transacoes24h\":2");
        assertThat(resultado.classificacao()).isEqualTo(ClassificacaoFraude.SUSPEITA);
        assertThat(resultado.origemClassificacao()).isEqualTo(OrigemClassificacao.MODELO);
        assertThat(resultado.scoreFraude()).isEqualTo(0.731234);
        assertThat(alertas.findByTransacaoContaId(contaId)).hasSize(2);
        assertThat(pedidoInvestigacao.get()).contains("\"transacoesSuspeitas\":1");
        var revisada = investigacoes.findById(casoId).orElseThrow();
        assertThat(revisada.getRiscoAutomatico()).isEqualTo(RiscoInvestigacao.ATENCAO);
        assertThat(revisada.getParecer()).isEqualTo("Parecer humano preservado.");
    }

    private static HttpServer iniciarServidor() {
        try {
            var servico = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servico.createContext("/prever", exchange -> {
                try (exchange) {
                    var pedido = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    boolean investigacao = exchange.getRequestURI().getPath().equals("/prever/investigacoes");
                    (investigacao ? pedidoInvestigacao : pedidoTransacao).set(pedido);
                    int estado = modo.get();
                    String corpo = estado == 503 ? "{}"
                            : estado == 422 ? "{\"suspeita\":true,\"probabilidade\":1.2}"
                            : investigacao ? "{\"risco\":\"ATENCAO\"}"
                            : "{\"suspeita\":true,\"probabilidade\":0.731234}";
                    byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(estado == 503 ? 503 : 200, bytes.length);
                    exchange.getResponseBody().write(bytes);
                }
            });
            servico.start();
            return servico;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
