package com.sentinelabank.entity;

import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.StatusTransacao;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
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

    @Enumerated(EnumType.STRING)
    private ClassificacaoFraude classificacao =
            ClassificacaoFraude.NAO_CLASSIFICADA;

    private Double scoreFraude;

    @Enumerated(EnumType.STRING)
    private StatusTransacao status =
            StatusTransacao.PENDENTE_CLASSIFICACAO;

    private String identificadorCartao;

    @ManyToOne(optional = false)
    @JoinColumn(name = "conta_id", nullable = false)
    private Conta conta;

    public void registrarClassificacao(
            ClassificacaoFraude classificacao,
            Double scoreFraude) {

        if (this.classificacao !=
                ClassificacaoFraude.NAO_CLASSIFICADA) {
            throw new IllegalStateException(
                    "Transacao ja classificada");
        }

        if (classificacao == null ||
                classificacao == ClassificacaoFraude.NAO_CLASSIFICADA ||
                scoreFraude == null ||
                !Double.isFinite(scoreFraude) ||
                scoreFraude < 0 || scoreFraude > 1) {
            throw new IllegalArgumentException(
                    "Classificacao ou score invalido");
        }

        this.classificacao = classificacao;
        this.scoreFraude = scoreFraude;

        if (classificacao == ClassificacaoFraude.SUSPEITA) {
            this.status = StatusTransacao.EM_ANALISE;
        } else {
            this.status = StatusTransacao.LIBERADA;
        }
    }

    public void atualizarStatus(StatusTransacao status) {
        this.status = status;
    }
}
