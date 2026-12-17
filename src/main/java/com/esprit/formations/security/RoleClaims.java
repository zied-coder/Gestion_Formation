package com.esprit.formations.security;

import com.esprit.formations.model.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Transforme les roles contenus dans un jeton (JWT ou ID token OpenID Connect) en autorites Spring Security.
 * <ul>
 *   <li>claim {@code roles} : ajoute par le mapper du realm Keycloak et par les jetons de l'application ;</li>
 *   <li>claim {@code realm_access.roles} : format standard de Keycloak.</li>
 * </ul>
 * Seuls les roles connus de l'application (ADMIN, USER) sont retenus : les roles techniques de Keycloak
 * (offline_access, uma_authorization, default-roles-...) sont ignores. Exemple : "admin" donne ROLE_ADMIN.
 */
public final class RoleClaims {

    public static final String ROLES = "roles";
    public static final String REALM_ACCESS = "realm_access";

    private static final Set<String> CONNUS = Arrays.stream(Role.values()).map(Enum::name)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    private RoleClaims() {
    }

    public static Set<GrantedAuthority> toAuthorities(Map<String, Object> claims) {
        Set<GrantedAuthority> autorites = new LinkedHashSet<>();
        if (claims == null) {
            return autorites;
        }
        Collection<String> roles = new LinkedHashSet<>(asStrings(claims.get(ROLES)));
        if (claims.get(REALM_ACCESS) instanceof Map<?, ?> realmAccess) {
            roles.addAll(asStrings(realmAccess.get(ROLES)));
        }
        for (String r : roles) {
            String nom = r.toUpperCase(Locale.ROOT);
            if (nom.startsWith("ROLE_")) {
                nom = nom.substring(5);
            }
            if (CONNUS.contains(nom)) {
                autorites.add(new SimpleGrantedAuthority("ROLE_" + nom));
            }
        }
        return autorites;
    }

    /** Noms des roles (sans le prefixe ROLE_) : sert a remplir le claim "roles" des jetons locaux. */
    public static List<String> roleNames(Collection<? extends GrantedAuthority> autorites) {
        return autorites.stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .distinct()
                .sorted()
                .toList();
    }

    private static Collection<String> asStrings(Object valeur) {
        if (valeur instanceof Collection<?> c) {
            return c.stream().filter(java.util.Objects::nonNull).map(Object::toString).toList();
        }
        if (valeur instanceof String s && !s.isBlank()) {
            return List.of(s.split("[,\\s]+"));
        }
        return List.of();
    }
}
