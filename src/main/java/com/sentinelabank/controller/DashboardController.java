package com.sentinelabank.controller;

import com.sentinelabank.dto.DashboardResponse;
import com.sentinelabank.dto.ResultModel;
import com.sentinelabank.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/dashboards")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboards;

    @GetMapping("/meu")
    @PreAuthorize("hasRole('LOJISTA')")
    @Operation(summary = "Consultar indicadores do próprio estabelecimento")
    public ResponseEntity<ResultModel<DashboardResponse>> meu(Principal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return ResultModel.resultSucesso(HttpStatus.OK, dashboards.meu(principal.getName(), inicio, fim));
    }

    @GetMapping("/conjunto")
    @PreAuthorize("hasRole('ANALISTA')")
    @Operation(summary = "Analisar indicadores e padrões de pelo menos duas contas distintas")
    public ResponseEntity<ResultModel<DashboardResponse>> conjunto(@RequestParam Set<Long> contaIds,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return ResultModel.resultSucesso(HttpStatus.OK, dashboards.conjunto(contaIds, inicio, fim));
    }
}
