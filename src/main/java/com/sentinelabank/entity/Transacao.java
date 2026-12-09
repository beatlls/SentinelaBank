package com.sentinelabank.entity;

import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.OrigemClassificacao;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.StatusTransacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Transação de uma conta comercial e seu resultado de análise de fraude")
public class Transacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, unique = true)
    private String identificadorExterno;

    @NotNull
    @Positive
    @Column(nullable = false)
    private BigDecimal valor;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable = false)
    private FormaPagamento formaPagamento;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    private ClassificacaoFraude classificacao =
            ClassificacaoFraude.NAO_CLASSIFICADA;

    @DecimalMin("0")
    @DecimalMax("1")
    @Setter(AccessLevel.NONE)
    @Schema(description = "Score de 0 a 1, ausente enquanto a transação está pendente")
    private Double scoreFraude;

    @Enumerated(EnumType.STRING)
    @Setter(AccessLevel.NONE)
    private OrigemClassificacao origemClassificacao;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTransacao status =
            StatusTransacao.PENDENTE_CLASSIFICACAO;

    @Size(max = 255)
    @Schema(description = "Identificador opcional do cartão", example = "cartao-123")
    private String identificadorCartao;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_id", nullable = false)
    private Conta conta;

    public void registrarClassificacao(
            ClassificacaoFraude classificacao,
            Double scoreFraude, OrigemClassificacao origem) {

        if (this.classificacao !=
                ClassificacaoFraude.NAO_CLASSIFICADA) {
            throw new IllegalStateException(
                    "Transacao ja classificada");
        }

        if (classificacao == null ||
                classificacao == ClassificacaoFraude.NAO_CLASSIFICADA ||
                scoreFraude == null || origem == null ||
                !Double.isFinite(scoreFraude) ||
                scoreFraude < 0 || scoreFraude > 1) {
            throw new IllegalArgumentException(
                    "Classificacao ou score invalido");
        }

        this.classificacao = classificacao;
        this.scoreFraude = scoreFraude;
        this.origemClassificacao = origem;

        if (classificacao == ClassificacaoFraude.SUSPEITA) {
            this.status = StatusTransacao.EM_ANALISE;
        } else {
            this.status = StatusTransacao.LIBERADA;
        }
    }

    public void atualizarStatus(StatusTransacao status) {
        this.status = Objects.requireNonNull(status, "O status é obrigatório.");
    }
}
