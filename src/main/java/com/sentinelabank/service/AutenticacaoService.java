package com.sentinelabank.service;

import com.sentinelabank.config.JwtConfig;
import com.sentinelabank.dto.LoginRequest;
import com.sentinelabank.dto.LoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AutenticacaoService {

    private static final Duration VALIDADE = Duration.ofMinutes(15);
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;

    public LoginResponse autenticar(LoginRequest request) {
        if (request.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Credenciais inválidas.");
        }
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        var autenticado = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.senha()));
        String perfil = autenticado.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autoridade -> autoridade.startsWith("ROLE_"))
                .map(autoridade -> autoridade.substring("ROLE_".length()))
                .findFirst().orElseThrow();
        Instant agora = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.EMISSOR)
                .subject(autenticado.getName())
                .issuedAt(agora)
                .expiresAt(agora.plus(VALIDADE))
                .claim("perfil", perfil)
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", VALIDADE.toSeconds());
    }
}
