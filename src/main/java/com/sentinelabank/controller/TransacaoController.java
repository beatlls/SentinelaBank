package com.sentinelabank.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

import com.sentinelabank.dto.TransacaoRequest;
import com.sentinelabank.dto.FiltroTransacao;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.dto.ResultModel;
import com.sentinelabank.service.TransacaoService;
import com.sentinelabank.service.ImportacaoTransacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

import static com.sentinelabank.dto.ResultModel.resultSucesso;

@Tag(name = "Transações")
@RestController
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/transacoes")
@RequiredArgsConstructor
public class TransacaoController {

    private final TransacaoService transacaoService;
    private final ImportacaoTransacaoService importacaoService;

    @PostMapping(path = "/conta/{contaId}/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ANALISTA') or (hasRole('LOJISTA') and @acessoConta.titular(#contaId, authentication.name))")
    @Operation(summary = "Importar transações fictícias de uma conta a partir de CSV")
    @ApiResponse(responseCode = "201", description = "Transações importadas", useReturnTypeSchema = true)
    public ResponseEntity<ResultModel<List<TransacaoResponse>>> importar(
            @PathVariable Long contaId, @RequestPart("arquivo") MultipartFile arquivo) {
        return resultSucesso(HttpStatus.CREATED, importacaoService.importar(contaId, arquivo));
    }

    @PostMapping
    @PreAuthorize("hasRole('LOJISTA') and @acessoConta.titular(#request.contaId(), authentication.name)")
    @ApiResponse(responseCode = "201", description = "Transação registrada",
            useReturnTypeSchema = true)
    @Operation(summary = "Registrar e classificar uma transação")
    public ResponseEntity<ResultModel<TransacaoResponse>> registrar(
            @Valid @RequestBody TransacaoRequest request) {
        return resultSucesso(HttpStatus.CREATED, transacaoService.registrar(request));
    }
    @GetMapping
    @PreAuthorize("hasRole('ANALISTA')")
    @Operation(summary = "Listar transações")
    public ResponseEntity<ResultModel<List<TransacaoResponse>>> listarTodas(
            @RequestParam(required = false) List<Long> contaIds, @ParameterObject FiltroTransacao filtro) {
        return resultSucesso(HttpStatus.OK, transacaoService.listar(contaIds == null ? List.of() : contaIds, filtro));
    }
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ANALISTA') or @acessoConta.titularDaTransacao(#id, authentication.name)")
    @Operation(summary = "Consultar transação por ID")
    public ResponseEntity<ResultModel<TransacaoResponse>> buscarPorId(
            @PathVariable Long id) {
        return resultSucesso(HttpStatus.OK, transacaoService.buscarPorId(id));
    }
    @GetMapping("/conta/{contaId}")
    @PreAuthorize("hasRole('ANALISTA') or @acessoConta.titular(#contaId, authentication.name)")
    @Operation(summary = "Listar transações de uma conta")
    public ResponseEntity<ResultModel<List<TransacaoResponse>>> listarPorConta(
            @PathVariable Long contaId, @ParameterObject FiltroTransacao filtro) {
        return resultSucesso(HttpStatus.OK, transacaoService.listar(List.of(contaId), filtro));
    }
}
