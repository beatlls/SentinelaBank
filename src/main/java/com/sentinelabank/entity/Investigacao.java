package com.sentinelabank.entity;

import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.enums.RiscoInvestigacao;
import com.sentinelabank.enums.StatusInvestigacao;
import com.sentinelabank.exception.RegraNegocioException;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Schema(description = "Investigação conduzida por um analista sobre uma ou mais transações")
public class Investigacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String titulo;

    @NotBlank
    @Size(max = 2000)
    @Column(nullable = false, length = 2000)
    private String descricao;

    @NotNull
    @Column(nullable = false, updatable = false)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime dataAbertura = LocalDateTime.now();

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime dataConclusao;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private StatusInvestigacao status = StatusInvestigacao.ABERTA;

    @Size(max = 2000)
    @Column(length = 2000)
    @Schema(description = "Parecer registrado na conclusão", accessMode = Schema.AccessMode.READ_ONLY)
    private String parecer;

    @Enumerated(EnumType.STRING)
    private RiscoInvestigacao riscoAutomatico;

    private Boolean analiseAutomaticaSolicitada;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analista_id", nullable = false)
    private Usuario analista;

    @NotEmpty
    @ManyToMany
    @JoinTable(name = "investigacao_transacao",
            joinColumns = @JoinColumn(name = "investigacao_id", nullable = false),
            inverseJoinColumns = @JoinColumn(name = "transacao_id", nullable = false))
    private Set<@NotNull Transacao> transacoes = new LinkedHashSet<>();

    public Investigacao(String titulo, String descricao, Usuario analista, Collection<Transacao> transacoes) {
        if (analista == null || !analista.possuiPerfil(PerfilUsuario.ANALISTA)) {
            throw new RegraNegocioException("A investigação deve ser conduzida por um analista.");
        }
        if (transacoes == null || transacoes.isEmpty() || transacoes.stream().anyMatch(t -> t == null)) {
            throw new RegraNegocioException("Informe ao menos uma transação válida para investigar.");
        }
        this.titulo = titulo;
        this.descricao = descricao;
        this.analista = analista;
        this.transacoes.addAll(transacoes);
    }

    public Set<Transacao> getTransacoes() {
        return Collections.unmodifiableSet(transacoes);
    }

    public void iniciar() {
        if (status != StatusInvestigacao.ABERTA) {
            throw new RegraNegocioException("Apenas investigações abertas podem ser iniciadas.");
        }
        status = StatusInvestigacao.EM_ANDAMENTO;
        analiseAutomaticaSolicitada = true;
    }

    public void registrarRiscoAutomatico(RiscoInvestigacao risco) {
        if (Boolean.TRUE.equals(analiseAutomaticaSolicitada) && riscoAutomatico == null) {
            riscoAutomatico = java.util.Objects.requireNonNull(risco);
        }
    }

    public void concluir(String parecer) {
        if (status != StatusInvestigacao.EM_ANDAMENTO) {
            throw new RegraNegocioException("Apenas investigações em andamento podem ser concluídas.");
        }
        if (parecer == null || parecer.isBlank() || parecer.length() > 2000) {
            throw new RegraNegocioException("Informe um parecer de até 2000 caracteres.");
        }
        this.parecer = parecer;
        dataConclusao = LocalDateTime.now();
        status = StatusInvestigacao.CONCLUIDA;
    }
}
