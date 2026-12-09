package com.sentinelabank.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatRequest(@NotBlank(message = "Desculpa, a mensagem não pode estar vazia")
                          String mensagem,
                          String conversaId) {
}
