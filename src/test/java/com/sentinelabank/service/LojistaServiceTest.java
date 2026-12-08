package com.sentinelabank.service;

import com.sentinelabank.dto.CadastroLojistaRequest;
import com.sentinelabank.dto.CadastroLojistaResponse;
import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.exception.ConflitoException;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)   // liga o Mockito neste teste
class LojistaServiceTest {

    @Mock private UsuarioRepository usuarioRepository;   // de mentira
    @Mock private ContaRepository contaRepository;       // de mentira
    @Mock private PasswordEncoder passwordEncoder;       // de mentira

    @InjectMocks private LojistaService lojistaService;   // o de verdade, recebendo os mocks

    private CadastroLojistaRequest request(String email, String documento) {
        return new CadastroLojistaRequest("Ana Maciel", email, "senhaForte123", "Doceria da Ana", documento);
    }

    // Faz os mocks se comportarem como se o banco tivesse salvado e gerado ids
    private void simularSalvamentos() {
        when(passwordEncoder.encode("senhaForte123")).thenReturn("$2a$hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(contaRepository.existsByNumero(anyString())).thenReturn(false);
        when(contaRepository.save(any(Conta.class))).thenAnswer(inv -> {
            Conta c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });
    }

    @Test
    @DisplayName("RF01: cadastra usuário LOJISTA + conta ativa, com senha criptografada")
    void cadastraLojistaComConta() {
        // Prepara
        when(usuarioRepository.existsByEmail("ana@doceria.com")).thenReturn(false);
        simularSalvamentos();

        // Executa (repare: e-mail com espaços e maiúsculas, CNPJ com máscara)
        CadastroLojistaResponse resposta = lojistaService.cadastrar(
                request("  ANA@Doceria.com ", "11.222.333/0001-81"));

        // Confere: o ArgumentCaptor "captura" o usuário que foi passado para o save
        ArgumentCaptor<Usuario> usuario = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuario.capture());
        assertThat(usuario.getValue().getSenhaHash()).isEqualTo("$2a$hash");
        assertThat(usuario.getValue().getEmail()).isEqualTo("ana@doceria.com");

        assertThat(resposta.usuarioId()).isEqualTo(1L);
        assertThat(resposta.conta().documento()).isEqualTo("11222333000181");
        assertThat(resposta.conta().ativo()).isTrue();
        assertThat(resposta.conta().numero()).matches("\\d{8}-\\d");
    }

    @Test
    @DisplayName("RN16: o cadastro público sempre cria perfil LOJISTA")
    void cadastroPublicoNuncaCriaAnalista() {
        when(usuarioRepository.existsByEmail(anyString())).thenReturn(false);
        simularSalvamentos();

        lojistaService.cadastrar(request("ana@doceria.com", "529.982.247-25"));

        ArgumentCaptor<Usuario> usuario = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuario.capture());
        assertThat(usuario.getValue().getPerfil()).isEqualTo(PerfilUsuario.LOJISTA);
    }

    @Test
    @DisplayName("RN01: não cadastra dois usuários com o mesmo e-mail")
    void naoCadastraEmailDuplicado() {
        when(usuarioRepository.existsByEmail("ana@doceria.com")).thenReturn(true);

        assertThatThrownBy(() -> lojistaService.cadastrar(request("ana@doceria.com", "11222333000181")))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe um usuário cadastrado com esse e-mail.");

        // never(): garante que NADA foi salvo
        verify(usuarioRepository, never()).save(any());
        verify(contaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Documento inválido não é aceito")
    void naoCadastraDocumentoInvalido() {
        when(usuarioRepository.existsByEmail(anyString())).thenReturn(false);

        assertThatThrownBy(() -> lojistaService.cadastrar(request("ana@doceria.com", "11.222.333/0001-00")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Documento inválido");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN02: se o número sorteado já existe, gera outro")
    void geraOutroNumeroQuandoJaExiste() {
        // 1ª chamada devolve true (já existe), 2ª devolve false (livre)
        when(contaRepository.existsByNumero(anyString())).thenReturn(true, false);

        String numero = lojistaService.gerarNumeroUnico();

        assertThat(numero).matches("\\d{8}-\\d");
        verify(contaRepository, times(2)).existsByNumero(anyString());
    }
}
