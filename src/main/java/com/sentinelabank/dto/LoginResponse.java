package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(
        @Schema(description = "JWT para o cabeçalho Authorization") String token,
        @Schema(example = "Bearer") String tipo,
        @Schema(description = "Validade em segundos", example = "900") long expiraEm
) {
}
