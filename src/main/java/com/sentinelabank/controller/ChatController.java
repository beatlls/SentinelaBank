package com.sentinelabank.controller;

import com.sentinelabank.dto.ChatRequest;
import com.sentinelabank.dto.ChatResponse;
import com.sentinelabank.service.ChatService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/chat")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse conversar (@Valid @RequestBody ChatRequest request, Principal principal) {
        // Principal = usuário logado, o mesmo padrão do ContaController
        String email = principal == null ? null : principal.getName();
        return chatService.conversar(request, email);
    }
}
