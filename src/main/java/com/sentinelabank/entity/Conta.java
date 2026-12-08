package com.sentinelabank.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "conta", uniqueConstraints = @UniqueConstraint(name = Conta.UK_DOCUMENTO, columnNames = "documento"))
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Conta comercial de um lojista")
public class Conta {

    public static final String UK_DOCUMENTO = "uk_conta_documento";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 20)
    @Column(nullable = false, unique = true, length = 20)
    @Schema(description = "Número único da conta", example = "12345678-9")
    private String numero;

    @NotBlank
    @Size(max = 150)
    @Column(name = "nome_estabelecimento", nullable = false, length = 150)
    private String nomeEstabelecimento;

    @NotBlank
    @Pattern(regexp = "(?:[0-9]{11}|[0-9]{14})")
    @Column(nullable = false, length = 14)
    @Schema(description = "CPF ou CNPJ único por conta comercial, armazenado somente com dígitos")
    private String documento;

    @NotNull
    @Column(nullable = false)
    private Boolean ativo = true;

    @NotNull
    @Column(name = "data_criação", nullable = false, updatable = false)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime dataCriacao;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titular_id", nullable = false, unique = true)
    private Usuario titular;

    public Conta(String numero, String nomeEstabelecimento, String documento, Usuario titular) {
        this.numero = numero;
        this.nomeEstabelecimento = nomeEstabelecimento;
        this.documento = documento;
        this.titular = titular;
    }

    @PrePersist
    void prePersist() {
        if (dataCriacao == null) {
            dataCriacao = LocalDateTime.now();
        }
    }

    public void ativar() {
        this.ativo = true;
    }

    public void desativar() {
        this.ativo = false;
    }

    public boolean isAtiva() {
        return Boolean.TRUE.equals(ativo);
    }

    public boolean pertenceA(Usuario usuario) {
        return titular != null && usuario != null && titular.getId() != null
                && titular.getId().equals(usuario.getId());
    }
}
