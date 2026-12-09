package com.sentinelabank.dto;

/**
 * JSON enviado para a API Python (POST /prever).
 * Os nomes dos campos são os mesmos da classe Transacao do api.py.
 */
public record PrevisaoRequest(
        double valor,
        String dataHora,      // LocalDateTime.toString(), ex.: 2026-06-06T16:40
        long transacoes24h) {
}
