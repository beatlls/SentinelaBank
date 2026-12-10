package com.sentinelabank.config;

import com.sentinelabank.exception.ErroResposta;
import com.sentinelabank.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SegurancaConfig {

    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource(
            @Value("${sentinela.cors.origens}") List<String> origens) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(origens);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(UsuarioRepository repository) {
        return email -> repository.findByEmail(email)
                .map(usuario -> User.withUsername(usuario.getEmail())
                        .password(usuario.getSenhaHash())
                        .roles(usuario.getPerfil().name())
                        .disabled(!Boolean.TRUE.equals(usuario.getAtivo()))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(usuarios);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtDecoder decoder, UsuarioRepository usuarios,
            ObjectMapper mapper, AutorizacaoCadastroAnalista cadastroAnalista)
            throws Exception {
        var bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();
        AuthenticationEntryPoint naoAutenticado = (request, response, ex) -> {
            bearerEntryPoint.commence(request, response, ex);
            escreverErro(response, mapper, "Credenciais ausentes ou inválidas.");
        };
        var bearerAccessDenied = new BearerTokenAccessDeniedHandler();
        AccessDeniedHandler semPermissao = (request, response, ex) -> {
            bearerAccessDenied.handle(request, response, ex);
            escreverErro(response, mapper, "Você não tem permissão para acessar este recurso.");
        };
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/analista/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/saude").permitAll()
                        .requestMatchers(HttpMethod.POST, "/lojistas", "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/analistas").access(cadastroAnalista)
                        .requestMatchers("/error", "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers("/contas/minha").hasRole("LOJISTA")
                        .requestMatchers(HttpMethod.GET, "/contas").hasRole("ANALISTA")
                        .requestMatchers(HttpMethod.PATCH, "/contas/*/ativar", "/contas/*/desativar")
                        .hasRole("ANALISTA")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(naoAutenticado)
                        .accessDeniedHandler(semPermissao))
                .oauth2ResourceServer(server -> server.authenticationEntryPoint(naoAutenticado)
                        .accessDeniedHandler(semPermissao).jwt(jwt -> jwt.decoder(decoder)
                        .jwtAuthenticationConverter(token -> {
                            String email = token.getSubject();
                            if (email == null || email.isBlank()) {
                                throw new InvalidBearerTokenException("Token inválido.");
                            }
                            var usuario = usuarios.findByEmail(email)
                                    .filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                                    .filter(u -> u.getPerfil().name().equals(token.getClaimAsString("perfil")))
                                    .orElseThrow(() -> new InvalidBearerTokenException("Token inválido."));
                            var authorities = AuthorityUtils.createAuthorityList("ROLE_" + usuario.getPerfil().name());
                            return new JwtAuthenticationToken(token, authorities, usuario.getEmail());
                        })))
                .build();
    }

    private static void escreverErro(HttpServletResponse response, ObjectMapper mapper, String mensagem)
            throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), new ErroResposta(mensagem));
    }
}
