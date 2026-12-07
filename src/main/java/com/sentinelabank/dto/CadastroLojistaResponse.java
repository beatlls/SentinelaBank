package com.sentinelabank.dto;

import com.sentinelabank.entity.Conta;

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
