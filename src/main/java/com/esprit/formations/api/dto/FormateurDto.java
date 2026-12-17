package com.esprit.formations.api.dto;

import com.esprit.formations.model.Formateur;

import java.time.LocalDate;

public record FormateurDto(Long id, String cin, String prenom, String nom, String email, LocalDate dateNaissance,
                           String grade, String fonction, LocalDate datePremiereFormation, int nbSessions) {

    public static FormateurDto from(Formateur f) {
        return new FormateurDto(f.getId(), f.getCin(), f.getPrenom(), f.getNom(), f.getEmail(), f.getDateNaissance(),
                f.getGrade(), f.getFonction(), f.getDatePremiereFormation(), f.getSessions().size());
    }
}
