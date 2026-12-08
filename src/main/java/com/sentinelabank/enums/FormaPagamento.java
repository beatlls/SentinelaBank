package com.sentinelabank.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Forma de pagamento da transação", enumAsRef = true)
public enum FormaPagamento {
    CREDITO, DEBITO, PIX
}
