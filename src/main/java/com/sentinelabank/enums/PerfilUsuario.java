package com.sentinelabank.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Perfil de acesso do usuário", enumAsRef = true)
public enum PerfilUsuario {

    LOJISTA,
    ANALISTA
}
