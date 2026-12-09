package com.sentinelabank.dto;

/**
 * JSON devolvido pela API Python: {"suspeita": true, "probabilidade": 0.957}
 */
public record PrevisaoResponse(
        Boolean suspeita,
        Double probabilidade) {
}
