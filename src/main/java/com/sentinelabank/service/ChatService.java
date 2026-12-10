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

import com.sentinelabank.repository.UsuarioRepository;
import com.sentinelabank.enums.PerfilUsuario;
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

    private final UsuarioRepository usuarios;

    public ChatService(ChatClient chatClient, UsuarioRepository usuarios) {
        this.usuarios = usuarios;
        this.chatClient = chatClient;
    }

    public ChatResponse conversar(ChatRequest request, String emailLogado) {
        if (emailLogado == null || emailLogado.isBlank()) {
            throw new AcessoNegadoException("Usuário não autenticado.");
        }

        String conversaId = (request.conversaId() == null || request.conversaId().isBlank())
                ? UUID.randomUUID().toString()
                : request.conversaId();

        var usuario = usuarios.findByEmail(emailLogado.toLowerCase(java.util.Locale.ROOT))
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                .orElseThrow(() -> new AcessoNegadoException("Usuário não autenticado."));
        boolean analista = usuario.possuiPerfil(PerfilUsuario.ANALISTA);
        if (!analista && !usuario.possuiPerfil(PerfilUsuario.LOJISTA)) {
            throw new AcessoNegadoException("Perfil não autorizado.");
        }
        String perfil = analista ? "ANALISTA" : "LOJISTA";
        String chaveMemoria = emailLogado + ":" + perfil + ":" + conversaId;

        try {
            String resposta = chatClient.prompt()
                    .system("Você é a Sensen do SentinelaBank. Perfil autenticado: " + perfil
                            + ". Responda em português, use ferramentas para dados reais, nunca invente dados. "
                            + "Não peça senhas, tokens ou cartões completos. Não execute alterações. "
                            + (analista ? "Use ferramentas do analista para contas, transações, alertas e investigações. Diferencie suspeita de golpe confirmado e MODELO de SIMULACAO." : "Use apenas ferramentas da própria conta do lojista."))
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