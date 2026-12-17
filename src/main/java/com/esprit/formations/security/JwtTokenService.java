package com.esprit.formations.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Emet les JWT de l'application, signes en RS256.
 * <pre>
 * header  : {"alg":"RS256","typ":"JWT","kid":"..."}
 * payload : {"iss":"http://localhost:8081","aud":["formations-api"],"sub":"admin","preferred_username":"admin",
 *            "roles":["ADMIN"],"iat":...,"nbf":...,"exp":...,"jti":"..."}
 * </pre>
 * Le jeton est autoporteur (stateless) : le serveur n'a rien a stocker, il verifie seulement la signature,
 * l'emetteur, l'audience et la date d'expiration a chaque requete.
 */
@Service
public class JwtTokenService {

    private final JwtEncoder encoder;
    private final JwtProperties props;
    private final JwtKeys keys;

    public JwtTokenService(JwtKeys keys, JwtProperties props) {
        this.keys = keys;
        this.props = props;
        this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(keys.rsaKey())));
    }

    public Jwt emettre(String username, String email, Collection<? extends GrantedAuthority> autorites) {
        Instant maintenant = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(props.issuer())
                .audience(List.of(props.audience()))
                .subject(username)
                .issuedAt(maintenant)
                .notBefore(maintenant)
                .expiresAt(maintenant.plus(props.expiration()))
                .id(UUID.randomUUID().toString())
                .claim("preferred_username", username)
                .claim(RoleClaims.ROLES, RoleClaims.roleNames(autorites));
        if (email != null) {
            claims.claim("email", email);
        }
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).type("JWT").keyId(keys.keyId()).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build()));
    }

    public long dureeEnSecondes() {
        return props.expiration().toSeconds();
    }
}
