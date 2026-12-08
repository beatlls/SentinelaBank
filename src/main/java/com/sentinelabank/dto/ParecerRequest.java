package com.sentinelabank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ParecerRequest(
        @NotBlank(message = "Informe o parecer da investigação.") @Size(max = 2000) String parecer
) {}
