package com.sentinelabank.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado da classificação de fraude", enumAsRef = true)
public enum ClassificacaoFraude {
    NAO_CLASSIFICADA, SEM_INDICIO, SUSPEITA
}
