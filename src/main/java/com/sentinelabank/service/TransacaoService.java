package com.sentinelabank.service;

import com.sentinelabank.dto.TransacaoRequest;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.TransacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final FraudeService fraudeService;
    private final AlertaService alertaService;

    @Transactional
    public TransacaoResponse registrar(TransacaoRequest request) {
        // Validar valor da transacao
        if (request.valor() == null ||
                request.valor().signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O valor deve ser maior que zero");
        }
        // Verificar se a transacao já existe
        if (transacaoRepository.existsByIdentificadorExterno(
                request.identificadorExterno())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transação já cadastrada");
        }
        // Buscar a conta
        Conta conta = contaRepository.findById(request.contaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Conta não encontrada"));
        // Verificar se a conta esta ativa
        if (!Boolean.TRUE.equals(conta.getAtivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Conta inativa");
        }
        // Criar a transacao
        Transacao transacao = new Transacao();
        transacao.setIdentificadorExterno(
                request.identificadorExterno());
        transacao.setValor(request.valor());
        transacao.setDataHora(request.dataHora());
        transacao.setFormaPagamento(request.formaPagamento());
        transacao.setIdentificadorCartao(
                request.identificadorCartao());
        transacao.setConta(conta);
        // Salvar a transacao inicialmente como pendente
        transacaoRepository.save(transacao);
        double score;
        // Solicitar analise de fraude
        try {
            score = fraudeService.analisar(transacao);
            if (!Double.isFinite(score) ||
                    score < 0 || score > 1) {

                throw new IllegalArgumentException(
                        "Score inválido");
            }
        } catch (RuntimeException e) {
            // Se a análise falhar, permanece pendente
            return converter(transacao);
        }
        // Classificar a transacao
        ClassificacaoFraude classificacao;
        if (score >= 0.5) {
            classificacao = ClassificacaoFraude.SUSPEITA;
        } else {
            classificacao = ClassificacaoFraude.SEM_INDICIO;
        }
        transacao.registrarClassificacao(classificacao, score);
        transacaoRepository.save(transacao);
        // Gerar alerta caso seja suspeita
        if (classificacao == ClassificacaoFraude.SUSPEITA) {
            alertaService.gerarAlerta(transacao);
        }
        return converter(transacao);
    }
    @Transactional(readOnly = true)
    public List<TransacaoResponse> listarTodas() {
        return transacaoRepository.findAll()
                .stream()
                .map(this::converter)
                .toList();
    }
    @Transactional(readOnly = true)
    public List<TransacaoResponse> listarPorConta(Long contaId) {
        return transacaoRepository.findByContaId(contaId)
                .stream()
                .map(this::converter)
                .toList();
    }
    @Transactional(readOnly = true)
    public TransacaoResponse buscarPorId(Long id) {

        Transacao transacao = transacaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transação não encontrada"));
        return converter(transacao);
    }
    private TransacaoResponse converter(Transacao transacao) {
        return new TransacaoResponse(
                transacao.getId(),
                transacao.getIdentificadorExterno(),
                transacao.getValor(),
                transacao.getDataHora(),
                transacao.getFormaPagamento(),
                transacao.getClassificacao(),
                transacao.getScoreFraude(),
                transacao.getStatus(),
                transacao.getIdentificadorCartao(),
                transacao.getConta().getId());
    }
}