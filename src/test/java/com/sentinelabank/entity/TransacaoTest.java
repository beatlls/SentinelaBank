package com.sentinelabank.entity;

import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.StatusTransacao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TransacaoTest {
    @Test
    void naoDevePermitirReclassificacao() {

        Transacao transacao = new Transacao();
        transacao.registrarClassificacao(
                ClassificacaoFraude.SUSPEITA, 0.90);
        assertThrows(IllegalStateException.class, () ->
                transacao.registrarClassificacao(
                        ClassificacaoFraude.SEM_INDICIO, 0.10));
        assertEquals(ClassificacaoFraude.SUSPEITA,
                transacao.getClassificacao());
        assertEquals(0.90, transacao.getScoreFraude());
    }
    @Test
    void devePermitirAlteracaoDeStatus() {
        Transacao transacao = new Transacao();
        transacao.registrarClassificacao(
                ClassificacaoFraude.SUSPEITA, 0.90);
        transacao.atualizarStatus(StatusTransacao.LIBERADA);
        assertEquals(StatusTransacao.LIBERADA,
                transacao.getStatus());
    }
    @Test
    void devePreservarClassificacaoEScoreOriginal() {
        Transacao transacao = new Transacao();
        transacao.registrarClassificacao(
                ClassificacaoFraude.SUSPEITA, 0.90);
        transacao.atualizarStatus(StatusTransacao.LIBERADA);
        assertEquals(ClassificacaoFraude.SUSPEITA,
                transacao.getClassificacao());
        assertEquals(0.90, transacao.getScoreFraude());
        assertEquals(StatusTransacao.LIBERADA,
                transacao.getStatus());
    }
}
