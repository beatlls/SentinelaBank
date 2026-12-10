package com.sentinelabank.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sentinelabank.enums.PerfilUsuario;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuario", uniqueConstraints = @UniqueConstraint(name = Usuario.UK_EMAIL, columnNames = "email"))
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Usuário lojista ou analista")
public class Usuario {

    public static final String UK_EMAIL = "uk_usuario_email";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String nome;

    @NotBlank
    @Email
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String email;

    @NotBlank
    @Size(max = 255)
    @JsonIgnore
    @Schema(hidden = true)
    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PerfilUsuario perfil;

    @NotNull
    @Column(nullable = false)
    private Boolean ativo = true;

    public Usuario(String nome, String email, String senhaHash, PerfilUsuario perfil) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
    }

    public boolean possuiPerfil(PerfilUsuario perfil) {
        return perfil != null && this.perfil == perfil;
    }
}
