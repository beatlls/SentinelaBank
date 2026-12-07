package com.sentinelabank.repository;

import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.StatusTransacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;

public interface TransacaoRepository extends
        JpaRepository<Transacao, Long>,
        JpaSpecificationExecutor<Transacao> {

    boolean existsByIdentificadorExterno(
            String identificadorExterno);

    List<Transacao> findByContaId(Long contaId);
    List<Transacao> findByClassificacao(
            ClassificacaoFraude classificacao);
    List<Transacao> findByContaIdAndClassificacao(
            Long contaId,
            ClassificacaoFraude classificacao);
    List<Transacao> findByClassificacaoAndStatus(
            ClassificacaoFraude classificacao,
            StatusTransacao status);
}