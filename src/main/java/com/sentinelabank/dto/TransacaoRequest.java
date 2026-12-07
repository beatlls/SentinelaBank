package com.sentinelabank.dto;

import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.TipoMovimentacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
        FormaPagamento formaPagamento,

        String identificadorCartao,

        @NotNull
        @Positive
        Long contaId,

        @NotNull
        TipoMovimentacao tipoMovimentacao,

        @NotBlank
        String remetente,

        @NotBlank
        String destinatario) {
}
