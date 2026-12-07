package com.sentinelabank.service;

import com.sentinelabank.dto.AtualizarContaRequest;
import com.sentinelabank.dto.ContaResponse;
import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.exception.AcessoNegadoException;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContaServiceTest {

    @Mock private ContaRepository contaRepository;
    @Mock private UsuarioRepository usuarioRepository;

    @InjectMocks private ContaService contaService;

    private Usuario ana;        // lojista, dona da conta 10
    private Usuario bruno;      // outro lojista
    private Usuario analista;
    private Conta contaDaAna;

    // @BeforeEach roda antes de CADA teste: cada teste começa com dados limpos
    @BeforeEach
    void setUp() {
        ana = usuario(1L, "ana@doceria.com", PerfilUsuario.LOJISTA);
        bruno = usuario(2L, "bruno@pet.com", PerfilUsuario.LOJISTA);
        analista = usuario(3L, "carla@banco.com", PerfilUsuario.ANALISTA);

        contaDaAna = new Conta("12345678-9", "Doceria da Ana", "11222333000181", ana);
        contaDaAna.setId(10L);
    }

    private static Usuario usuario(Long id, String email, PerfilUsuario perfil) {
        Usuario u = new Usuario("Nome", email, "hash", perfil);
        u.setId(id);
        return u;
    }

    // Simula "esta pessoa está logada"
    private void logado(Usuario u) {
        when(usuarioRepository.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
    }

    @Test
    @DisplayName("RF04: lojista consulta a própria conta")
    void lojistaConsultaPropriaConta() {
        logado(ana);
        when(contaRepository.findByTitularId(1L)).thenReturn(Optional.of(contaDaAna));

        ContaResponse resposta = contaService.buscarMinhaConta("ana@doceria.com");

        assertThat(resposta.id()).isEqualTo(10L);
        assertThat(resposta.nomeEstabelecimento()).isEqualTo("Doceria da Ana");
    }

    @Test
    @DisplayName("RF06: lojista atualiza nome e documento do estabelecimento")
    void lojistaAtualizaDados() {
        logado(ana);
        when(contaRepository.findByTitularId(1L)).thenReturn(Optional.of(contaDaAna));
        when(contaRepository.save(any(Conta.class))).thenAnswer(inv -> inv.getArgument(0));

        ContaResponse resposta = contaService.atualizarMinhaConta("ana@doceria.com",
                new AtualizarContaRequest("Doceria da Ana ME", "529.982.247-25"));

        assertThat(resposta.nomeEstabelecimento()).isEqualTo("Doceria da Ana ME");
        assertThat(resposta.documento()).isEqualTo("52998224725");
        assertThat(resposta.numero()).isEqualTo("12345678-9");   // o número não muda
    }

    @Test
    @DisplayName("RN05: lojista não consulta a conta de outro lojista")
    void lojistaNaoVeContaDeOutro() {
        logado(bruno);
        when(contaRepository.findById(10L)).thenReturn(Optional.of(contaDaAna));

        assertThatThrownBy(() -> contaService.buscarPorId("bruno@pet.com", 10L))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    @DisplayName("RN05: lojista consulta a própria conta pelo id")
    void lojistaVePropriaContaPorId() {
        logado(ana);
        when(contaRepository.findById(10L)).thenReturn(Optional.of(contaDaAna));

        assertThat(contaService.buscarPorId("ana@doceria.com", 10L).id()).isEqualTo(10L);
    }

    @Test
    @DisplayName("RF05: analista consulta a conta de qualquer lojista")
    void analistaVeQualquerConta() {
        logado(analista);
        when(contaRepository.findById(10L)).thenReturn(Optional.of(contaDaAna));

        assertThat(contaService.buscarPorId("carla@banco.com", 10L).id()).isEqualTo(10L);
    }

    @Test
    @DisplayName("RN06: só analista lista todas as contas")
    void lojistaNaoListaTodasAsContas() {
        logado(ana);

        assertThatThrownBy(() -> contaService.listar("ana@doceria.com", null))
                .isInstanceOf(AcessoNegadoException.class);
        verify(contaRepository, never()).findAll();
    }

    @Test
    @DisplayName("RF05: analista lista as contas")
    void analistaListaContas() {
        logado(analista);
        when(contaRepository.findAll()).thenReturn(List.of(contaDaAna));

        assertThat(contaService.listar("carla@banco.com", null)).hasSize(1);
    }

    @Test
    @DisplayName("Sem usuário logado, o acesso é negado")
    void semLoginNegaAcesso() {
        assertThatThrownBy(() -> contaService.buscarMinhaConta(null))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    @DisplayName("Analista desativa uma conta ativa")
    void analistaDesativaConta() {
        logado(analista);
        when(contaRepository.findById(10L)).thenReturn(Optional.of(contaDaAna));
        when(contaRepository.save(any(Conta.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(contaService.desativar("carla@banco.com", 10L).ativo()).isFalse();
    }

    @Test
    @DisplayName("Lojista não pode desativar conta")
    void lojistaNaoDesativaConta() {
        logado(ana);

        assertThatThrownBy(() -> contaService.desativar("ana@doceria.com", 10L))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    @DisplayName("RN04: conta ativa pode registrar transação")
    void contaAtivaAceitaTransacao() {
        when(contaRepository.findById(10L)).thenReturn(Optional.of(contaDaAna));

        assertThat(contaService.buscarContaAtivaParaTransacao(10L)).isSameAs(contaDaAna);
    }

    @Test
    @DisplayName("RN04: conta desativada não registra transação")
    void contaDesativadaNaoAceitaTransacao() {
        contaDaAna.desativar();
        when(contaRepository.findById(10L)).thenReturn(Optional.of(contaDaAna));

        assertThatThrownBy(() -> contaService.buscarContaAtivaParaTransacao(10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("desativada");
    }
}