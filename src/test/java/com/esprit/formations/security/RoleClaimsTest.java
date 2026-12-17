package com.esprit.formations.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RoleClaimsTest {

    @Test
    void lesRolesDuClaimRolesDeviennentDesAutorites() {
        var autorites = RoleClaims.toAuthorities(Map.of("roles", List.of("ADMIN", "USER")));
        assertThat(autorites).extracting(GrantedAuthority::getAuthority).containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
    }

    @Test
    void leFormatKeycloakRealmAccessEstReconnu() {
        var claims = Map.<String, Object>of("realm_access",
                Map.of("roles", List.of("user", "offline_access", "uma_authorization", "default-roles-formations")));
        assertThat(RoleClaims.toAuthorities(claims)).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
    }

    @Test
    void lesRolesInconnusSontIgnores() {
        assertThat(RoleClaims.toAuthorities(Map.of("roles", List.of("SUPERADMIN", "manage-account")))).isEmpty();
        assertThat(RoleClaims.toAuthorities(Map.of())).isEmpty();
        assertThat(RoleClaims.toAuthorities(null)).isEmpty();
    }

    @Test
    void lesNomsDeRolesSontSansPrefixe() {
        var noms = RoleClaims.roleNames(List.of(new SimpleGrantedAuthority("ROLE_USER"),
                new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("SCOPE_openid")));
        assertThat(noms).containsExactly("ADMIN", "USER");
    }
}
