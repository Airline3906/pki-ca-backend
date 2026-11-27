package com.pki.ca.config;

import com.pki.ca.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private static final String[] ALL_ADMIN = {"SUPER_ADMIN", "OPERATOR"};

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .headers(h -> h.frameOptions(f -> f.disable()))
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/student/auth/login", "/api/student/auth/register",
                                "/api/student/auth/colleges").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/verify", "/api/verify/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/verify/pdf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/public/**").permitAll()
                        .requestMatchers("/uploads/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/actuator/health").permitAll()

                        .requestMatchers("/api/student/**").hasAuthority("STUDENT")

                        // 仅系统管理员：账号职务
                        .requestMatchers("/api/admin-users/**").hasAuthority("SUPER_ADMIN")

                        // 证照类型管理：业务管理员也可用
                        .requestMatchers("/api/settings/cert-types", "/api/settings/cert-types/**")
                        .hasAnyAuthority(ALL_ADMIN)
                        .requestMatchers("/api/settings/**").hasAuthority("SUPER_ADMIN")

                        // 业务管理员 + 系统管理员：日常业务
                        .requestMatchers(
                                "/api/colleges/**",
                                "/api/students/**",
                                "/api/seals/**",
                                "/api/seal-positions/**",
                                "/api/applications/**",
                                "/api/certificates/**"
                        ).hasAnyAuthority(ALL_ADMIN)

                        .requestMatchers("/api/dashboard/**", "/api/audit-logs/**")
                        .hasAnyAuthority(ALL_ADMIN)
                        .requestMatchers("/api/auth/**").hasAnyAuthority(ALL_ADMIN)

                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
