package com.sentinelabank.exception;

public class DocumentoEmUsoException extends ConflitoException {

    public DocumentoEmUsoException() {
        super("Já existe uma conta cadastrada com esse CPF ou CNPJ.");
    }
}
