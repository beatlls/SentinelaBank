package com.sentinelabank.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.sentinelabank.dto.AtualizarContaRequest;
import com.sentinelabank.dto.ContaResponse;
import com.sentinelabank.dto.ResultModel;
import com.sentinelabank.exception.ErroResposta;
import com.sentinelabank.service.ContaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

import static com.sentinelabank.dto.ResultModel.resultSucesso;

@Tag(name = "Contas")
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/contas")
public class ContaController {

    private final ContaService contaService;

    @GetMapping("/minha")
    @Operation(summary = "Consultar a conta do lojista autenticado")
    public ResponseEntity<ResultModel<ContaResponse>> minhaConta(Principal principal){
        return resultSucesso(HttpStatus.OK, contaService.buscarMinhaConta(email(principal)));
    }

    @PutMapping("/minha")
    @Operation(summary = "Atualizar a conta do lojista autenticado")
    @ApiResponse(responseCode = "409", description = "CPF/CNPJ já vinculado a outra conta",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public ResponseEntity<ResultModel<ContaResponse>> atualizarMinhaConta(Principal principal,
                                             @Valid @RequestBody AtualizarContaRequest request) {
        return resultSucesso(HttpStatus.OK, contaService.atualizarMinhaConta(email(principal), request));
    }

    @GetMapping
    @Operation(summary = "Listar contas como analista")
    public ResponseEntity<ResultModel<List<ContaResponse>>> listar(Principal principal, @RequestParam(required = false) Boolean ativo) {
        return resultSucesso(HttpStatus.OK, contaService.listar(email(principal), ativo));
    }

    // @PathVariable: pega o {id} do caminho
    @GetMapping("/{id}")
    @Operation(summary = "Consultar conta por ID")
    public ResponseEntity<ResultModel<ContaResponse>> buscar(Principal principal, @PathVariable Long id) {
        return resultSucesso(HttpStatus.OK, contaService.buscarPorId(email(principal), id));
    }

    @PatchMapping("/{id}/ativar")
    @Operation(summary = "Ativar conta como analista")
    public ResponseEntity<ResultModel<ContaResponse>> ativar(Principal principal, @PathVariable Long id) {
        return resultSucesso(HttpStatus.OK, contaService.ativar(email(principal), id));
    }

    @PatchMapping("/{id}/desativar")
    @Operation(summary = "Desativar conta como analista")
    public ResponseEntity<ResultModel<ContaResponse>> desativar(Principal principal, @PathVariable Long id) {
        return resultSucesso(HttpStatus.OK, contaService.desativar(email(principal), id));
    }

    // Se ninguém estiver logado, principal vem null; o service trata isso.
    private static String email(Principal principal) {
        return principal == null ? null : principal.getName();
    }


}
