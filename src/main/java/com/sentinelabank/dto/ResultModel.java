package com.sentinelabank.dto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public record ResultModel<T>(int status, String mensagem, T dados) {

    public static <T> ResultModel<T> sucesso(HttpStatus status, T dados) {
        return new ResultModel<>(status.value(), "Operação realizada com sucesso!", dados);
    }

    public static <T> ResponseEntity<ResultModel<T>> resultSucesso(HttpStatus status, T dados) {
        return ResponseEntity.status(status).body(sucesso(status, dados));
    }
}
