package com.esprit.formations.service;

import com.esprit.formations.model.AppUser;
import com.esprit.formations.model.PasswordResetToken;
import com.esprit.formations.repository.AppUserRepository;
import com.esprit.formations.repository.PasswordResetTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private final AppUserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final long validMinutes;
    private final String baseUrl;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(AppUserRepository users, PasswordResetTokenRepository tokens, PasswordEncoder encoder,
                                ObjectProvider<JavaMailSender> mailSender,
                                @Value("${app.reset.token-minutes:30}") long validMinutes,
                                @Value("${app.base-url:http://localhost:8081}") String baseUrl) {
        this.users = users;
        this.tokens = tokens;
        this.encoder = encoder;
        this.mailSender = mailSender;
        this.validMinutes = validMinutes;
        this.baseUrl = baseUrl;
    }

    /** Cree un jeton pour l'email donne (sans jamais reveler si le compte existe). */
    @Transactional
    public void demander(String email) {
        Optional<AppUser> user = users.findByEmailIgnoreCase(email);
        if (user.isEmpty()) {
            return;
        }
        tokens.deleteByUser(user.get());
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        PasswordResetToken t = new PasswordResetToken();
        t.setTokenHash(hash(token));
        t.setUser(user.get());
        t.setExpiresAt(LocalDateTime.now().plusMinutes(validMinutes));
        tokens.save(t);

        String lien = baseUrl + "/reset-password?token=" + token;
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender != null) {
            try {
                SimpleMailMessage m = new SimpleMailMessage();
                m.setTo(user.get().getEmail());
                m.setSubject("Reinitialisation du mot de passe / Password reset");
                m.setText(lien + "\n\n(" + validMinutes + " min)");
                sender.send(m);
                return;
            } catch (Exception e) {
                log.warn("Envoi d'email impossible : {}", e.getMessage());
            }
        }
        log.info("=== LIEN DE REINITIALISATION (mode developpement) pour {} : {}", user.get().getEmail(), lien);
    }

    public boolean estValide(String token) {
        return trouverValide(token).isPresent();
    }

    @Transactional
    public boolean reinitialiser(String token, String nouveauMotDePasse) {
        Optional<PasswordResetToken> t = trouverValide(token);
        if (t.isEmpty()) {
            return false;
        }
        AppUser u = t.get().getUser();
        u.setPassword(encoder.encode(nouveauMotDePasse));
        users.save(u);
        t.get().setUsed(true);
        tokens.save(t.get());
        return true;
    }

    private Optional<PasswordResetToken> trouverValide(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return tokens.findByTokenHash(hash(token))
                .filter(t -> !t.isUsed() && t.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    private static String hash(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
