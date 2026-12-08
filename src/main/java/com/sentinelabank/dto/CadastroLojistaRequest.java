package com.sentinelabank.dto;

import io.swagger.v3.oas.annotations.media.Schema;


//RN16: de próposito Não existe campo "perfil" aqui
//quem se cadastra por esse formulário nunca consegue virar analista

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar um lojista e sua conta comercial")
public record CadastroLojistaRequest (

    @NotBlank(message = "o nome é obrigatório. ")
    @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres. ")
    String nome,

    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "Informe um e-mail válido.")
    @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
    @Schema(example = "lojista@example.com")
    String email,

    @NotBlank(message = "A senha é obrigatória")
    @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres. ")
    @Schema(description = "Senha do lojista", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
    String senha,

    @NotBlank(message = "O nome do estabalecimento é obrigatório. ")
    @Size(max = 150, message = "O nome do estabelecimento deve ter no máximo 150 caracteres. ")
    String nomeEstabelecimento,

    //Aceita com ou sem máscara: cpf ou cnpj
    @NotBlank(message = "o documento (CPF ou CNPJ) é obrigatório. ")
    @Pattern(regexp = "[\\d./-]{11,18}", message = "Documento inválido. Informe um CPF ou CNPJ. ")
    @Schema(description = "CPF ou CNPJ, com ou sem máscara")
    String documento

){
}
