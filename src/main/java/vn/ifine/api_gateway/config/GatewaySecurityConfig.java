package vn.ifine.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import vn.ifine.api_gateway.security.GatewaySecurityExceptionHandler;
import vn.ifine.api_gateway.security.KeyParser;

@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            GatewaySecurityExceptionHandler securityExceptionHandler, CorsConfigurationSource corsConfigurationSource
    ) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .authorizeExchange(exchange -> exchange
                .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .pathMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password")
                .permitAll()
                .pathMatchers("/actuator/health")
                .permitAll()
                .anyExchange().authenticated()
            )
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint((exchange, ex) -> securityExceptionHandler.handleAuthentication(exchange, ex))
                .accessDeniedHandler((exchange, denied) -> securityExceptionHandler.handleAccessDenied(exchange, denied))
            )
            .oauth2ResourceServer(server -> server
                .jwt(Customizer.withDefaults())
                .authenticationEntryPoint((exchange, ex) -> securityExceptionHandler.handleAuthentication(exchange, ex))
                .accessDeniedHandler((exchange, denied) -> securityExceptionHandler.handleAccessDenied(exchange, denied))
            )
            .build();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder(GatewayJwtProperties jwtProperties) {
        NimbusReactiveJwtDecoder decoder =
            NimbusReactiveJwtDecoder.withPublicKey(KeyParser.parseRsaPublicKey(jwtProperties.getPublicKey())).build();
        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(jwtProperties.getIssuer());
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer));
        return decoder;
    }
}
