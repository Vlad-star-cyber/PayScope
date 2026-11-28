package com.example.pay_scope.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Безопасность REST API: stateless, токен доступа JWT (HS256) в заголовке Authorization: Bearer.
 * Роль и клиент передаются в токене; контроллеры получают AuthUser через @AuthenticationPrincipal.
 * Доступ по URL – первый рубеж; окончательные проверки прав остаются в сервисах (класс Access).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final int MIN_SECRET_BYTES = 32; // 256 бит для HS256

    /** Хэш с солью (NFR-09). Совместим с bcrypt-хэшем администратора из init-db.js. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecretKey jwtSecretKey(@Value("${app.security.jwt-secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "app.security.jwt-secret должен содержать не менее " + MIN_SECRET_BYTES + " байт.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           JwtAuthUserConverter converter,
                                           ApiSecurityErrorHandler errors) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable) // токен в заголовке, cookie-сеансов нет
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/auth/login").permitAll()

                        // только администратор
                        .requestMatchers("/api/users/**", "/api/audit/**", "/api/bank-journal/**",
                                "/api/reports/**", "/api/dashboard/**", "/api/clients/**").hasRole("ADMIN")

                        // только клиент (порядок важен: /my раньше /api/ratings/**)
                        .requestMatchers("/api/notifications/**", "/api/ratings/my").hasRole("CLIENT")
                        .requestMatchers("/api/ratings/**").hasRole("ADMIN")

                        // изменение данных – администратор; чтение – обе роли (отбор по владельцу в сервисах)
                        .requestMatchers(HttpMethod.POST, "/api/payments", "/api/invoices", "/api/deals",
                                "/api/contracts").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/deals/**", "/api/contracts/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/deals/**", "/api/contracts/**").hasRole("ADMIN")

                        // справочники, смена пароля, выход, чтение счетов/платежей/договоров
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(converter))
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors));
        return http.build();
    }
}