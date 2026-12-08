package com.sentinelabank.repository;

import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.ClassificacaoFraude;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {
    boolean existsByIdentificadorExterno(String identificadorExterno);
    boolean existsByIdAndContaTitularEmail(Long id, String email);

    List<Transacao> findByContaId(Long contaId);
    List<Transacao> findByClassificacao(ClassificacaoFraude classificacao);
    List<Transacao> findByContaIdAndClassificacao(Long contaId, ClassificacaoFraude classificacao);
}
