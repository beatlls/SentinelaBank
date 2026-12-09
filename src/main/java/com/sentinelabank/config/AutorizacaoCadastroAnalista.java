package com.sentinelabank.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.util.Base64;
import java.util.function.Supplier;

@Component
public class AutorizacaoCadastroAnalista implements AuthorizationManager<RequestAuthorizationContext> {

    public static final String CABECALHO = "X-Chave-Provisionamento";
    private final byte[] chave;

    public AutorizacaoCadastroAnalista(@Value("${SENTINELA_ANALISTA_BOOTSTRAP_KEY:}") String chaveConfigurada) {
        chave = decodificar(chaveConfigurada);
        if (!chaveConfigurada.isEmpty() && (chave == null || chave.length < 32)) {
            throw new IllegalStateException("SENTINELA_ANALISTA_BOOTSTRAP_KEY deve conter ao menos 32 bytes em Base64.");
        }
    }

    @Override
    public AuthorizationDecision authorize(Supplier<? extends Authentication> autenticacao,
            RequestAuthorizationContext contexto) {
        Authentication usuario = autenticacao.get();
        if (usuario != null && usuario.isAuthenticated() && !(usuario instanceof AnonymousAuthenticationToken)) {
            return new AuthorizationDecision(usuario.getAuthorities().stream()
                    .anyMatch(autoridade -> autoridade.getAuthority().equals("ROLE_ANALISTA")));
        }
        byte[] recebida = decodificar(contexto.getRequest().getHeader(CABECALHO));
        return new AuthorizationDecision(chave != null && chave.length >= 32
                && recebida != null && MessageDigest.isEqual(chave, recebida));
    }

    private static byte[] decodificar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return null;
        }
        try {
            return Base64.getDecoder().decode(valor);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
