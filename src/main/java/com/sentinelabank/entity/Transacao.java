package com.sentinelabank.entity;

import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.enums.TipoMovimentacao;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Transacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String identificadorExterno;

    @Column(nullable = false)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormaPagamento formaPagamento;
    // Identificar entrada ou saida
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimentacao tipoMovimentacao;
    // Identificar envolvidos na transação
    @Column(nullable = false)
    private String remetente;

    @Column(nullable = false)
    private String destinatario;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClassificacaoFraude classificacao =
            ClassificacaoFraude.NAO_CLASSIFICADA;

    @Setter(AccessLevel.NONE)
    private Double scoreFraude;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTransacao status =
            StatusTransacao.PENDENTE_CLASSIFICACAO;

    private String identificadorCartao;

    @ManyToOne(optional = false)
    @JoinColumn(name = "conta_id", nullable = false)
    private Conta conta;
    public void registrarClassificacao(
            ClassificacaoFraude classificacao,
            Double scoreFraude) {
        // Impedir alteração da classificacao original
        if (this.classificacao !=
                ClassificacaoFraude.NAO_CLASSIFICADA) {
            throw new IllegalStateException(
                    "Transação já classificada");
        }
        // Validar classificacao e score
        if (classificacao == null ||
                classificacao == ClassificacaoFraude.NAO_CLASSIFICADA ||
                scoreFraude == null ||
                !Double.isFinite(scoreFraude) ||
                scoreFraude < 0 || scoreFraude > 1) {
            throw new IllegalArgumentException(
                    "Classificação ou score inválido");
        }
        this.classificacao = classificacao;
        this.scoreFraude = scoreFraude;
        if (classificacao == ClassificacaoFraude.SUSPEITA) {
            this.status = StatusTransacao.EM_ANALISE;
        } else {
            this.status = StatusTransacao.LIBERADA;
        }
    }
    // Atualizar status sem alterar a classificacao original
    public void atualizarStatus(StatusTransacao status) {
        if (status == null) {
            throw new IllegalArgumentException(
                    "Status inválido");
        }
        this.status = status;
    }
}
