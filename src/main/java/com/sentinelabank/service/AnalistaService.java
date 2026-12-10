package com.sentinelabank.service;

import com.sentinelabank.dto.CadastroAnalistaRequest;
import com.sentinelabank.dto.CadastroAnalistaResponse;
import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.exception.AcessoNegadoException;
import com.sentinelabank.exception.ConflitoException;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AnalistaService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;
    private final JdbcTemplate jdbc;

    @Transactional
    public CadastroAnalistaResponse cadastrar(CadastroAnalistaRequest request, boolean provisionamento) {
        if (provisionamento) {
            // O bloqueio de provisionamento é compartilhado entre instâncias e liberado no commit.
            jdbc.execute("select pg_advisory_xact_lock(hashtext('sentinelabank'), hashtext('provisionamento_analista'))");
            if (usuarios.existsByPerfil(PerfilUsuario.ANALISTA)) {
                throw new AcessoNegadoException("O provisionamento inicial já foi concluído. Autentique-se como analista.");
            }
        }
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (request.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException("A senha deve ter no máximo 72 bytes em UTF-8.");
        }
        verificarEmailDisponivel(email);
        Usuario analista = new Usuario(request.nome().strip(), email, senhas.encode(request.senha()), PerfilUsuario.ANALISTA);
        analista = usuarios.save(analista);
        return new CadastroAnalistaResponse(analista.getId(), analista.getNome(), analista.getEmail(), analista.getPerfil());
    }

    private void verificarEmailDisponivel(String email) {
        if (usuarios.existsByEmail(email)) {
            throw new ConflitoException("Já existe um usuário cadastrado com esse e-mail.");
        }
    }
}
