package com.sentinelabank.service;

import com.sentinelabank.dto.TransacaoRequest;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.dto.ContaSuspeitaResponse;
import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.enums.FormaPagamento;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.TransacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Comparator;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final FraudeService fraudeService;
    private final AlertaService alertaService;

    @Transactional
    public TransacaoResponse registrar(TransacaoRequest request) {

        if (request.valor() == null || request.valor().signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O valor deve ser maior que zero");
        }
        if (transacaoRepository.existsByIdentificadorExterno(
                request.identificadorExterno())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transação já cadastrada");
        }
        Conta conta = contaRepository.findById(request.contaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Conta não encontrada"));

        if (!Boolean.TRUE.equals(conta.getAtivo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Conta inativa");
        }
        Transacao transacao = new Transacao();
        transacao.setIdentificadorExterno(request.identificadorExterno());
        transacao.setValor(request.valor());
        transacao.setDataHora(request.dataHora());
        transacao.setFormaPagamento(request.formaPagamento());
        transacao.setIdentificadorCartao(request.identificadorCartao());
        transacao.setConta(conta);
        transacao.setTipoMovimentacao(request.tipoMovimentacao());
        transacao.setRemetente(request.remetente());
        transacao.setDestinatario(request.destinatario());

        transacaoRepository.save(transacao);

        double score;
        try {
            score = fraudeService.analisar(transacao);
            if (!Double.isFinite(score) || score < 0 || score > 1) {
                throw new IllegalArgumentException("Score inválido");
            }
        } catch (RuntimeException e) {
            return converter(transacao);
        }
        ClassificacaoFraude classificacao;

        if (score >= 0.5) {
            classificacao = ClassificacaoFraude.SUSPEITA;
        } else {
            classificacao = ClassificacaoFraude.SEM_INDICIO;
        }
        transacao.registrarClassificacao(classificacao, score);
        transacaoRepository.save(transacao);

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
    @Transactional(readOnly = true)
    public List<TransacaoResponse> filtrar(
            Long contaId,
            LocalDate dataInicial,
            LocalDate dataFinal,
            FormaPagamento formaPagamento,
            ClassificacaoFraude classificacao,
            StatusTransacao status) {

        if (dataInicial != null &&
                dataFinal != null &&
                dataInicial.isAfter(dataFinal)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data inicial não pode ser maior que a data final");
        }
        Specification<Transacao> specification =
                (root, query, criteriaBuilder) -> {
                    List<Predicate> filtros = new ArrayList<>();
                    if (contaId != null) {
                        filtros.add(criteriaBuilder.equal(
                                root.get("conta").get("id"), contaId));
                    }
                    if (dataInicial != null) {
                        filtros.add(criteriaBuilder.greaterThanOrEqualTo(
                                root.<LocalDateTime>get("dataHora"),
                                dataInicial.atStartOfDay()));
                    }
                    if (dataFinal != null) {
                        filtros.add(criteriaBuilder.lessThan(
                                root.<LocalDateTime>get("dataHora"),
                                dataFinal.plusDays(1).atStartOfDay()));
                    }
                    if (formaPagamento != null) {
                        filtros.add(criteriaBuilder.equal(
                                root.get("formaPagamento"),
                                formaPagamento));
                    }
                    if (classificacao != null) {
                        filtros.add(criteriaBuilder.equal(
                                root.get("classificacao"),
                                classificacao));
                    }
                    if (status != null) {
                        filtros.add(criteriaBuilder.equal(
                                root.get("status"), status));
                    }
                    return criteriaBuilder.and(
                            filtros.toArray(new Predicate[0]));
                };
        return transacaoRepository.findAll(
                        specification,
                        Sort.by(Sort.Direction.DESC, "dataHora"))
                .stream()
                .map(this::converter)
                .toList();
    }
    @Transactional(readOnly = true)
    public List<ContaSuspeitaResponse> listarContasSuspeitas() {

        List<Transacao> transacoes =
                transacaoRepository.findByClassificacaoAndStatus(
                        ClassificacaoFraude.SUSPEITA,
                        StatusTransacao.EM_ANALISE);

        Map<Long, List<Transacao>> transacoesPorConta =
                transacoes.stream()
                        .collect(Collectors.groupingBy(
                                transacao -> transacao.getConta().getId()));

        List<ContaSuspeitaResponse> resultado = new ArrayList<>();

        for (List<Transacao> lista : transacoesPorConta.values()) {
            Conta conta = lista.get(0).getConta();

            BigDecimal valorTotal = lista.stream()
                    .map(Transacao::getValor)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            LocalDateTime ultimaTransacao = lista.stream()
                    .map(Transacao::getDataHora)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            resultado.add(new ContaSuspeitaResponse(
                    conta.getId(),
                    conta.getNumero(),
                    conta.getNomeEstabelecimento(),
                    (long) lista.size(),
                    valorTotal,
                    ultimaTransacao));
        }
        resultado.sort(Comparator.comparing(
                        ContaSuspeitaResponse::ultimaTransacaoSuspeita)
                .reversed());
        return resultado;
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
                transacao.getConta().getId(),
                transacao.getTipoMovimentacao(),
                transacao.getRemetente(),
                transacao.getDestinatario());
    }
}