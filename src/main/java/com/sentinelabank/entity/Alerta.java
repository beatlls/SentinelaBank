package com.sentinelabank.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Alerta gerado para uma transação suspeita")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank
    @Size(max = 300)
    @Column(nullable = false, length = 300)
    private String mensagem;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();

    @NotNull
    @Column(nullable = false)
    private Boolean visualizado = false;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transacao_id", nullable = false, unique = true)
    private Transacao transacao;

    public void marcarComoVisualizado() {
        this.visualizado = true;
    }
}
