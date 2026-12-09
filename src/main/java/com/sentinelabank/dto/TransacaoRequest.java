package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.sentinelabank.enums.FormaPagamento;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Dados para registrar uma transação em uma conta ativa")
public record TransacaoRequest(

        @NotBlank
        @Size(max = 255)
        @Schema(description = "Identificador único no sistema de origem", example = "pedido-123")
        String identificadorExterno,

        @NotNull
        @Positive
        @Digits(integer = 36, fraction = 2, message = "O valor deve ter até duas casas decimais e 36 dígitos inteiros.")
        @Schema(example = "125.90")
        BigDecimal valor,

        @NotNull
        LocalDateTime dataHora,

        @NotNull
        FormaPagamento formaPagamento,

        @Size(max = 255)
        @Schema(description = "Identificador opcional do cartão", example = "cartao-123")
        String identificadorCartao,

        @NotNull
        @Positive
        @Schema(description = "ID da conta comercial", example = "1")
        Long contaId) {
}
