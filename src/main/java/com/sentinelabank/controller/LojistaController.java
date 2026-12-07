package com.sentinelabank.controller;

import com.sentinelabank.dto.CadastroLojistaRequest;
import com.sentinelabank.dto.CadastroLojistaResponse;
import com.sentinelabank.service.LojistaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lojistas")
public class LojistaController {

    private final LojistaService lojistaService;

    public  LojistaController(LojistaService lojistaService){
        this.lojistaService = lojistaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CadastroLojistaResponse cadastrar(@Valid @RequestBody CadastroLojistaRequest request){
        // @RequestBody: o JSON do corpo vira o record
        // @Valid: roda as validações do DTO antes de entrar aqui
        return lojistaService.cadastrar(request);
    }
}
