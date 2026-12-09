package com.sentinelabank.exception;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Mensagem de erro da API")
public record ErroResposta(
        @Schema(example = "Informe um e-mail válido.") String message
) {}
