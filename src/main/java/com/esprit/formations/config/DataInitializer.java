package com.esprit.formations.config;

import com.esprit.formations.model.Apprenant;
import com.esprit.formations.model.AppUser;
import com.esprit.formations.model.Formateur;
import com.esprit.formations.model.Role;
import com.esprit.formations.repository.AppUserRepository;
import com.esprit.formations.repository.ApprenantRepository;
import com.esprit.formations.repository.FormateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

/** Donnees de depart (uniquement si les tables sont vides). */
@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initDonnees(AppUserRepository users, PasswordEncoder encoder,
                                         FormateurRepository formateurs, ApprenantRepository apprenants) {
        return args -> {
            if (users.count() == 0) {
                users.save(utilisateur("admin", "admin@formations.tn", "admin123", Role.ADMIN, encoder));
                users.save(utilisateur("user", "user@formations.tn", "user123", Role.USER, encoder));
            }
            if (formateurs.count() == 0) {
                Formateur f = new Formateur();
                f.setCin("09876543");
                f.setPrenom("Sami");
                f.setNom("Ben Salah");
                f.setEmail("sami.bensalah@example.com");
                f.setDateNaissance(LocalDate.of(1985, 4, 12));
                f.setGrade("Maître assistant");
                f.setFonction("Enseignant formateur");
                f.setDatePremiereFormation(LocalDate.of(2012, 9, 15));
                formateurs.save(f);
            }
            if (apprenants.count() == 0) {
                apprenants.save(apprenant("11111111", "Amine", "Trabelsi", "amine.trabelsi@example.com", "APP-001"));
                apprenants.save(apprenant("22222222", "Salma", "Gharbi", "salma.gharbi@example.com", "APP-002"));
                apprenants.save(apprenant("33333333", "Yassine", "Jlassi", "yassine.jlassi@example.com", "APP-003"));
            }
        };
    }

    private AppUser utilisateur(String username, String email, String motDePasse, Role role, PasswordEncoder encoder) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setEmail(email);
        u.setPassword(encoder.encode(motDePasse));
        u.setRole(role);
        return u;
    }

    private Apprenant apprenant(String cin, String prenom, String nom, String email, String numero) {
        Apprenant a = new Apprenant();
        a.setCin(cin);
        a.setPrenom(prenom);
        a.setNom(nom);
        a.setEmail(email);
        a.setDateNaissance(LocalDate.of(2000, 1, 1));
        a.setNumero(numero);
        a.setDatePremiereInscription(LocalDate.now());
        return a;
    }
}
