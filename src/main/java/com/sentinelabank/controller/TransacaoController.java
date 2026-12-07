package com.sentinelabank.controller;

import com.sentinelabank.dto.TransacaoRequest;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.dto.ContaSuspeitaResponse;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.service.TransacaoService;
import com.sentinelabank.service.ExportacaoCsvService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/transacoes")
@RequiredArgsConstructor
public class TransacaoController {

    private final TransacaoService transacaoService;
    private final ExportacaoCsvService exportacaoCsvService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransacaoResponse registrar(
            @Valid @RequestBody TransacaoRequest request) {

        return transacaoService.registrar(request);
    }
    @GetMapping
    public List<TransacaoResponse> listarTodas() {

        return transacaoService.listarTodas();
    }
    @GetMapping("/{id}")
    public TransacaoResponse buscarPorId(
            @PathVariable Long id) {

        return transacaoService.buscarPorId(id);
    }
    @GetMapping("/conta/{contaId}")
    public List<TransacaoResponse> listarPorConta(
            @PathVariable Long contaId) {

        return transacaoService.listarPorConta(contaId);
    }
    @GetMapping("/filtros")
    public List<TransacaoResponse> filtrar(

            @RequestParam(required = false)
            Long contaId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataInicial,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataFinal,

            @RequestParam(required = false)
            FormaPagamento formaPagamento,

            @RequestParam(required = false)
            ClassificacaoFraude classificacao,

            @RequestParam(required = false)
            StatusTransacao status) {

        return transacaoService.filtrar(
                contaId,
                dataInicial,
                dataFinal,
                formaPagamento,
                classificacao,
                status);
    }
    @GetMapping("/contas-suspeitas")
    public List<ContaSuspeitaResponse> listarContasSuspeitas() {

        return transacaoService.listarContasSuspeitas();
    }
    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportarCsv(

            @RequestParam(required = false)
            Long contaId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataInicial,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataFinal,

            @RequestParam(required = false)
            FormaPagamento formaPagamento,

            @RequestParam(required = false)
            ClassificacaoFraude classificacao,

            @RequestParam(required = false)
            StatusTransacao status) {

        List<TransacaoResponse> transacoes =
                transacaoService.filtrar(
                        contaId,
                        dataInicial,
                        dataFinal,
                        formaPagamento,
                        classificacao,
                        status);
        String csv = exportacaoCsvService.gerarCsv(transacoes);

        byte[] arquivo = ("\uFEFF" + csv)
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=transacoes.csv")
                .contentType(
                        MediaType.parseMediaType(
                                "text/csv;charset=UTF-8"))
                .body(arquivo);
    }
}