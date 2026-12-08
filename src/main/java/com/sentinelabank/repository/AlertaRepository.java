package com.sentinelabank.repository;

import com.sentinelabank.entity.Alerta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    List<Alerta> findByTransacaoContaId(Long contaId);
    List<Alerta> findByTransacaoContaIdAndVisualizadoFalse(Long contaId);

    boolean existsByTransacaoId(Long transacaoId);
    boolean existsByIdAndTransacaoContaTitularEmail(Long id, String email);
}
