package com.sentinelabank.controller;

import com.sentinelabank.dto.CadastroAnalistaRequest;
import com.sentinelabank.dto.CadastroAnalistaResponse;
import com.sentinelabank.dto.ResultModel;
import com.sentinelabank.service.AnalistaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@Tag(name = "Analistas")
@RestController
@RequiredArgsConstructor
@RequestMapping("/analistas")
public class AnalistaController {

    private final AnalistaService analistas;

    @PostMapping
    @Operation(summary = "Cadastrar um analista",
            security = {@SecurityRequirement(name = "bearerAuth"), @SecurityRequirement(name = "provisionamentoAnalista")})
    @ApiResponse(responseCode = "201", description = "Analista cadastrado", useReturnTypeSchema = true)
    public ResponseEntity<ResultModel<CadastroAnalistaResponse>> cadastrar(
            Principal principal, @Valid @RequestBody CadastroAnalistaRequest request) {
        return ResultModel.resultSucesso(HttpStatus.CREATED, analistas.cadastrar(request, principal == null));
    }
}
