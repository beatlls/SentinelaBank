package com.sentinelabank.config;

import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.crypto.password.PasswordEncoder;

@TestConfiguration(proxyBeanMethods = false)
public class DadosTeste {

    @Bean
    public CommandLineRunner cadastrarConta(
            ContaRepository contaRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (!contaRepository.existsByNumero("0001")) {

                // 1. Cria o lojista, que vai ser o dono da conta
                Usuario lojista = usuarioRepository.save(new Usuario(
                        "Lojista Teste",
                        "lojista@teste.com",
                        passwordEncoder.encode("senha12345"),
                        PerfilUsuario.LOJISTA));

                // 2. Cria um analista, para testar as rotas de analista
                //    (o cadastro público não cria analista, pela RN16)
                usuarioRepository.save(new Usuario(
                        "Analista Teste",
                        "analista@teste.com",
                        passwordEncoder.encode("senha12345"),
                        PerfilUsuario.ANALISTA));

                // 3. Cria a conta, agora com dono (titular)
                Conta conta = new Conta();
                conta.setNumero("0001");
                conta.setNomeEstabelecimento("Loja Teste");
                conta.setDocumento("11222333000181");
                conta.setAtivo(true);
                conta.setTitular(lojista);   // ← era isto que faltava
                contaRepository.save(conta);

                System.out.println("Conta de teste criada. ID: " + conta.getId());
            }
        };
    }
}
