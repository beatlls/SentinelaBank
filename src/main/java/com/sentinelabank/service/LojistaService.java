package com.sentinelabank.service;


import com.sentinelabank.dto.CadastroLojistaRequest;
import com.sentinelabank.dto.CadastroLojistaResponse;
import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.exception.ConflitoException;
import com.sentinelabank.exception.DocumentoEmUsoException;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.Locale;


@Service
public class LojistaService {

    //SecureRandom gera números aleatórios difícies de advinhar
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final ContaRepository contaRepository;
    private final PasswordEncoder passwordEncoder;

    public LojistaService(UsuarioRepository usuarioRepository,
                          ContaRepository contaRepository,
                          PasswordEncoder passwordEncoder)
    {
        this.usuarioRepository = usuarioRepository;
        this.contaRepository = contaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CadastroLojistaResponse cadastrar(CadastroLojistaRequest request){
        String email = request.email().strip().toLowerCase(Locale.ROOT);

        if (request.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException("A senha deve ter no máximo 72 bytes em UTF-8.");
        }

        if (usuarioRepository.existsByEmail(email)){
            throw new ConflitoException("Já existe um usuário cadastrado com esse e-mail.");
        }

        String documento = DocumentoUtil.normalizarEValidar(request.documento());
        if (contaRepository.existsByDocumento(documento)) {
            throw new DocumentoEmUsoException();
        }

        Usuario usuario = new Usuario(
                request.nome().trim(), email, passwordEncoder.encode(request.senha()),
                PerfilUsuario.LOJISTA
        );

        usuario = usuarioRepository.save(usuario);

        Conta conta = new Conta(gerarNumeroUnico(), request.nomeEstabelecimento().trim(), documento, usuario);
        conta = contaRepository.save(conta);

        return  CadastroLojistaResponse.from(conta);
    }

        String gerarNumeroUnico(){
        for (int tentativa = 0; tentativa < 10; tentativa++){
            String numero = String.format("%08d-%d", RANDOM.nextInt(100_000_000), RANDOM.nextInt(10));
            if (!contaRepository.existsByNumero(numero)){
                return numero;
            }
        }
             throw new IllegalStateException("Não foi possível gerar número de conta único. ");
        }

}
