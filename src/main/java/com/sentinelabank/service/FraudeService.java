package com.sentinelabank.service;

import com.sentinelabank.entity.Transacao;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service
public class FraudeService {

    public double analisar(Transacao transacao) {
        // Simulação do Machine Learning
        if (transacao.getValor().compareTo(
                new BigDecimal("5000")) >= 0) {
            return 0.90;
        }
        return 0.10;
    }
}
