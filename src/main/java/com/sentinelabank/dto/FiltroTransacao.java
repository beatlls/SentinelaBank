package com.sentinelabank.dto;

import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.exception.RegraNegocioException;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record FiltroTransacao(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
        ClassificacaoFraude classificacao,
        StatusTransacao status
) {
    public void validarPeriodo() {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new RegraNegocioException("O início do período deve ser anterior ou igual ao fim.");
        }
    }
}
