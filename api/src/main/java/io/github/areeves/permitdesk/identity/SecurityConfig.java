package io.github.areeves.permitdesk.identity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/** Session cookie sign-in for the single-page app. Responds with status codes, never redirects. */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(
                        requests ->
                                requests.requestMatchers(
                                                "/actuator/health", "/api/v1/config", "/error")
                                        .permitAll()
                                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login")
                                        .permitAll()
                                        .requestMatchers("/api/v1/applications/**")
                                        .hasRole("APPLICANT")
                                        .anyRequest()
                                        .authenticated())
                .csrf(csrf -> csrf.spa())
                .exceptionHandling(
                        errors ->
                                errors.authenticationEntryPoint(
                                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .formLogin(
                        form ->
                                form.loginProcessingUrl("/api/v1/auth/login")
                                        .successHandler(
                                                (request, response, authentication) ->
                                                        response.setStatus(
                                                                HttpStatus.NO_CONTENT.value()))
                                        .failureHandler(
                                                (request, response, exception) ->
                                                        response.setStatus(
                                                                HttpStatus.UNAUTHORIZED.value())))
                .logout(
                        logout ->
                                logout.logoutUrl("/api/v1/auth/logout")
                                        .logoutSuccessHandler(
                                                new HttpStatusReturningLogoutSuccessHandler(
                                                        HttpStatus.NO_CONTENT)))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email ->
                users.findByEmailIgnoreCase(email)
                        .map(
                                user ->
                                        org.springframework.security.core.userdetails.User
                                                .withUsername(user.getEmail())
                                                .password(user.getPasswordHash())
                                                .roles(user.getRole().name())
                                                .build())
                        .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }
}
