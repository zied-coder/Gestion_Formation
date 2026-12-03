package com.esprit.formations.service;

import com.esprit.formations.model.Personne;
import com.esprit.formations.repository.PersonneRepository;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;

import java.time.LocalDate;

/** Regles metier communes aux apprenants et formateurs (unicite CIN / email, age minimum). */
@Component
public class PersonneRules {

    private static final int AGE_MINIMUM = 16;

    private final PersonneRepository personnes;

    public PersonneRules(PersonneRepository personnes) {
        this.personnes = personnes;
    }

    public void verifier(Personne p, BindingResult br) {
        if (p.getEmail() != null) {
            p.setEmail(p.getEmail().toLowerCase());
        }
        if (!br.hasFieldErrors("cin") && p.getCin() != null) {
            boolean doublon = p.getId() == null
                    ? personnes.existsByCin(p.getCin())
                    : personnes.existsByCinAndIdNot(p.getCin(), p.getId());
            if (doublon) {
                br.rejectValue("cin", "error.cin.duplicate");
            }
        }
        if (!br.hasFieldErrors("email") && p.getEmail() != null) {
            boolean doublon = p.getId() == null
                    ? personnes.existsByEmailIgnoreCase(p.getEmail())
                    : personnes.existsByEmailIgnoreCaseAndIdNot(p.getEmail(), p.getId());
            if (doublon) {
                br.rejectValue("email", "error.email.duplicate");
            }
        }
        if (!br.hasFieldErrors("dateNaissance") && p.getDateNaissance() != null
                && p.getDateNaissance().isAfter(LocalDate.now().minusYears(AGE_MINIMUM))) {
            br.rejectValue("dateNaissance", "error.age.min");
        }
    }
}
