package com.sentinelabank.controller;

import com.sentinelabank.dto.AlertaResponse;
import com.sentinelabank.service.AlertaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/alertas")
@RequiredArgsConstructor
public class AlertaController {

    private final AlertaService alertaService;
    @GetMapping
    public List<AlertaResponse> listarTodos() {
        return alertaService.listarTodos();
    }
    @GetMapping("/conta/{contaId}")
    public List<AlertaResponse> listarPorConta(
            @PathVariable Long contaId) {
        return alertaService.listarPorConta(contaId);
    }
    @PatchMapping("/{id}/visualizar")
    public AlertaResponse marcarComoVisualizado(
            @PathVariable Long id) {
        return alertaService.marcarComoVisualizado(id);
    }
}
