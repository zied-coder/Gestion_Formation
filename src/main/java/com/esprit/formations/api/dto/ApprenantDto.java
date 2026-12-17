package com.esprit.formations.api.dto;

import com.esprit.formations.model.Apprenant;

import java.time.LocalDate;

public record ApprenantDto(Long id, String cin, String prenom, String nom, String email, LocalDate dateNaissance,
                           String numero, LocalDate datePremiereInscription, int nbInscriptions) {

    public static ApprenantDto from(Apprenant a) {
        return new ApprenantDto(a.getId(), a.getCin(), a.getPrenom(), a.getNom(), a.getEmail(), a.getDateNaissance(),
                a.getNumero(), a.getDatePremiereInscription(), a.getInscriptions().size());
    }
}
