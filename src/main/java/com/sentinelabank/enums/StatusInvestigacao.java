package com.sentinelabank.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Etapa da investigação", enumAsRef = true)
public enum StatusInvestigacao {
    ABERTA,
    EM_ANDAMENTO,
    CONCLUIDA
}
