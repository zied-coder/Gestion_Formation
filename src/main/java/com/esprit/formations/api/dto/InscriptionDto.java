package com.esprit.formations.api.dto;

import com.esprit.formations.model.Inscription;

import java.time.LocalDate;

public record InscriptionDto(Long id, LocalDate dateInscription, RefDto apprenant, RefDto session) {

    public static InscriptionDto from(Inscription i) {
        return new InscriptionDto(i.getId(), i.getDateInscription(),
                new RefDto(i.getApprenant().getId(), i.getApprenant().getNomComplet()),
                new RefDto(i.getSession().getId(), i.getSession().getDescription()));
    }
}
