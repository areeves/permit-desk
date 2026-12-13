package io.github.areeves.permitdesk.identity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/**
 * Session cookie sign-in for the single-page app. Every response is a status code, never a
 * redirect or a login page.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    private static final String LOGIN_URL = "/api/v1/auth/login";
    private static final String LOGOUT_URL = "/api/v1/auth/logout";

    private static final AuthenticationSuccessHandler SIGNED_IN =
            (request, response, authentication) ->
                    response.setStatus(HttpStatus.NO_CONTENT.value());

    private static final AuthenticationFailureHandler SIGN_IN_FAILED =
            (request, response, exception) -> response.setStatus(HttpStatus.UNAUTHORIZED.value());

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        requireSignInExceptWhereListed(http);
        protectFormsWithCsrfTokens(http);
        answerUnauthenticatedWith401(http);
        signInWithStatusCodes(http);
        signOutWithStatusCode(http);
        return http.build();
    }

    /** Add a role rule here when an area of the API belongs to one role. */
    private static void requireSignInExceptWhereListed(HttpSecurity http) {
        http.authorizeHttpRequests(
                requests ->
                        requests.requestMatchers("/actuator/health", "/api/v1/config", "/error")
                                .permitAll()
                                .requestMatchers(HttpMethod.POST, LOGIN_URL)
                                .permitAll()
                                .requestMatchers("/api/v1/applications/**")
                                .hasRole("APPLICANT")
                                .anyRequest()
                                .authenticated());
    }

    /** The web app reads a token from a cookie and sends it back in a header. */
    private static void protectFormsWithCsrfTokens(HttpSecurity http) {
        http.csrf(csrf -> csrf.spa());
    }

    private static void answerUnauthenticatedWith401(HttpSecurity http) {
        http.exceptionHandling(
                errors ->
                        errors.authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
    }

    private static void signInWithStatusCodes(HttpSecurity http) {
        http.formLogin(
                form ->
                        form.loginProcessingUrl(LOGIN_URL)
                                .successHandler(SIGNED_IN)
                                .failureHandler(SIGN_IN_FAILED));
    }

    private static void signOutWithStatusCode(HttpSecurity http) {
        http.logout(
                logout ->
                        logout.logoutUrl(LOGOUT_URL)
                                .logoutSuccessHandler(
                                        new HttpStatusReturningLogoutSuccessHandler(
                                                HttpStatus.NO_CONTENT)));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
