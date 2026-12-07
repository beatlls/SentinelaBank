package com.sentinelabank.dto;

import com.sentinelabank.entity.Conta;

import java.time.LocalDateTime;

public record ContaResponse(
        Long id,
        String numero,
        String nomeEstabelecimento,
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
