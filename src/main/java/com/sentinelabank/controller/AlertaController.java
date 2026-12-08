package com.sentinelabank.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.sentinelabank.dto.AlertaResponse;
import com.sentinelabank.dto.ResultModel;
import com.sentinelabank.service.AlertaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

import static com.sentinelabank.dto.ResultModel.resultSucesso;

@Tag(name = "Alertas")
@RestController
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/alertas")
@RequiredArgsConstructor
public class AlertaController {

    private final AlertaService alertaService;
    @GetMapping
    @PreAuthorize("hasRole('ANALISTA')")
    @Operation(summary = "Listar alertas")
    public ResponseEntity<ResultModel<List<AlertaResponse>>> listarTodos() {
        return resultSucesso(HttpStatus.OK, alertaService.listarTodos());
    }
    @GetMapping("/conta/{contaId}")
    @PreAuthorize("hasRole('ANALISTA') or @acessoConta.titular(#contaId, authentication.name)")
    @Operation(summary = "Listar alertas de uma conta")
    public ResponseEntity<ResultModel<List<AlertaResponse>>> listarPorConta(
            @PathVariable Long contaId) {
        return resultSucesso(HttpStatus.OK, alertaService.listarPorConta(contaId));
    }
    @PatchMapping("/{id}/visualizar")
    @PreAuthorize("hasRole('LOJISTA') and @acessoConta.titularDoAlerta(#id, authentication.name)")
    @Operation(summary = "Marcar um alerta como visualizado")
    public ResponseEntity<ResultModel<AlertaResponse>> marcarComoVisualizado(
            @PathVariable Long id) {
        return resultSucesso(HttpStatus.OK, alertaService.marcarComoVisualizado(id));
    }
}
