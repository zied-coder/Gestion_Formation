package com.esprit.formations.service;

import com.esprit.formations.model.AppUser;
import com.esprit.formations.repository.AppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Charge l'utilisateur depuis la base : connexion par nom d'utilisateur OU par email. */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final AppUserRepository users;

    public CustomUserDetailsService(AppUserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String identifiant) throws UsernameNotFoundException {
        AppUser u = users.findByUsernameIgnoreCase(identifiant)
                .or(() -> users.findByEmailIgnoreCase(identifiant))
                .orElseThrow(() -> new UsernameNotFoundException(identifiant));
        return User.withUsername(u.getUsername())
                .password(u.getPassword())
                .roles(u.getRole().name())
                .disabled(!u.isEnabled())
                .build();
    }
}
