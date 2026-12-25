package com.clinicwaiting;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/wait-times", "/api/wait-times/*").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        // The Angular pages, and Swagger in development. They hold no private data.
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .anyRequest().authenticated())
                // Sends the CSRF token in a cookie that Angular reads automatically
                .csrf(CsrfConfigurer::spa)
                .formLogin(login -> login
                        .loginProcessingUrl("/api/login")
                        .successHandler((request, response, user) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((request, response, error) ->
                                response.setStatus(HttpStatus.UNAUTHORIZED.value())))
                .logout(logout -> logout
                        .logoutUrl("/api/logout")
                        .logoutSuccessHandler((request, response, user) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value())))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler(accessDeniedHandler()))
                .build();
    }

    /** 401 when nobody is logged in, 403 when a logged-in worker's request is refused (no CSRF token). */
    private static AccessDeniedHandler accessDeniedHandler() {
        return (request, response, error) -> {
            boolean loggedIn = SecurityContextHolder.getContext().getAuthentication() != null;
            response.setStatus((loggedIn ? HttpStatus.FORBIDDEN : HttpStatus.UNAUTHORIZED).value());
        };
    }

    @Bean
    UserDetailsService staffAccount(StaffProperties staff) {
        return new InMemoryUserDetailsManager(User.withUsername(staff.username())
                .password(staff.passwordHash())
                .roles("STAFF")
                .build());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
