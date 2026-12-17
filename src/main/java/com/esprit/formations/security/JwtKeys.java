package com.esprit.formations.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.Map;

/**
 * Paire de cles RSA 2048 qui signe (cle privee) et verifie (cle publique) les JWT emis par l'application.
 * Algorithme RS256 : seul le serveur peut signer, mais n'importe quel service peut verifier
 * grace a la cle publique publiee sur {@code GET /api/auth/jwks}.
 */
@Component
public class JwtKeys {

    private static final Logger log = LoggerFactory.getLogger(JwtKeys.class);
    private static final String FICHIER = "jwt-signing-key.pem";

    private final RSAKey rsaKey;

    public JwtKeys(JwtProperties props) {
        try {
            this.rsaKey = charger(props.keyLocation());
        } catch (GeneralSecurityException | IOException | JOSEException e) {
            throw new IllegalStateException("Impossible de preparer la cle de signature JWT", e);
        }
    }

    public RSAKey rsaKey() {
        return rsaKey;
    }

    public RSAPublicKey publicKey() {
        try {
            return rsaKey.toRSAPublicKey();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    public String keyId() {
        return rsaKey.getKeyID();
    }

    /** Jeu de cles PUBLIQUES au format JWKS (jamais la cle privee). */
    public Map<String, Object> publicJwkSet() {
        return new JWKSet(rsaKey.toPublicJWK()).toJSONObject();
    }

    private static RSAKey charger(String dossier) throws GeneralSecurityException, IOException, JOSEException {
        if (dossier == null || dossier.isBlank()) {
            log.warn("app.jwt.key-location vide : cle JWT generee en memoire (jetons invalides apres redemarrage).");
            return construire(generer());
        }
        Path fichier = Path.of(dossier).resolve(FICHIER);
        if (Files.exists(fichier)) {
            return construire(lire(fichier));
        }
        KeyPair paire = generer();
        ecrire(fichier, paire);
        log.info("Nouvelle cle de signature JWT generee : {}", fichier.toAbsolutePath());
        return construire(paire);
    }

    private static RSAKey construire(KeyPair paire) throws JOSEException {
        return new RSAKey.Builder((RSAPublicKey) paire.getPublic())
                .privateKey(paire.getPrivate())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyIDFromThumbprint()
                .build();
    }

    private static KeyPair generer() throws GeneralSecurityException {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        return g.generateKeyPair();
    }

    private static KeyPair lire(Path fichier) throws IOException, GeneralSecurityException {
        String pem = Files.readString(fichier, StandardCharsets.US_ASCII)
                .replaceAll("-----(BEGIN|END) PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        KeyFactory kf = KeyFactory.getInstance("RSA");
        RSAPrivateCrtKey prive = (RSAPrivateCrtKey) kf.generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
        RSAPublicKey publique = (RSAPublicKey) kf.generatePublic(
                new RSAPublicKeySpec(prive.getModulus(), prive.getPublicExponent()));
        return new KeyPair(publique, prive);
    }

    private static void ecrire(Path fichier, KeyPair paire) throws IOException {
        Files.createDirectories(fichier.getParent());
        String b64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(paire.getPrivate().getEncoded());
        Files.writeString(fichier, "-----BEGIN PRIVATE KEY-----\n" + b64 + "\n-----END PRIVATE KEY-----\n",
                StandardCharsets.US_ASCII);
        try {
            Files.setPosixFilePermissions(fichier, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException ignored) {
            // Windows : pas de permissions POSIX
        }
    }
}
