package com.sentinelabank.repository;

import com.sentinelabank.entity.Investigacao;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface InvestigacaoRepository extends JpaRepository<Investigacao, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Investigacao> findBloqueadaById(Long id);

    @Query("""
            select i.id from Investigacao i
            where i.analiseAutomaticaSolicitada = true and i.riscoAutomatico is null and i.id > :apos
            order by i.id
            """)
    List<Long> idsPendentes(Long apos, Pageable pagina);
}
