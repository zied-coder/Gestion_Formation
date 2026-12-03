package com.esprit.formations.config;

import com.esprit.formations.service.LoginAttemptService;
import com.esprit.formations.service.TurnstileService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Avant l'authentification : refuse si le compte est verrouille ou si le jeton anti-robot est invalide. */
public class LoginProtectionFilter extends OncePerRequestFilter {

    private final TurnstileService turnstile;
    private final LoginAttemptService attempts;

    public LoginProtectionFilter(TurnstileService turnstile, LoginAttemptService attempts) {
        this.turnstile = turnstile;
        this.attempts = attempts;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !("POST".equalsIgnoreCase(request.getMethod()) && "/login".equals(path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (attempts.isLocked(request.getParameter("username"))) {
            response.sendRedirect(request.getContextPath() + "/login?locked");
            return;
        }
        if (!turnstile.verify(request.getParameter("cf-turnstile-response"), request.getRemoteAddr())) {
            response.sendRedirect(request.getContextPath() + "/login?captcha");
            return;
        }
        chain.doFilter(request, response);
    }
}
