package br.edu.ifs.web1.coletaseletiva.config;

import static org.springframework.security.config.Customizer.withDefaults;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import br.edu.ifs.web1.coletaseletiva.dto.common.ErroResponse;
import br.edu.ifs.web1.coletaseletiva.exception.AcessoNegadoException;
import br.edu.ifs.web1.coletaseletiva.security.UsuarioAutenticado;
import br.edu.ifs.web1.coletaseletiva.services.contexto.ContextoService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SegurancaConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecretKey chaveJwt(@Value("${JWT_SECRET:}") String segredo) {
        byte[] bytes;
        if (segredo.isBlank()) {
            bytes = new byte[32]; new SecureRandom().nextBytes(bytes);
            LoggerFactory.getLogger(SegurancaConfig.class).warn(
                    "JWT_SECRET ausente: chave temporária criada em memória; reiniciar invalida os tokens.");
        } else {
            bytes = segredo.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET precisa de pelo menos 32 bytes UTF-8.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey chaveJwt) { return new NimbusJwtEncoder(new ImmutableSecret<>(chaveJwt)); }

    @Bean
    JwtDecoder jwtDecoder(SecretKey chaveJwt, Clock relogio) {
        var decoder = NimbusJwtDecoder.withSecretKey(chaveJwt).macAlgorithm(MacAlgorithm.HS256).build();
        var tempo = new JwtTimestampValidator(Duration.ZERO);
        tempo.setClock(relogio);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(tempo, new JwtIssuerValidator("coleta-seletiva-api"),
                jwt -> jwt.getExpiresAt() == null ? OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "Token sem expiração.", null)) : OAuth2TokenValidatorResult.success()));
        return decoder;
    }

    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource(
            @Value("${APP_CORS_ALLOWED_ORIGINS:http://localhost:8081,http://127.0.0.1:8081}") String origensConfiguradas) {
        var origens = Arrays.stream(origensConfiguradas.split(","))
                .map(String::strip)
                .filter(origem -> !origem.isEmpty())
                .toList();
        if (origens.stream().anyMatch(origem -> origem.contains("*"))) {
            throw new IllegalArgumentException("APP_CORS_ALLOWED_ORIGINS aceita somente origens sem curingas.");
        }

        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(origens);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT));
        cors.setExposedHeaders(List.of(HttpHeaders.LOCATION));
        cors.setAllowCredentials(false);

        var configuracoes = new UrlBasedCorsConfigurationSource();
        configuracoes.registerCorsConfiguration("/api/**", cors);
        return configuracoes;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ContextoService contextos, ObjectMapper json) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form.disable()).httpBasic(basic -> basic.disable())
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/v1/publico/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/cadastro").permitAll()
                        .requestMatchers("/api/v1/usuarios/**", "/api/v1/indicadores/**", "/api/v1/demo/**",
                                "/api/v1/materiais/**", "/api/v1/pontos/**").hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/operadores/{id}").hasAnyRole("ADMINISTRADOR", "OPERADOR")
                        .requestMatchers("/api/v1/operadores/**").hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/moradores").hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/moradores/{id}/situacao").hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/v1/moradores/**").hasAnyRole("ADMINISTRADOR", "MORADOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/solicitacoes").hasRole("MORADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/solicitacoes/{id}/dados").hasRole("MORADOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/solicitacoes/{id}/cancelamento").hasAnyRole("MORADOR", "OPERADOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/solicitacoes/**").hasRole("OPERADOR")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> erro(json, res, 401, "NAO_AUTENTICADO", "Autenticação necessária ou token inválido."))
                        .accessDeniedHandler((req, res, ex) -> erro(json, res, 403, "ACESSO_NEGADO", "Operação não permitida para este perfil.")))
                .oauth2ResourceServer(oauth -> oauth
                        .authenticationEntryPoint((req, res, ex) -> erro(json, res, 401, "NAO_AUTENTICADO", "Autenticação necessária ou token inválido."))
                        .accessDeniedHandler((req, res, ex) -> erro(json, res, 403, "ACESSO_NEGADO", "Operação não permitida para este perfil."))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                            try {
                                UsuarioAutenticado usuario = contextos.resolverUsuario(Long.parseLong(token.getSubject()));
                                var permissao = new SimpleGrantedAuthority("ROLE_" + usuario.contexto().tipo().name());
                                return UsernamePasswordAuthenticationToken.authenticated(usuario, null, List.of(permissao));
                            } catch (NumberFormatException | AcessoNegadoException ex) {
                                throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"), "Conta indisponível.");
                            }
                        })));
        return http.build();
    }

    private static void erro(ObjectMapper json, HttpServletResponse response, int status, String codigo, String mensagem)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        if (status == 401) response.setHeader("WWW-Authenticate", "Bearer");
        json.writeValue(response.getOutputStream(), new ErroResponse(codigo, mensagem, List.of()));
    }
}
