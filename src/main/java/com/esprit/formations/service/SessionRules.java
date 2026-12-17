package com.esprit.formations.service;

import com.esprit.formations.model.SessionFormation;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;

import java.time.temporal.ChronoUnit;

/** Regles metier d'une session de formation, partagees par l'interface web et l'API REST. */
@Component
public class SessionRules {

    public static final int DUREE_MAX_JOURS = 365;

    public void verifier(SessionFormation session, Errors errors) {
        if (session.getTheme() == null || session.getTheme().getId() == null) {
            errors.rejectValue("theme", "error.theme.required");
        }
        if (session.getDateDebut() != null && session.getDateFin() != null
                && session.getDateFin().isBefore(session.getDateDebut())) {
            errors.rejectValue("dateFin", "error.date.order");
        }
        if (!errors.hasFieldErrors("dateFin") && session.getDateDebut() != null && session.getDateFin() != null
                && ChronoUnit.DAYS.between(session.getDateDebut(), session.getDateFin()) > DUREE_MAX_JOURS) {
            errors.rejectValue("dateFin", "error.session.duration");
        }
    }
}
