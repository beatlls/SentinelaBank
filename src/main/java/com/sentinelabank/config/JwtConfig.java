package com.sentinelabank.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    public static final String EMISSOR = "sentinelabank";

    @Bean
    SecretKey jwtChave(@Value("${SENTINELA_JWT_SECRET:}") String segredo) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(segredo);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("SENTINELA_JWT_SECRET deve estar em Base64.");
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("SENTINELA_JWT_SECRET deve conter ao menos 32 bytes em Base64.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtChave) {
        return NimbusJwtEncoder.withSecretKey(jwtChave).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtChave) {
        var decoder = NimbusJwtDecoder.withSecretKey(jwtChave).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMISSOR));
        return decoder;
    }
}
