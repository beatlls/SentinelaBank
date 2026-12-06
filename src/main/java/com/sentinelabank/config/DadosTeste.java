package com.sentinelabank.config;

import com.sentinelabank.entity.Conta;
import com.sentinelabank.repository.ContaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DadosTeste {

    @Bean
    public CommandLineRunner cadastrarConta(
            ContaRepository contaRepository) {
        return args -> {
            if (!contaRepository.existsByNumero("0001")) {

                Conta conta = new Conta();
                conta.setNumero("0001");
                conta.setNomeEstabelecimento("Loja Teste");
                conta.setDocumento("12345678000199");
                conta.setAtivo(true);
                contaRepository.save(conta);
                System.out.println(
                        "Conta de teste criada. ID: " + conta.getId());
            }
        };
    }
}