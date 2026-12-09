package com.sentinelabank.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.sentinelabank.dto.CadastroLojistaRequest;
import com.sentinelabank.dto.CadastroLojistaResponse;
import com.sentinelabank.dto.ResultModel;
import com.sentinelabank.exception.ErroResposta;
import com.sentinelabank.service.LojistaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Lojistas")
@RestController
@RequiredArgsConstructor
@RequestMapping("/lojistas")
public class LojistaController {

    private final LojistaService lojistaService;

    @PostMapping
    @Operation(summary = "Cadastrar um lojista e sua conta comercial")
    @ApiResponse(responseCode = "201", description = "Lojista cadastrado",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "409", description = "E-mail ou CPF/CNPJ já cadastrado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public ResponseEntity<ResultModel<CadastroLojistaResponse>> cadastrar(
            @Valid
            @RequestBody
            CadastroLojistaRequest request) {
        return ResultModel.resultSucesso(HttpStatus.CREATED, lojistaService.cadastrar(request));
    }

}
