package com.sentinelabank.repository;

import com.sentinelabank.entity.Investigacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface InvestigacaoRepository extends JpaRepository<Investigacao, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Investigacao> findBloqueadaById(Long id);
}
