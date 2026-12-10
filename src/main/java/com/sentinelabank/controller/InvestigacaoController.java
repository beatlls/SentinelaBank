package com.sentinelabank.controller;

import com.sentinelabank.dto.*;
import com.sentinelabank.service.InvestigacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

import static com.sentinelabank.dto.ResultModel.resultSucesso;

@RestController
@RequestMapping("/investigacoes")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class InvestigacaoController {

    private final InvestigacaoService investigacoes;

    @PostMapping
    @Operation(summary = "Abrir investigação vinculada a uma ou mais transações")
    @ApiResponse(responseCode = "201", description = "Investigação aberta", useReturnTypeSchema = true)
    public ResponseEntity<ResultModel<InvestigacaoResponse>> abrir(
            Principal principal, @Valid @RequestBody InvestigacaoRequest request) {
        return resultSucesso(HttpStatus.CREATED, investigacoes.abrir(principal.getName(), request));
    }

    @GetMapping
    @Operation(summary = "Consultar histórico de investigações")
    public ResponseEntity<ResultModel<List<InvestigacaoResponse>>> listar() {
        return resultSucesso(HttpStatus.OK, investigacoes.listar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalhes da investigação")
    public ResponseEntity<ResultModel<InvestigacaoResponse>> buscar(@PathVariable Long id) {
        return resultSucesso(HttpStatus.OK, investigacoes.buscar(id));
    }

    @PatchMapping("/{id}/iniciar")
    @Operation(summary = "Iniciar investigação aberta")
    public ResponseEntity<ResultModel<InvestigacaoResponse>> iniciar(@PathVariable Long id, Principal principal) {
        return resultSucesso(HttpStatus.OK, investigacoes.iniciar(id, principal.getName()));
    }

    @PatchMapping("/{id}/concluir")
    @Operation(summary = "Concluir investigação com parecer e decisão de fraude",
            description = "Bloqueia ou libera as transações vinculadas que estiverem em análise.")
    public ResponseEntity<ResultModel<InvestigacaoResponse>> concluir(
            @PathVariable Long id, Principal principal, @Valid @RequestBody ParecerRequest request) {
        return resultSucesso(HttpStatus.OK, investigacoes.concluir(
                id, principal.getName(), request.parecer(), request.golpeConfirmado()));
    }

    @GetMapping("/{id}/relatorio")
    @Operation(summary = "Baixar relatório JSON com o parecer e os dados das transações")
    public ResponseEntity<ResultModel<InvestigacaoRelatorio>> relatorio(@PathVariable Long id) {
        return ResponseEntity.ok()
                .headers(headers -> headers.setContentDisposition(
                        ContentDisposition.attachment().filename("investigacao-" + id + ".json").build()))
                .body(ResultModel.sucesso(HttpStatus.OK, investigacoes.relatorio(id)));
    }
}
