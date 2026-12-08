package com.sentinelabank.repository;

import com.sentinelabank.entity.Conta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    //RN02: usado para checar se o número já existe
    boolean existsByNumero(String numero);

    //RN05: usado para achar a conta de um usuário
    Optional<Conta> findByTitularId(Long titularId);

    Optional<Conta> findByTitularEmail(String email);

    boolean existsByIdAndTitularEmail(Long id, String email);

    //Lista só as contas ativas(true) ou desativadas (false)
    List<Conta> findByAtivo(Boolean ativo);

}
