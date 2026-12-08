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
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.InvestigacaoRepository;
import com.sentinelabank.repository.TransacaoRepository;
import com.sentinelabank.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "SENTINELA_JWT_SECRET=c2VncmVkby1maWN0aWNpby1hcGVuYXMtcGFyYS10ZXN0ZXM=",
        "SENTINELA_ANALISTA_BOOTSTRAP_KEY=Y2hhdmUtZGUtcHJvdmlzaW9uYW1lbnRvLXBhcmEtdGVzdGVz",
        "spring.datasource.url=jdbc:h2:mem:sentinelabank-teste"
})
@Import(DadosTeste.class)
class SentinelabankApplicationTests {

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
				.andExpect(jsonPath("$.urls.length()").value(6));
		mvc.perform(get("/v3/api-docs/auth"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/auth/login'].post").exists());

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
				 "nomeEstabelecimento":"Outra loja","documento":"11222333000181","perfil":"ANALISTA"}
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
		Conta outraConta = contaRepository.save(new Conta("0002", "Outra loja", "11222333000181", outroTitular));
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
