package com.sentinelabank.controller;

import com.sentinelabank.dto.AtualizarContaRequest;
import com.sentinelabank.dto.ContaResponse;
import com.sentinelabank.service.ContaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/contas")
public class ContaController {

    private  final ContaService contaService;

    public ContaController (ContaService contaService){
        this.contaService = contaService;
    }


    @GetMapping("/minha")
    public ContaResponse minhaConta(Principal principal){
        return contaService.buscarMinhaConta(email(principal));
    }

    @PutMapping("/minha")
    public ContaResponse atualizarMinhaConta(Principal principal,
                                             @Valid @RequestBody AtualizarContaRequest request) {
        return contaService.atualizarMinhaConta(email(principal), request);
    }

    @GetMapping
    public List<ContaResponse> listar(Principal principal, @RequestParam(required = false) Boolean ativo) {
        return contaService.listar(email(principal), ativo);
    }

    // @PathVariable: pega o {id} do caminho
    @GetMapping("/{id}")
    public ContaResponse buscar(Principal principal, @PathVariable Long id) {
        return contaService.buscarPorId(email(principal), id);
    }

    @PatchMapping("/{id}/ativar")
    public ContaResponse ativar(Principal principal, @PathVariable Long id) {
        return contaService.ativar(email(principal), id);
    }

    @PatchMapping("/{id}/desativar")
    public ContaResponse desativar(Principal principal, @PathVariable Long id) {
        return contaService.desativar(email(principal), id);
    }

    // Se ninguém estiver logado, principal vem null; o service trata isso.
    private static String email(Principal principal) {
        return principal == null ? null : principal.getName();
    }


}
