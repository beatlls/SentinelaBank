package com.sentinelabank.dto;

import com.sentinelabank.enums.PerfilUsuario;

public record CadastroAnalistaResponse(Long usuarioId, String nome, String email, PerfilUsuario perfil) {}
