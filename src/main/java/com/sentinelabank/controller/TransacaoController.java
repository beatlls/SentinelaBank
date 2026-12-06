package com.sentinelabank.controller;

import com.sentinelabank.dto.TransacaoRequest;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.service.TransacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/transacoes")
@RequiredArgsConstructor
public class TransacaoController {

    private final TransacaoService transacaoService;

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
}
