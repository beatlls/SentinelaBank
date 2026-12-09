package com.sentinelabank.service;

import org.springframework.ai.content.Media;
import com.sentinelabank.dto.ChatRequest;
import com.sentinelabank.dto.ChatResponse;
import com.sentinelabank.exception.AcessoNegadoException;
import com.sentinelabank.exception.RecursoNaoEncontradoException;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.tools.SentinelaTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ChatService {

    private static final CallAdvisor LIMPAR_REASONING_GROQ = new CallAdvisor() {
        @Override
        public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
            List<Message> mensagensLimpas = request.prompt().getInstructions().stream()
                    .map(msg -> {
                        if (msg instanceof AssistantMessage assistantMsg) {
                            return (Message) new AssistantMessage(
                                    assistantMsg.getText(),
                                    Map.of(),
                                    assistantMsg.getToolCalls(),
                                    List.<Media>of()
                            ) {};
                        }
                        return msg;
                    })
                    .toList();

            ChatClientRequest requestLimpo = request.mutate()
                    .prompt(new Prompt(mensagensLimpas, request.prompt().getOptions()))
                    .build();

            return chain.nextCall(requestLimpo);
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

    private final ChatClient chatClient;

    public ChatService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public ChatResponse conversar(ChatRequest request, String emailLogado) {
        if (emailLogado == null || emailLogado.isBlank()) {
            throw new AcessoNegadoException("Usuário não autenticado.");
        }

        String conversaId = (request.conversaId() == null || request.conversaId().isBlank())
                ? UUID.randomUUID().toString()
                : request.conversaId();

        String chaveMemoria = emailLogado + ":" + conversaId;

        try {
            String resposta = chatClient.prompt()
                    .user(request.mensagem())
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chaveMemoria))
                    .advisors(LIMPAR_REASONING_GROQ)
                    .toolContext(Map.of(SentinelaTools.EMAIL_LOGADO, emailLogado))
                    .call()
                    .content();

            return new ChatResponse(conversaId, resposta);
        } catch (AcessoNegadoException | RecursoNaoEncontradoException | RegraNegocioException e) {
            throw e;
        } catch (RuntimeException e) {
            e.printStackTrace();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "A assistente está indisponível no momento. Tente novamente em instantes.");
        }
    }
}