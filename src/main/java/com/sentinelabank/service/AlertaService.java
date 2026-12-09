package com.sentinelabank.service;

import com.sentinelabank.dto.AlertaResponse;
import com.sentinelabank.entity.Alerta;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.repository.AlertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertaService {

    private final AlertaRepository alertaRepository;

    @Transactional
    public void gerarAlerta(Transacao transacao) {
        if (alertaRepository.existsByTransacaoId(transacao.getId())) {
            return;
        }
        Alerta alerta = new Alerta();
        alerta.setTransacao(transacao);
        alerta.setMensagem(
                "Transacao suspeita identificada: "
                        + transacao.getIdentificadorExterno()
        );
        alertaRepository.save(alerta);
    }
    @Transactional(readOnly = true)
    public List<AlertaResponse> listarTodos() {

        return alertaRepository.findAll()
                .stream()
                .map(this::converter)
                .toList();
    }


    @Transactional(readOnly = true)
    public List<AlertaResponse> listarPorConta(Long contaId) {
        return alertaRepository.findByTransacaoContaId(contaId)
                .stream()
                .map(this::converter)
                .toList();
    }


    @Transactional
    public AlertaResponse marcarComoVisualizado(Long id) {
        Alerta alerta = alertaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alerta nao encontrado"));
        alerta.marcarComoVisualizado();
        return converter(alertaRepository.save(alerta));
    }


    private AlertaResponse converter(Alerta alerta) {
        return new AlertaResponse(
                alerta.getId(),
                alerta.getMensagem(),
                alerta.getDataCriacao(),
                alerta.getVisualizado(),
                alerta.getTransacao().getId());
    }


}
