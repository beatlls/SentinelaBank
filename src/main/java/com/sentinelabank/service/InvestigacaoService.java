package com.sentinelabank.service;

import com.sentinelabank.dto.InvestigacaoRelatorio;
import com.sentinelabank.dto.InvestigacaoRequest;
import com.sentinelabank.dto.InvestigacaoResponse;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.entity.Investigacao;
import com.sentinelabank.entity.Transacao;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.enums.StatusTransacao;
import com.sentinelabank.exception.AcessoNegadoException;
import com.sentinelabank.exception.RecursoNaoEncontradoException;
import com.sentinelabank.repository.InvestigacaoRepository;
import com.sentinelabank.repository.TransacaoRepository;
import com.sentinelabank.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ANALISTA')")
@Transactional(readOnly = true)
public class InvestigacaoService {

    private final InvestigacaoRepository investigacoes;
    private final TransacaoRepository transacoes;
    private final UsuarioRepository usuarios;

    @Transactional
    public InvestigacaoResponse abrir(String email, InvestigacaoRequest request) {
        var analista = usuarios.findByEmail(email)
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()) && u.possuiPerfil(PerfilUsuario.ANALISTA))
                .orElseThrow(() -> new AcessoNegadoException("Usuário não autorizado."));
        var selecionadas = transacoes.findAllById(request.transacaoIds());
        if (selecionadas.size() != request.transacaoIds().size()) {
            throw new RecursoNaoEncontradoException("Uma ou mais transações não foram encontradas.");
        }
        return InvestigacaoResponse.from(investigacoes.save(
                new Investigacao(request.titulo().strip(), request.descricao().strip(), analista, selecionadas)));
    }

    public List<InvestigacaoResponse> listar() {
        return investigacoes.findAll(Sort.by(Sort.Direction.DESC, "dataAbertura", "id")).stream()
                .map(InvestigacaoResponse::from).toList();
    }

    public InvestigacaoResponse buscar(Long id) {
        return InvestigacaoResponse.from(buscarEntidade(id));
    }

    @Transactional
    public InvestigacaoResponse iniciar(Long id, String email) {
        var investigacao = buscarDoResponsavel(id, email);
        investigacao.iniciar();
        return InvestigacaoResponse.from(investigacao);
    }

    @Transactional
    public InvestigacaoResponse concluir(Long id, String email, String parecer, boolean golpeConfirmado) {
        var investigacao = buscarDoResponsavel(id, email);
        investigacao.concluir(parecer.strip());
        var statusFinal = golpeConfirmado ? StatusTransacao.BLOQUEADA : StatusTransacao.LIBERADA;
        transacoes.buscarVinculadasParaDecisao(id, StatusTransacao.EM_ANALISE)
                .forEach(transacao -> transacao.atualizarStatus(statusFinal));
        return InvestigacaoResponse.from(investigacao);
    }

    public InvestigacaoRelatorio relatorio(Long id) {
        var investigacao = buscarEntidade(id);
        return new InvestigacaoRelatorio(InvestigacaoResponse.from(investigacao),
                investigacao.getTransacoes().stream().sorted(Comparator.comparing(Transacao::getId))
                        .map(TransacaoResponse::from).toList());
    }

    private Investigacao buscarEntidade(Long id) {
        return investigacoes.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Investigação não encontrada."));
    }

    private Investigacao buscarDoResponsavel(Long id, String email) {
        var investigacao = investigacoes.findBloqueadaById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Investigação não encontrada."));
        if (!investigacao.getAnalista().getEmail().equals(email)) {
            throw new AcessoNegadoException("Apenas o analista responsável pode alterar a investigação.");
        }
        return investigacao;
    }
}
