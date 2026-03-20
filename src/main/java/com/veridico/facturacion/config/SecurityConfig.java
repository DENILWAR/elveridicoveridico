package com.veridico.facturacion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración de seguridad para la API REST.
 *
 * IMPORTANTE: Esta es una configuración básica para desarrollo.
 * Para producción, implementar autenticación/autorización completa.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // Deshabilitado para API REST
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        // Permitir actuator y health checks sin autenticación
                        .requestMatchers("/actuator/**", "/*/health").permitAll()
                        // Permitir verificación de cadena sin autenticación
                        .requestMatchers("/billing-records/verify-chain").permitAll()
                        // TODO: En producción, requerir autenticación para todo lo demás
                        .anyRequest().permitAll() // CAMBIAR EN PRODUCCIÓN
                );

        return http.build();
    }
}
