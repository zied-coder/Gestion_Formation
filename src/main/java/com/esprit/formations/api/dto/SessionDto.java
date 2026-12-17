package com.esprit.formations.api.dto;

import com.esprit.formations.model.SessionFormation;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SessionDto(Long id, String description, LocalDate dateDebut, LocalDate dateFin, String statut,
                         RefDto theme, RefDto formateur, int nbInscrits, List<RefDto> inscrits) {

    /** Vue liste (sans le detail des inscrits). */
    public static SessionDto from(SessionFormation s) {
        return of(s, null);
    }

    /** Vue detail : avec la liste des apprenants inscrits. */
    public static SessionDto detail(SessionFormation s) {
        List<RefDto> inscrits = s.getInscriptions().stream()
                .map(i -> new RefDto(i.getApprenant().getId(), i.getApprenant().getNomComplet()))
                .toList();
        return of(s, inscrits);
    }

    private static SessionDto of(SessionFormation s, List<RefDto> inscrits) {
        RefDto theme = new RefDto(s.getTheme().getId(), s.getTheme().getTheme());
        RefDto formateur = s.getFormateur() == null ? null
                : new RefDto(s.getFormateur().getId(), s.getFormateur().getNomComplet());
        return new SessionDto(s.getId(), s.getDescription(), s.getDateDebut(), s.getDateFin(), s.getStatut(),
                theme, formateur, s.getInscriptions().size(), inscrits);
    }
}
