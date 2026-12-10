package com.sentinelabank.repository;

import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.StatusTransacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.List;
import java.util.Optional;

public interface TransacaoRepository extends JpaRepository<Transacao, Long>, JpaSpecificationExecutor<Transacao> {
    boolean existsByIdentificadorExterno(String identificadorExterno);
    boolean existsByIdAndContaTitularEmail(Long id, String email);

    List<Transacao> findByContaId(Long contaId);
    List<Transacao> findByClassificacao(ClassificacaoFraude classificacao);
    List<Transacao> findByContaIdAndClassificacao(Long contaId, ClassificacaoFraude classificacao);

    long countByContaIdAndDataHoraBetween(Long contaId, LocalDateTime inicio, LocalDateTime fim);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Transacao> findBloqueadaById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select t from Transacao t
            where t.status = :status and t.id in (
                select vinculada.id from Investigacao i join i.transacoes vinculada
                where i.id = :investigacaoId
            )
            order by t.id
            """)
    List<Transacao> buscarVinculadasParaDecisao(Long investigacaoId, StatusTransacao status);

    @Query("select t.id from Transacao t where t.classificacao = :classificacao and t.id > :apos order by t.id")
    List<Long> idsPendentes(ClassificacaoFraude classificacao, Long apos, Pageable pagina);

    interface IndicadorDiario {
        Long getContaId();
        LocalDate getDia();
        ClassificacaoFraude getClassificacao();
        long getQuantidade();
        BigDecimal getValor();
    }

    interface OcorrenciaCartao {
        Long getContaId();
        String getCartao();
        long getQuantidade();
    }

    @Query("""
            select t.conta.id as contaId, cast(t.dataHora as LocalDate) as dia,
                   t.classificacao as classificacao, count(t) as quantidade, sum(t.valor) as valor
            from Transacao t
            where t.conta.id in :contas
                and (cast(:inicio as LocalDateTime) is null or t.dataHora >= :inicio)
                and (cast(:fimExclusivo as LocalDateTime) is null or t.dataHora < :fimExclusivo)
            group by t.conta.id, cast(t.dataHora as LocalDate), t.classificacao
            """)
    List<IndicadorDiario> indicadores(Set<Long> contas, LocalDateTime inicio, LocalDateTime fimExclusivo);

    @Query("""
            select t.conta.id as contaId, t.identificadorCartao as cartao, count(t) as quantidade
            from Transacao t
            where t.conta.id in :contas
                and (cast(:inicio as LocalDateTime) is null or t.dataHora >= :inicio)
                and (cast(:fimExclusivo as LocalDateTime) is null or t.dataHora < :fimExclusivo)
                and t.classificacao = :classificacao
                and t.identificadorCartao is not null and trim(t.identificadorCartao) <> ''
            group by t.conta.id, t.identificadorCartao
            """)
    List<OcorrenciaCartao> ocorrenciasCartao(Set<Long> contas, LocalDateTime inicio, LocalDateTime fimExclusivo,
                                            ClassificacaoFraude classificacao);
}
