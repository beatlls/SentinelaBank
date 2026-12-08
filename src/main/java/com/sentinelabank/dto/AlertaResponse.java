package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Alerta associado a uma transação suspeita")
public record AlertaResponse(

        Long id,
        String mensagem,
        LocalDateTime dataCriacao,
        Boolean visualizado,
        @Schema(description = "ID da transação que gerou o alerta", example = "42")
        Long transacaoId ) {
}
