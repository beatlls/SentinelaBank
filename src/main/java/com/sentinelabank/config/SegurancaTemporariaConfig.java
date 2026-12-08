package com.sentinelabank.config;

import com.sentinelabank.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

// TEMPORÁRIO: só para testar a parte 1 enquanto a parte 3 não termina.
@Configuration   // avisa o Spring: esta classe cria objetos de configuração
public class SegurancaTemporariaConfig {

    // @Bean = "Spring, guarde este objeto e entregue para quem pedir".
    // É isto que estava faltando para o LojistaService.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Libera o POST /lojistas sem login. O resto continua exigindo login.
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/lojistas", "/error").permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }
}