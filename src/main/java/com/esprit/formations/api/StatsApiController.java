package com.esprit.formations.api;

import com.esprit.formations.api.dto.StatsDto;
import com.esprit.formations.repository.ApprenantRepository;
import com.esprit.formations.repository.FormateurRepository;
import com.esprit.formations.repository.InscriptionRepository;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.repository.ThemeFormationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "6. Tableau de bord")
public class StatsApiController {

    private final ApprenantRepository apprenants;
    private final FormateurRepository formateurs;
    private final ThemeFormationRepository themes;
    private final SessionFormationRepository sessions;
    private final InscriptionRepository inscriptions;

    public StatsApiController(ApprenantRepository apprenants, FormateurRepository formateurs,
                              ThemeFormationRepository themes, SessionFormationRepository sessions,
                              InscriptionRepository inscriptions) {
        this.apprenants = apprenants;
        this.formateurs = formateurs;
        this.themes = themes;
        this.sessions = sessions;
        this.inscriptions = inscriptions;
    }

    @GetMapping("/api/stats")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Compteurs de la page d'accueil")
    public StatsDto stats() {
        return new StatsDto(apprenants.count(), formateurs.count(), themes.count(), sessions.count(),
                inscriptions.count());
    }
}
