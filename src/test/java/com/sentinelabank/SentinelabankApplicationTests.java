package com.sentinelabank;

import com.sentinelabank.config.DadosTeste;
import com.jayway.jsonpath.JsonPath;

import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Investigacao;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.enums.StatusInvestigacao;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.exception.TratadorDeErros;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.InvestigacaoRepository;
import com.sentinelabank.repository.TransacaoRepository;
import com.sentinelabank.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "SENTINELA_JWT_SECRET=c2VncmVkby1maWN0aWNpby1hcGVuYXMtcGFyYS10ZXN0ZXM=",
        "SENTINELA_ANALISTA_BOOTSTRAP_KEY=Y2hhdmUtZGUtcHJvdmlzaW9uYW1lbnRvLXBhcmEtdGVzdGVz",
        "sentinela.ml.habilitado=false"
})
@Import(DadosTeste.class)
class SentinelabankApplicationTests extends BancoPostgresTeste {

	@Autowired
	private InvestigacaoRepository investigacaoRepository;
	@Autowired
	private TransacaoRepository transacaoRepository;
	@Autowired
	private UsuarioRepository usuarioRepository;
	@Autowired
	private ContaRepository contaRepository;
	@Autowired
	private EntityManager entityManager;
	@Autowired
	private WebApplicationContext webApplicationContext;
	@Autowired
	@Qualifier("springSecurityFilterChain")
	private Filter securityFilter;

	@Test
	void contextLoads() {
	}

	@Test
	void liberaCorsApenasParaAsOrigensDosFrontendsSemDispensarAutenticacao() throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).addFilters(securityFilter).build();
		String lojistas = "https://meek-rugelach-2a7c22.netlify.app";
		var origens = List.of(lojistas, "https://lingering-shape-3151.thaynlim.workers.dev",
				"http://localhost:5500", "http://127.0.0.1:5500");

		for (String origem : origens) {
			mvc.perform(options("/auth/login")
					.header(HttpHeaders.ORIGIN, origem)
					.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
					.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type,authorization"))
					.andExpect(status().isOk())
					.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origem))
					.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600"))
					.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
		}

		mvc.perform(options("/auth/login")
				.header(HttpHeaders.ORIGIN, "https://fora-da-lista.example")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));

		mvc.perform(get("/investigacoes/1/relatorio").header(HttpHeaders.ORIGIN, lojistas))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, lojistas))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition"));
	}

	@Test
	void publicaDocumentacaoComSchemasDosDtos() throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
				.addFilters(securityFilter)
				.build();

		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/transacoes'].post.summary").exists())
				.andExpect(jsonPath("$.components.schemas.TransacaoRequest.properties.valor").exists())
				.andExpect(jsonPath("$.components.schemas.CadastroLojistaRequest.properties.senha.writeOnly")
						.value(true))
				.andExpect(jsonPath("$.components.schemas.CadastroLojistaResponse.properties.senhaHash").doesNotExist());
		mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
		mvc.perform(get("/v3/api-docs/swagger-config"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.urls.length()").value(9));
		mvc.perform(get("/v3/api-docs/chat"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/chat'].post").exists());
		mvc.perform(get("/v3/api-docs/auth"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/auth/login'].post").exists());
		mvc.perform(get("/v3/api-docs/dashboards"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.paths['/dashboards/conjunto'].get").exists());
		mvc.perform(get("/v3/api-docs/investigacoes"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.paths['/investigacoes'].post").exists());

		List<String> grupos = List.of("alertas", "analistas", "contas", "lojistas", "transacoes");
		for (String grupo : grupos) {
			var documentacao = mvc.perform(get("/v3/api-docs/{grupo}", grupo))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.paths['/" + grupo + "']").exists());
			for (String outroGrupo : grupos) {
				if (!grupo.equals(outroGrupo)) {
					documentacao.andExpect(jsonPath("$.paths['/" + outroGrupo + "']").doesNotExist());
				}
			}
		}
	}

	@Test
	@Transactional
	void rejeitaDocumentoJaUsadoPorOutraConta() throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).addFilters(securityFilter).build();
		String cadastro = """
				{"nome":"Outra lojista","email":"documento@teste.com","senha":"senha-de-teste",
				 "nomeEstabelecimento":"Outro estabelecimento","documento":"%s"}
				""";
		String conflito = "Já existe uma conta cadastrada com esse CPF ou CNPJ.";
		mvc.perform(post("/lojistas").contentType(MediaType.APPLICATION_JSON)
				.content(cadastro.formatted("11.222.333/0001-81")))
				.andExpect(status().isConflict()).andExpect(jsonPath("$.message").value(conflito));
		assertThat(usuarioRepository.existsByEmail("documento@teste.com")).isFalse();
		mvc.perform(post("/lojistas").contentType(MediaType.APPLICATION_JSON)
				.content(cadastro.formatted("529.982.247-25"))).andExpect(status().isCreated());

		String token = fazerLogin(mvc, "documento@teste.com", "senha-de-teste");
		String atualizacao = """
				{"nomeEstabelecimento":"Outro estabelecimento","documento":"%s"}
				""";
		mvc.perform(put("/contas/minha").header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON).content(atualizacao.formatted("52998224725")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.documento").value("52998224725"));
		mvc.perform(put("/contas/minha").header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON).content(atualizacao.formatted("11.222.333/0001-81")))
				.andExpect(status().isConflict()).andExpect(jsonPath("$.message").value(conflito));
	}

	@Test
	@Transactional
	void bancoImpedeDocumentoDuplicadoETraduzParaConflito() {
		Usuario titular = usuarioRepository.save(
				new Usuario("Outra lojista", "documento-banco@teste.com", "hash", PerfilUsuario.LOJISTA));
		var conta = new Conta("doc-duplicado", "Outro estabelecimento", "11222333000181", titular);

		assertThatThrownBy(() -> contaRepository.saveAndFlush(conta))
				.isInstanceOfSatisfying(DataIntegrityViolationException.class, ex -> {
					var resposta = new TratadorDeErros().violacaoDeIntegridade(ex);
					assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
					assertThat(resposta.getBody().message())
							.isEqualTo("Já existe uma conta cadastrada com esse CPF ou CNPJ.");
				});
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	@Transactional
	void analisaContasERefleteDecisaoParaLojistaSemAlterarClassificacao(boolean golpeConfirmado) throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).addFilters(securityFilter).build();
		String analista = fazerLogin(mvc, "analista@teste.com", "senha12345");
		String lojista = fazerLogin(mvc, "lojista@teste.com", "senha12345");
		Conta primeira = contaRepository.findByTitularEmail("lojista@teste.com").orElseThrow();
		Usuario titular = usuarioRepository.save(new Usuario("Outro", "painel@teste.com", "hash", PerfilUsuario.LOJISTA));
		Conta segunda = contaRepository.save(new Conta("9080", "Loja dois", "52998224725", titular));
		String selecionadas = primeira.getId() + "," + segunda.getId();

		mvc.perform(multipart("/transacoes/conta/{id}/importar", segunda.getId())
				.file(csv("imp-1,6000.00,2026-12-07T12:00:00,CREDITO,cartao-teste"))
				.header(HttpHeaders.AUTHORIZATION, lojista)).andExpect(status().isForbidden());
		String importadas = mvc.perform(multipart("/transacoes/conta/{id}/importar", segunda.getId())
				.file(csv("\"imp,1\",6000.00,2026-12-07T12:00:00,CREDITO,cartao-teste"))
				.header(HttpHeaders.AUTHORIZATION, analista)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.dados[0].identificadorExterno").value("imp,1"))
				.andExpect(jsonPath("$.dados[0].classificacao").value("SUSPEITA"))
				.andReturn().getResponse().getContentAsString();
		Number transacaoImportada = JsonPath.read(importadas, "$.dados[0].id");
		String vendasLojista = mvc.perform(multipart("/transacoes/conta/{id}/importar", primeira.getId())
				.file(csv("imp-2,7000.00,2026-12-07T14:00:00,CREDITO,cartao-teste",
						"imp-3,50.00,2026-12-08T14:00:00,PIX,"))
				.header(HttpHeaders.AUTHORIZATION, lojista)).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		Number vendaSuspeita = JsonPath.read(vendasLojista, "$.dados[0].id");
		Number vendaLiberada = JsonPath.read(vendasLojista, "$.dados[1].id");

		mvc.perform(get("/transacoes").header(HttpHeaders.AUTHORIZATION, analista)
				.param("contaIds", selecionadas).param("inicio", "2026-12-07T00:00:00")
				.param("fim", "2026-12-07T23:59:59").param("classificacao", "SUSPEITA").param("status", "EM_ANALISE"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.length()").value(2));
		mvc.perform(get("/dashboards/meu").header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.consolidado.totalTransacoes").value(2));
		mvc.perform(get("/dashboards/conjunto").header(HttpHeaders.AUTHORIZATION, lojista)
				.param("contaIds", selecionadas)).andExpect(status().isForbidden());
		mvc.perform(get("/dashboards/conjunto").header(HttpHeaders.AUTHORIZATION, analista)
				.param("contaIds", primeira.getId() + "," + primeira.getId()))
				.andExpect(status().isUnprocessableContent());
		mvc.perform(get("/dashboards/conjunto").header(HttpHeaders.AUTHORIZATION, analista)
				.param("contaIds", selecionadas).param("inicio", "2026-12-07").param("fim", "2026-12-07"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.dados.consolidado.totalTransacoes").value(2))
				.andExpect(jsonPath("$.dados.consolidado.valorSuspeitas").value(13000))
				.andExpect(jsonPath("$.dados.evolucaoSuspeitas[0].data").value("2026-12-07"))
				.andExpect(jsonPath("$.dados.padroes[0].ocorrencias").value(2));

		String criacao = """
				{"titulo":"Revisão de cartão","descricao":"Verificar operação","transacaoIds":[%d,%d,%d]}
				""".formatted(transacaoImportada.longValue(), vendaSuspeita.longValue(), vendaLiberada.longValue());
		String aberta = mvc.perform(post("/investigacoes").header(HttpHeaders.AUTHORIZATION, analista)
				.contentType(MediaType.APPLICATION_JSON).content(criacao)).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		Number id = JsonPath.read(aberta, "$.dados.id");
		mvc.perform(patch("/investigacoes/{id}/iniciar", id).header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isForbidden());
		mvc.perform(patch("/investigacoes/{id}/iniciar", id).header(HttpHeaders.AUTHORIZATION, analista))
				.andExpect(status().isOk());
		mvc.perform(patch("/investigacoes/{id}/concluir", id).header(HttpHeaders.AUTHORIZATION, analista)
				.contentType(MediaType.APPLICATION_JSON).content("{\"parecer\":\"Operação revisada.\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe se a investigação confirmou o golpe."));
		mvc.perform(get("/transacoes/{id}", vendaSuspeita).header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.status").value("EM_ANALISE"));
		String conclusao = """
				{"parecer":"Operação revisada.","golpeConfirmado":%b}
				""".formatted(golpeConfirmado);
		mvc.perform(patch("/investigacoes/{id}/concluir", id).header(HttpHeaders.AUTHORIZATION, analista)
				.contentType(MediaType.APPLICATION_JSON).content(conclusao))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.status").value("CONCLUIDA"));
		entityManager.flush();
		entityManager.clear();

		String statusFinal = golpeConfirmado ? "BLOQUEADA" : "LIBERADA";
		mvc.perform(get("/transacoes/{id}", vendaSuspeita).header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.status").value(statusFinal))
				.andExpect(jsonPath("$.dados.classificacao").value("SUSPEITA"));
		mvc.perform(get("/transacoes/{id}", vendaLiberada).header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.status").value("LIBERADA"));
		mvc.perform(get("/investigacoes/{id}/relatorio", id).header(HttpHeaders.AUTHORIZATION, analista))
				.andExpect(status().isOk()).andExpect(jsonPath("$.dados.transacoes[0].status").value(statusFinal))
				.andExpect(jsonPath("$.dados.transacoes[0].classificacao").value("SUSPEITA"))
				.andExpect(jsonPath("$.dados.transacoes[0].scoreFraude").value(0.9));
	}

	@Test
	void reverteLoteCsvQuandoUmaLinhaEhInvalida() throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).addFilters(securityFilter).build();
		String lojista = fazerLogin(mvc, "lojista@teste.com", "senha12345");
		Long contaId = contaRepository.findByTitularEmail("lojista@teste.com").orElseThrow().getId();
		mvc.perform(multipart("/transacoes/conta/{id}/importar", contaId)
				.file(csv("lote-reverter,120.00,2026-12-07T12:00:00,PIX,",
						"lote-invalido,-1.00,2026-12-07T12:00:00,PIX,"))
				.header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Linha 3:")));
		assertThat(transacaoRepository.existsByIdentificadorExterno("lote-reverter")).isFalse();
	}

	private MockMultipartFile csv(String... linhas) {
		String conteudo = "identificadorExterno,valor,dataHora,formaPagamento,identificadorCartao\n"
				+ String.join("\n", linhas);
		return new MockMultipartFile("arquivo", "transacoes.csv", "text/csv",
				conteudo.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	@Test
	@Transactional
	void cadastraAnalistaSomenteComAutorizacao() throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).addFilters(securityFilter).build();
		String chave = "Y2hhdmUtZGUtcHJvdmlzaW9uYW1lbnRvLXBhcmEtdGVzdGVz";
		String dados = """
				{"nome":"Analista novo","email":"%s","senha":"senha-de-teste-123"}
				""";
		String cadastro = dados.formatted("NOVO@teste.com");
		mvc.perform(post("/analistas").contentType(MediaType.APPLICATION_JSON).content(cadastro))
				.andExpect(status().isUnauthorized());
		String lojista = fazerLogin(mvc, "lojista@teste.com", "senha12345");
		mvc.perform(post("/analistas").header(HttpHeaders.AUTHORIZATION, lojista)
				.header("X-Chave-Provisionamento", chave).contentType(MediaType.APPLICATION_JSON).content(cadastro))
				.andExpect(status().isForbidden());
		mvc.perform(post("/analistas").header("X-Chave-Provisionamento", chave)
				.contentType(MediaType.APPLICATION_JSON).content(cadastro))
				.andExpect(status().isForbidden());

		usuarioRepository.delete(usuarioRepository.findByEmail("analista@teste.com").orElseThrow());
		usuarioRepository.flush();
		mvc.perform(post("/analistas").header("X-Chave-Provisionamento", chave)
				.contentType(MediaType.APPLICATION_JSON).content(cadastro))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.dados.email").value("novo@teste.com"))
				.andExpect(jsonPath("$.dados.perfil").value("ANALISTA"))
				.andExpect(jsonPath("$.dados.senhaHash").doesNotExist());
		assertThat(contaRepository.findByTitularEmail("novo@teste.com")).isEmpty();
		mvc.perform(post("/analistas").header("X-Chave-Provisionamento", chave)
				.contentType(MediaType.APPLICATION_JSON).content(dados.formatted("segundo@teste.com")))
				.andExpect(status().isForbidden());

		String analista = fazerLogin(mvc, "novo@teste.com", "senha-de-teste-123");
		mvc.perform(post("/analistas").header(HttpHeaders.AUTHORIZATION, analista)
				.contentType(MediaType.APPLICATION_JSON).content(dados.formatted("invalido")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe um e-mail válido."));
		mvc.perform(post("/analistas").header(HttpHeaders.AUTHORIZATION, analista)
				.contentType(MediaType.APPLICATION_JSON).content(cadastro))
				.andExpect(status().isConflict());
		mvc.perform(post("/analistas").header(HttpHeaders.AUTHORIZATION, analista)
				.contentType(MediaType.APPLICATION_JSON).content(dados.formatted("segundo@teste.com")))
				.andExpect(status().isCreated());
	}

	@Test
	void retornaMensagemDeValidacaoNoCadastro() throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).addFilters(securityFilter).build();
		mvc.perform(post("/lojistas").contentType(MediaType.APPLICATION_JSON).content("""
				{"nome":"Camille","email":"lojista","senha":"********",
				 "nomeEstabelecimento":"Loja","documento":"68821669.083011"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe um e-mail válido."))
				.andExpect(jsonPath("$.timestamp").doesNotExist());
		mvc.perform(post("/lojistas").contentType(MediaType.APPLICATION_JSON).content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("JSON inválido ou com valores incompatíveis."));
	}

	@Test
	@Transactional
	void autenticaComJwtEAplicaPerfilETitularidade() throws Exception {
		var mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).addFilters(securityFilter).build();
		Long conta = contaRepository.findByTitularEmail("lojista@teste.com").orElseThrow().getId();
		mvc.perform(get("/contas/minha")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").exists());
		mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"lojista@teste.com\",\"senha\":\"incorreta\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("E-mail ou senha inválidos."));
		String analista = fazerLogin(mvc, "analista@teste.com", "senha12345");
		String lojista = fazerLogin(mvc, "LOJISTA@teste.com", "senha12345");
		mvc.perform(get("/contas/minha").header(HttpHeaders.AUTHORIZATION, lojista + "x"))
				.andExpect(status().isUnauthorized());
		mvc.perform(get("/contas/minha").header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.dados.id").value(conta));
		mvc.perform(get("/contas/minha").header(HttpHeaders.AUTHORIZATION, analista))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.message").exists());
		mvc.perform(get("/contas").header(HttpHeaders.AUTHORIZATION, analista)).andExpect(status().isOk());
		mvc.perform(get("/contas").header(HttpHeaders.AUTHORIZATION, lojista)).andExpect(status().isForbidden());

		String cadastro = mvc.perform(post("/lojistas").contentType(MediaType.APPLICATION_JSON).content("""
				{"nome":"Outro","email":"cadastro@teste.com","senha":"outra-senha",
				 "nomeEstabelecimento":"Outra loja","documento":"52998224725","perfil":"ANALISTA"}
				""")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		Number outraConta = JsonPath.read(cadastro, "$.dados.conta.id");
		assertThat(JsonPath.<Integer>read(cadastro, "$.status")).isEqualTo(201);
		assertThat(usuarioRepository.findByEmail("cadastro@teste.com").orElseThrow().getPerfil())
				.isEqualTo(PerfilUsuario.LOJISTA);
		mvc.perform(get("/contas/{id}", outraConta).header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isForbidden());
		mvc.perform(get("/transacoes/conta/{id}", outraConta).header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isForbidden());
		mvc.perform(get("/transacoes/conta/{id}", outraConta).header(HttpHeaders.AUTHORIZATION, analista))
				.andExpect(status().isOk());
		mvc.perform(get("/transacoes/conta/{id}", conta).header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isOk());
		String transacao = """
				{"identificadorExterno":"teste-jwt","valor":30.00,"dataHora":"2026-12-07T15:00:00",
				 "formaPagamento":"PIX","contaId":%d}
				""";
		mvc.perform(post("/transacoes").header(HttpHeaders.AUTHORIZATION, lojista)
				.contentType(MediaType.APPLICATION_JSON).content(transacao.formatted(outraConta.longValue())))
				.andExpect(status().isForbidden());
		mvc.perform(post("/transacoes").header(HttpHeaders.AUTHORIZATION, lojista)
				.contentType(MediaType.APPLICATION_JSON).content(transacao.formatted(conta)))
				.andExpect(status().isCreated());

		var usuario = usuarioRepository.findByEmail("lojista@teste.com").orElseThrow();
		usuario.setAtivo(false);
		usuarioRepository.saveAndFlush(usuario);
		mvc.perform(get("/contas/minha").header(HttpHeaders.AUTHORIZATION, lojista))
				.andExpect(status().isUnauthorized());
	}

	private String fazerLogin(MockMvc mvc, String email, String senha)
			throws Exception {
		String resposta = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(email, senha)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.dados.expiraEm").value(900))
				.andReturn().getResponse().getContentAsString();
		return "Bearer " + JsonPath.<String>read(resposta, "$.dados.token");
	}

	@Test
	@Transactional
	void persisteInvestigacaoComMultiplasTransacoesEPermiteCompartilhaLas() {
		Usuario analista = usuarioRepository.findByEmail("analista@teste.com").orElseThrow();
		Conta conta = contaRepository.findAll().getFirst();
		Transacao primeira = criarTransacao("pedido-1", conta);
		Usuario outroTitular = usuarioRepository.save(
				new Usuario("Outro lojista", "outro@example.com", "hash-de-teste", PerfilUsuario.LOJISTA));
		Conta outraConta = contaRepository.save(new Conta("0002", "Outra loja", "52998224725", outroTitular));
		Transacao segunda = criarTransacao("pedido-2", outraConta);

		assertThatThrownBy(() -> new Investigacao("Título", "Descrição", analista, List.of()))
				.isInstanceOf(RegraNegocioException.class);
		assertThatThrownBy(() -> new Investigacao("Título", "Descrição", conta.getTitular(), List.of(primeira)))
				.isInstanceOf(RegraNegocioException.class);

		Investigacao investigacao = new Investigacao("Título", "Descrição", analista, List.of(primeira, segunda));
		assertThatThrownBy(() -> investigacao.concluir("Parecer")).isInstanceOf(RegraNegocioException.class);
		investigacao.iniciar();
		assertThatThrownBy(() -> investigacao.concluir(" ")).isInstanceOf(RegraNegocioException.class);
		investigacao.concluir("Parecer");
		Long id = investigacaoRepository.save(investigacao).getId();
		Long outroId = investigacaoRepository.save(
				new Investigacao("Outro caso", "Descrição", analista, List.of(primeira))).getId();
		entityManager.flush();
		entityManager.clear();

		Investigacao salva = investigacaoRepository.findById(id).orElseThrow();
		assertThat(salva.getAnalista().getId()).isEqualTo(analista.getId());
		assertThat(salva.getStatus()).isEqualTo(StatusInvestigacao.CONCLUIDA);
		assertThat(salva.getDataConclusao()).isNotNull();
		assertThat(salva.getParecer()).isEqualTo("Parecer");
		assertThat(salva.getTransacoes()).extracting(Transacao::getId)
				.containsExactlyInAnyOrder(primeira.getId(), segunda.getId());
		assertThat(investigacaoRepository.findById(outroId).orElseThrow().getTransacoes())
				.extracting(Transacao::getId).containsExactly(primeira.getId());
	}

	private Transacao criarTransacao(String identificadorExterno, Conta conta) {
		Transacao transacao = new Transacao();
		transacao.setIdentificadorExterno(identificadorExterno);
		transacao.setValor(new BigDecimal("100.00"));
		transacao.setDataHora(LocalDateTime.now());
		transacao.setFormaPagamento(FormaPagamento.PIX);
		transacao.setConta(conta);
		return transacaoRepository.save(transacao);
	}

}
