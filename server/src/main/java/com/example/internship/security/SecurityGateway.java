package com.example.internship.security;

import com.example.internship.controller.authentication.LoginController;
import com.example.internship.dto.Credentials;
import com.example.internship.validation.InputValidator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/// Entry point of every request: signs users in, restores their session and checks their role.
@Configuration
class SecurityGateway {

    @Bean
    SecurityFilterChain filter(
        HttpSecurity http,
        LoginController loginController,
        SessionSecurityContext sessionSecurityContext,
        InputValidator inputValidator,
        JsonMapper jsonMapper,
        @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver
    ) throws Exception {
        // Not a bean, otherwise the servlet container would also register it outside this chain.
        var sessionFilter = new SessionFilter(
            loginController,
            sessionSecurityContext,
            inputValidator,
            jsonMapper,
            exceptionResolver
        );
        return http
            // The client reads the token from the XSRF-TOKEN cookie and returns it in the X-XSRF-TOKEN header.
            .csrf(CsrfConfigurer::spa)
            .securityContext(AbstractHttpConfigurer::disable)
            .addFilterBefore(sessionFilter, LogoutFilter.class)
            .authorizeHttpRequests(requests ->
                requests
                    .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**")
                    .permitAll()
                    .requestMatchers("/api/student/**")
                    .hasRole("STUDENT")
                    .anyRequest()
                    .authenticated()
            )
            .exceptionHandling(exceptions ->
                exceptions.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            )
            .logout(logout ->
                logout.logoutUrl("/api/auth/logout").logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler())
            )
            .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /// Handles the login request itself and restores the session for all others.
    @RequiredArgsConstructor
    static class SessionFilter extends OncePerRequestFilter {

        private static final RequestMatcher LOGIN = PathPatternRequestMatcher.withDefaults().matcher(
            HttpMethod.POST,
            "/api/auth/login"
        );

        private final LoginController loginController;
        private final SessionSecurityContext sessionSecurityContext;
        private final InputValidator inputValidator;
        private final JsonMapper jsonMapper;
        private final HandlerExceptionResolver exceptionResolver;

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException
        {
            if (LOGIN.matches(request)) {
                login(request, response);
                return;
            }
            sessionSecurityContext
                .restore(request)
                .ifPresent(authentication -> SecurityContextHolder.setContext(new SecurityContextImpl(authentication)));
            try {
                chain.doFilter(request, response);
            } finally {
                SecurityContextHolder.clearContext();
            }
        }

        private void login(HttpServletRequest request, HttpServletResponse response) throws IOException {
            try {
                Credentials credentials = inputValidator.validate(readCredentials(request));
                Authentication authentication = loginController.login(credentials);
                sessionSecurityContext.establish(request, response, authentication);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                jsonMapper.writeValue(response.getOutputStream(), authentication.getPrincipal());
            } catch (RuntimeException e) {
                if (exceptionResolver.resolveException(request, response, null, e) == null) {
                    throw e;
                }
            }
        }

        private Credentials readCredentials(HttpServletRequest request) throws IOException {
            try {
                Credentials credentials = jsonMapper.readValue(request.getInputStream(), Credentials.class);
                return credentials == null ? new Credentials(null, null) : credentials;
            } catch (JacksonException e) {
                throw new IllegalArgumentException("Thông tin đăng nhập không hợp lệ");
            }
        }
    }
}
