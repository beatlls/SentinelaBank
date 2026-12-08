package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.sentinelabank.entity.Conta;

import java.time.LocalDateTime;

@Schema(description = "Dados da conta comercial e de seu titular")
public record ContaResponse(
        Long id,
        @Schema(example = "12345678-9")
        String numero,
        String nomeEstabelecimento,
        @Schema(description = "CPF ou CNPJ armazenado somente com dígitos")
        String documento,
        Boolean ativo,
        LocalDateTime dataCriacao,
        Long titularId,
        String titularNome,
        String titularEmail
) {
    public static ContaResponse from(Conta conta){
        return new ContaResponse(
                conta.getId(),
                conta.getNumero(),
                conta.getNomeEstabelecimento(),
                conta.getDocumento(),
                conta.getAtivo(),
                conta.getDataCriacao(),
                conta.getTitular().getId(),
                conta.getTitular().getNome(),
                conta.getTitular().getEmail()

        );
    }
}
