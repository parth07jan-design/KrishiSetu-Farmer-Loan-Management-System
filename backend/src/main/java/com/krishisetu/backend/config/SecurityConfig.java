
package com.krishisetu.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.properties.AppProperties;
import com.krishisetu.backend.security.TokenAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final TokenAuthenticationFilter tokenFilter;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public SecurityConfig(
            TokenAuthenticationFilter tokenFilter,
            AppProperties appProperties,
            ObjectMapper objectMapper) {

        this.tokenFilter = tokenFilter;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)

            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            .sessionManagement(sm ->
                sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .exceptionHandling(eh -> eh

                .authenticationEntryPoint((req, res, ex) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);

                    objectMapper.writeValue(
                        res.getOutputStream(),
                        ApiResponse.error(
                            "UNAUTHORIZED",
                            "Please sign in to access this resource."
                        )
                    );
                })

                .accessDeniedHandler((req, res, ex) -> {
                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);

                    objectMapper.writeValue(
                        res.getOutputStream(),
                        ApiResponse.error(
                            "FORBIDDEN",
                            "You do not have permission to access this resource."
                        )
                    );
                })
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    HttpMethod.GET,
                    "/", "/index.html", "/favicon.ico",
                    "/css/**", "/js/**", "/images/**", "/assets/**"
                ).permitAll()

                .requestMatchers(HttpMethod.GET, "/api/health").permitAll()

                .requestMatchers(
                    "/api/auth/register",
                    "/api/auth/login"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/emi/calculate",
                    "/api/loans/types"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/emi/calculate"
                ).permitAll()

                .requestMatchers("/api/payments/checkout/**").permitAll()

                .requestMatchers(
                    "/api/payments/razorpay/browser-verify"
                ).permitAll()

                .requestMatchers("/api/admin/**").hasRole("ADMIN")

                .requestMatchers("/api/farmer/**")
                    .hasAnyRole("FARMER", "ADMIN")

                .anyRequest().authenticated()
            )

            .addFilterBefore(
                tokenFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration cfg = new CorsConfiguration();

        List<String> origins = new ArrayList<>(
            Arrays.stream(
                appProperties.getCors().getAllowedOrigins().split(",")
            )
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList()
        );

        // Allow deployed Vercel frontend
        origins.add(
            "https://krishisetu-farmer-loan-management-s.vercel.app"
        );

        cfg.setAllowedOrigins(origins.stream().distinct().toList());

        cfg.setAllowedMethods(List.of(
            "GET",
            "POST",
            "PUT",
            "PATCH",
            "DELETE",
            "OPTIONS"
        ));

        cfg.setAllowedHeaders(List.of(
            "Authorization",
            "Content-Type",
            "Accept"
        ));

        cfg.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", cfg);

        return source;
    }
}
