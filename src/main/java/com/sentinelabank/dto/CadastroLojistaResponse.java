package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.sentinelabank.entity.Conta;

@Schema(description = "Lojista cadastrado e sua conta comercial")
public record CadastroLojistaResponse(
        Long usuarioId,
        String nome,
        String email,
        ContaResponse conta
) {
    public static CadastroLojistaResponse from (Conta conta){
        return new CadastroLojistaResponse(
                conta.getTitular().getId(),
                conta.getTitular().getNome(),
                conta.getTitular().getEmail(),
                ContaResponse.from(conta)
        );
    }
}
