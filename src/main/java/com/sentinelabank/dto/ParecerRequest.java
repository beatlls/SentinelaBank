package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ParecerRequest(
        @NotBlank(message = "Informe o parecer da investigação.") @Size(max = 2000) String parecer,
        @NotNull(message = "Informe se a investigação confirmou o golpe.")
        @Schema(description = "Indica se o analista confirmou o golpe", example = "true")
        Boolean golpeConfirmado
) {}
