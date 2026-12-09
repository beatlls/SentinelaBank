package com.sentinelabank.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SecurityScheme(name = "provisionamentoAnalista", type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER, paramName = AutorizacaoCadastroAnalista.CABECALHO)
public class SwaggerConfig {

    @Bean
    public GroupedOpenApi dashboardsApi() {
        return grupo("dashboards", "Dashboards");
    }

    @Bean
    public GroupedOpenApi investigacoesApi() {
        return grupo("investigacoes", "Investigações");
    }

    @Bean
    public GroupedOpenApi analistasApi() {
        return grupo("analistas", "Analistas");
    }

    @Bean
    public GroupedOpenApi autenticacaoApi() {
        return grupo("auth", "Autenticação");
    }

    @Bean
    public GroupedOpenApi alertasApi() {
        return grupo("alertas", "Alertas");
    }

    @Bean
    public GroupedOpenApi contasApi() {
        return grupo("contas", "Contas");
    }

    @Bean
    public GroupedOpenApi lojistasApi() {
        return grupo("lojistas", "Lojistas");
    }

    @Bean
    public GroupedOpenApi transacoesApi() {
        return grupo("transacoes", "Transações");
    }

    @Bean
    public GroupedOpenApi chatApi() { return grupo("chat", "SenSen");}

    private static GroupedOpenApi grupo(String nome, String rotulo) {
        String rota = "/" + nome;
        return GroupedOpenApi.builder()
                .group(nome)
                .displayName(rotulo)
                .pathsToMatch(rota, rota + "/**")
                .build();
    }
}
