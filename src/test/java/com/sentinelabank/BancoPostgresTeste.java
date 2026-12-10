package com.sentinelabank;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.UUID;

abstract class BancoPostgresTeste {

    @DynamicPropertySource
    static void configurarBancoDeTeste(DynamicPropertyRegistry registry) {
        String schema = "teste_" + UUID.randomUUID().toString().replace("-", "");
        registry.add("spring.datasource.url", () -> System.getenv().getOrDefault(
                "TEST_DB_URL", "jdbc:postgresql://localhost:5432/sentinelabank_teste"));
        registry.add("spring.datasource.username", () -> System.getenv().getOrDefault("TEST_DB_USER", "sentinela"));
        registry.add("spring.datasource.password", () -> System.getenv().getOrDefault("TEST_DB_PASSWORD", ""));
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> schema);
        registry.add("spring.jpa.properties.hibernate.hbm2ddl.create_namespaces", () -> "true");
        registry.add("spring.ai.openai.api-key", () -> "chave-ficticia-para-testes");
    }
}
