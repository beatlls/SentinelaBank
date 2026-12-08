package com.sentinelabank.service;

import com.sentinelabank.dto.DashboardResponse;
import com.sentinelabank.dto.DashboardResponse.*;
import com.sentinelabank.entity.Conta;
import com.sentinelabank.enums.ClassificacaoFraude;
import com.sentinelabank.exception.RecursoNaoEncontradoException;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.TransacaoRepository;
import com.sentinelabank.repository.TransacaoRepository.IndicadorDiario;
import com.sentinelabank.repository.TransacaoRepository.OcorrenciaCartao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final ContaService contaService;
    private final ContaRepository contas;
    private final TransacaoRepository transacoes;

    public DashboardResponse meu(String email, LocalDate inicio, LocalDate fim) {
        return montar(List.of(contaService.buscarContaDoLojista(email)), inicio, fim);
    }

    public DashboardResponse conjunto(Set<Long> contaIds, LocalDate inicio, LocalDate fim) {
        if (contaIds.size() < 2 || contaIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new RegraNegocioException("Informe pelo menos duas contas comerciais distintas e válidas.");
        }
        List<Conta> selecionadas = contas.findAllById(contaIds);
        if (selecionadas.size() != contaIds.size()) {
            throw new RecursoNaoEncontradoException("Uma ou mais contas selecionadas não foram encontradas.");
        }
        return montar(selecionadas, inicio, fim);
    }

    private DashboardResponse montar(List<Conta> selecionadas, LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new RegraNegocioException("O início do período deve ser anterior ou igual ao fim.");
        }
        var desde = inicio == null ? null : inicio.atStartOfDay();
        var fimExclusivo = fim == null || fim.equals(LocalDate.MAX) ? null : fim.plusDays(1).atStartOfDay();
        Set<Long> ids = selecionadas.stream().map(Conta::getId).collect(Collectors.toSet());
        var registros = transacoes.indicadores(ids, desde, fimExclusivo);
        var porConta = registros.stream().collect(Collectors.groupingBy(IndicadorDiario::getContaId));
        var estabelecimentos = selecionadas.stream().sorted(Comparator.comparing(Conta::getId))
                .map(conta -> new Estabelecimento(conta.getId(), conta.getNomeEstabelecimento(),
                        resumir(porConta.getOrDefault(conta.getId(), List.of()))))
                .toList();
        var diarios = registros.stream().collect(Collectors.groupingBy(IndicadorDiario::getDia, TreeMap::new,
                Collectors.toList())).entrySet().stream().map(dia -> {
                    var resumo = resumir(dia.getValue());
                    return new EvolucaoDiaria(dia.getKey(), resumo.quantidadeSuspeitas(), resumo.valorSuspeitas());
                }).toList();
        var padroes = ids.size() > 1 ? detectarPadroes(
                transacoes.ocorrenciasCartao(ids, desde, fimExclusivo, ClassificacaoFraude.SUSPEITA))
                : List.<PadraoEntreContas>of();
        return new DashboardResponse(resumir(registros), estabelecimentos, diarios, padroes);
    }

    private Indicadores resumir(List<IndicadorDiario> registros) {
        long total = 0;
        long suspeitas = 0;
        BigDecimal valor = BigDecimal.ZERO;
        for (var registro : registros) {
            total += registro.getQuantidade();
            if (registro.getClassificacao() == ClassificacaoFraude.SUSPEITA) {
                suspeitas += registro.getQuantidade();
                valor = valor.add(registro.getValor());
            }
        }
        var proporcao = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(suspeitas).divide(BigDecimal.valueOf(total), 6, RoundingMode.HALF_UP);
        return new Indicadores(total, suspeitas, valor, proporcao);
    }

    private List<PadraoEntreContas> detectarPadroes(List<OcorrenciaCartao> ocorrencias) {
        return ocorrencias.stream().collect(Collectors.groupingBy(OcorrenciaCartao::getCartao, TreeMap::new,
                Collectors.toList())).entrySet().stream()
                .filter(grupo -> grupo.getValue().size() >= 2)
                .map(grupo -> new PadraoEntreContas("CARTAO_SUSPEITO_EM_MULTIPLAS_CONTAS", grupo.getKey(),
                        grupo.getValue().stream().map(OcorrenciaCartao::getContaId).sorted().toList(),
                        grupo.getValue().stream().mapToLong(OcorrenciaCartao::getQuantidade).sum()))
                .toList();
    }
}
