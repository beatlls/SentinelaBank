package com.sentinelabank.dto;

import jakarta.validation.constraints.*;

import java.util.Set;

public record InvestigacaoRequest(
        @NotBlank @Size(max = 150) String titulo,
        @NotBlank @Size(max = 2000) String descricao,
        @NotEmpty Set<@NotNull @Positive Long> transacaoIds
) {}
