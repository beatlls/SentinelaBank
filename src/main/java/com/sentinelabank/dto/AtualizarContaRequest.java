package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados editáveis da conta do lojista")
public record AtualizarContaRequest(

        @NotBlank(message = "O nome do estabelecimento é obrigatório. ")
        @Size(max = 150, message = "O nome do estabelecimento deve ter no máximo 150 caacteres. ")
        String nomeEstabelecimento,

        @NotBlank(message = "O documento (CPF ou CNPJ) é obrigatório. ")
        @Pattern(regexp = "[\\d./-]{11,18}", message = "Documento inválido. Informe um CPF ou CNPJ. ")
        @Schema(description = "CPF ou CNPJ, com ou sem máscara")
        String documento
) {
}
