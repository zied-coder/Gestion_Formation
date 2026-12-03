package com.esprit.formations.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/** Protection contre la force brute : verrouillage temporaire apres plusieurs echecs de connexion. */
@Service
public class LoginAttemptService {

    private static final class Attempt {
        int failures;
        Instant lockedUntil;
    }

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final Duration lockDuration;

    public LoginAttemptService(@Value("${app.security.max-attempts:5}") int maxAttempts,
                               @Value("${app.security.lock-minutes:15}") long lockMinutes) {
        this.maxAttempts = maxAttempts;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    private String key(String identifiant) {
        return identifiant == null ? "" : identifiant.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isLocked(String identifiant) {
        Attempt a = attempts.get(key(identifiant));
        if (a == null || a.lockedUntil == null) {
            return false;
        }
        if (Instant.now().isAfter(a.lockedUntil)) {
            attempts.remove(key(identifiant));
            return false;
        }
        return true;
    }

    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        Attempt a = attempts.computeIfAbsent(key(event.getAuthentication().getName()), k -> new Attempt());
        synchronized (a) {
            a.failures++;
            if (a.failures >= maxAttempts) {
                a.lockedUntil = Instant.now().plus(lockDuration);
                a.failures = 0;
            }
        }
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        attempts.remove(key(event.getAuthentication().getName()));
    }
}
