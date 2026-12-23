package com.example.internship.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/// Keeps the authentication of a user in the HTTP session.
@Component
public class SessionSecurityContext {

    private final SecurityContextRepository repository = new HttpSessionSecurityContextRepository();

    public void establish(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        // A new session id after login prevents session fixation.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        repository.saveContext(new SecurityContextImpl(authentication), request, response);
    }

    public Optional<Authentication> restore(HttpServletRequest request) {
        return Optional.ofNullable(repository.loadDeferredContext(request).get().getAuthentication());
    }
}
