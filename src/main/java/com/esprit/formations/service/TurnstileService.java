package com.esprit.formations.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Verifie cote serveur le jeton Cloudflare Turnstile envoye par le formulaire. */
@Service
public class TurnstileService {

    private static final Logger log = LoggerFactory.getLogger(TurnstileService.class);
    private static final String VERIFY_URL = "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private final boolean enabled;
    private final String siteKey;
    private final String secretKey;
    private final RestClient client = RestClient.create();

    public TurnstileService(@Value("${app.turnstile.enabled:true}") boolean enabled,
                            @Value("${app.turnstile.site-key:}") String siteKey,
                            @Value("${app.turnstile.secret-key:}") String secretKey) {
        this.enabled = enabled;
        this.siteKey = siteKey;
        this.secretKey = secretKey;
    }

    public boolean isEnabled() { return enabled; }

    public String getSiteKey() { return siteKey; }

    public boolean verify(String token, String remoteIp) {
        if (!enabled) {
            return true;
        }
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("secret", secretKey);
            form.add("response", token);
            if (remoteIp != null) {
                form.add("remoteip", remoteIp);
            }
            Map<?, ?> body = client.post()
                    .uri(VERIFY_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            return body != null && Boolean.TRUE.equals(body.get("success"));
        } catch (Exception e) {
            log.warn("Verification Turnstile impossible : {}", e.getMessage());
            return false; // en cas de doute, on refuse (fail closed)
        }
    }
}
