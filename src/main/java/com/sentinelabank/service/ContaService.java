package com.sentinelabank.service;


import com.sentinelabank.dto.AtualizarContaRequest;
import com.sentinelabank.dto.ContaResponse;
import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.PerfilUsuario;
import com.sentinelabank.exception.AcessoNegadoException;
import com.sentinelabank.exception.DocumentoEmUsoException;
import com.sentinelabank.exception.RecursoNaoEncontradoException;
import com.sentinelabank.exception.RegraNegocioException;
import com.sentinelabank.repository.ContaRepository;
import com.sentinelabank.repository.UsuarioRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class ContaService {

    private final ContaRepository contaRepository;
    private final UsuarioRepository usuarioRepository;

    public ContaService(ContaRepository contaRepository, UsuarioRepository usuarioRepository) {
        this.contaRepository = contaRepository;
        this.usuarioRepository = usuarioRepository;

    }

    // 1 - Lojista
    @Transactional(readOnly = true)
    public ContaResponse buscarMinhaConta(String emailLogado) {
        return ContaResponse.from(buscarContaDoLojista(emailLogado));
    }

    @Transactional
    public ContaResponse atualizarMinhaConta(String emailLogado, AtualizarContaRequest request) {
        Conta conta = buscarContaDoLojista(emailLogado);
        String documento = DocumentoUtil.normalizarEValidar(request.documento());
        if (contaRepository.existsByDocumentoAndIdNot(documento, conta.getId())) {
            throw new DocumentoEmUsoException();
        }

        conta.setNomeEstabelecimento(request.nomeEstabelecimento().trim());
        conta.setDocumento(documento);
        return ContaResponse.from(contaRepository.save(conta));
    }

    // 2 - Analista

    @Transactional(readOnly = true)
    public List<ContaResponse> listar(String emailLogado, Boolean ativo) {
        exigirAnalista(usuarioLogado(emailLogado));

        List<Conta> contas = ativo == null ? contaRepository.findAll() : contaRepository.findByAtivo(ativo);
        return contas.stream().map(ContaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ContaResponse buscarPorId(String emailLogado, Long contaId) {
        Usuario usuario = usuarioLogado(emailLogado);
        Conta conta = buscarEntidade(contaId);

        if (!usuario.possuiPerfil(PerfilUsuario.ANALISTA) && !conta.pertenceA(usuario)) {
            throw new AcessoNegadoException("Você só pode consultar a sua própria conta.");
        }
        return ContaResponse.from(conta);
    }

    @Transactional
    public ContaResponse ativar(String emailLogado, Long contaId) {
        exigirAnalista(usuarioLogado(emailLogado));
        Conta conta = buscarEntidade(contaId);
        if (conta.isAtiva()) {
            throw new RegraNegocioException("A conta " + conta.getNumero() + " já está ativa.");
        }
        conta.ativar();
        return ContaResponse.from(contaRepository.save(conta));
    }

    @Transactional
    public ContaResponse desativar(String emailLogado, Long contaId) {
        exigirAnalista(usuarioLogado(emailLogado));
        Conta conta = buscarEntidade(contaId);
        if (!conta.isAtiva()) {
            throw new RegraNegocioException("A conta " + conta.getNumero() + " já está desativada.");
        }
        conta.desativar();
        return ContaResponse.from(contaRepository.save(conta));
    }

    @Transactional(readOnly = true)
    public Conta buscarContaAtivaParaTransacao(Long contaId) {
        Conta conta = buscarEntidade(contaId);
        if (!conta.isAtiva()) {
            throw new RegraNegocioException(
                    "A conta " + conta.getNumero() + " está desativada e não pode registrar transações.");
        }
        return conta;
    }

    @Transactional(readOnly = true)
    public Conta buscarContaDoLojista(String emailLogado) {
        Usuario usuario = usuarioLogado(emailLogado);
        if (!usuario.possuiPerfil(PerfilUsuario.LOJISTA)) {
            throw new AcessoNegadoException("Apenas lojistas possuem conta comercial.");
        }
        return contaRepository.findByTitularId(usuario.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Você ainda não possui uma conta cadastrada."));
    }

    @Transactional(readOnly = true)
    public Conta buscarEntidade(Long contaId) {
        return contaRepository.findById(contaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta " + contaId + " não encontrada."));
    }

    // Descobre quem está logado. Sem e-mail = ninguém logado.
    private Usuario usuarioLogado(String emailLogado) {
        if (emailLogado == null || emailLogado.isBlank()) {
            throw new AcessoNegadoException("Usuário não autenticado.");
        }
        return usuarioRepository.findByEmail(emailLogado.toLowerCase(Locale.ROOT))
                .filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
                .orElseThrow(() -> new AcessoNegadoException("Usuário não autenticado."));
    }

    private void exigirAnalista(Usuario usuario) {
        if (!usuario.possuiPerfil(PerfilUsuario.ANALISTA)) {
            throw new AcessoNegadoException("Apenas analistas bancários podem acessar contas de outros lojistas.");
        }
    }

    }
