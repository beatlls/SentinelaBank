package com.sentinelabank.dto;

import java.time.LocalDateTime;

public record AlertaResponse(

        Long id,
        String mensagem,
        LocalDateTime dataCriacao,
        Boolean visualizado,
        Long transacaoId ) {
}
