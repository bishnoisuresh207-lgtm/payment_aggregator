package com.suresh.payment_aggregator.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class JwtSecurityConfig {
    private final JwtCookieFilter jwtCookieFilter;
    private final ApiKeyAuthFilter apiKeyAuthFilter;

    public JwtSecurityConfig(JwtCookieFilter jwtCookieFilter, ApiKeyAuthFilter apiKeyAuthFilter) {
        this.jwtCookieFilter = jwtCookieFilter;
        this.apiKeyAuthFilter = apiKeyAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csif -> csif.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/merchant/**").authenticated()
                        .requestMatchers("/api/payment/**").permitAll()
                        .requestMatchers(
                                "/", "/login", "/logout", "/signup/**", "/dashboard", "/error", "forgot")
                        .permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/merchant/**").hasRole("MERCHANT")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(apiKeyAuthFilter, JwtCookieFilter.class)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(
                                (req, res, ex) -> {
                                    if (req.getRequestURI().startsWith("/api")) {
                                        res.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
                                    } else {
                                        res.sendRedirect("/login");
                                    }
                                })

                        .accessDeniedHandler(
                                (req, res, ex) -> res.sendRedirect("/access-denied")));

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService() {

        return username -> {
            throw new UsernameNotFoundException("Not used");
        };
    }
}
