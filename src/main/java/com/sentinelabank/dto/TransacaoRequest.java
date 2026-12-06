package com.sentinelabank.dto;

import com.sentinelabank.enums.FormaPagamento;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransacaoRequest(

        @NotBlank
        String identificadorExterno,

        @NotNull
        @Positive
        BigDecimal valor,

        @NotNull
        LocalDateTime dataHora,

        @NotNull
        FormaPagamento formaPagamento, String identificadorCartao,

        @NotNull
        @Positive
        Long contaId) {
}
