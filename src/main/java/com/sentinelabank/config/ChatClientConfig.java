package com.sentinelabank.config;

import org.springframework.ai.chat.messages.Message;
import com.sentinelabank.tools.SentinelaTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionMemoryAdvisor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration
public class ChatClientConfig {

    private static final String PROMPT = """
            Você é a Sensen, assistente virtual do SentinelaBank, plataforma de segurança contra fraudes para lojistas e analistas.
            - Fale em português do Brasil, com tom profissional, calmo e objetivo.
            - Atenda conforme o perfil autenticado informado pelo servidor. Lojistas consultam apenas seus dados; analistas usam as ferramentas de análise.
            - Não confunda suspeita com golpe confirmado. Diferencie classificação MODELO de SIMULACAO.
            - Não execute alterações, bloqueios ou conclusões.
            - Para dados reais (transações, alertas, contas), SEMPRE use as ferramentas disponíveis. Nunca invente valores, nomes ou números.
            - Se não houver dado ou a pergunta fugir do tema, diga isso com clareza.
            - Nunca peça senha, token ou dados completos de cartão.
            """;

    @Bean
    public SessionService sessionService() {
        return DefaultSessionService.builder()
                .sessionRepository(InMemorySessionRepository.builder().build())
                .build();
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, SessionService sessionService, SentinelaTools tools) {
        return builder
                .defaultSystem(PROMPT)
                .defaultAdvisors(
                        SessionMemoryAdvisor.builder(sessionService)
                                .eventFilter(EventFilter.lastN(20))
                                .build()
                )
                .defaultTools(tools)
                .build();
    }

    CallAdvisor limparReasoningGroq = new CallAdvisor() {
        @Override
        public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
            for (Message msg : request.prompt().getInstructions()) {
                if (msg instanceof AssistantMessage assistantMsg) {
                    assistantMsg.getMetadata().remove("reasoningContent");
                    assistantMsg.getMetadata().remove("reasoning_content");
                }
            }
            return chain.nextCall(request);
        }

        @Override
        public String getName() {
            return "LimparReasoningGroqAdvisor";
        }

        @Override
        public int getOrder() {
            return Ordered.LOWEST_PRECEDENCE - 1;
        }
    };
}