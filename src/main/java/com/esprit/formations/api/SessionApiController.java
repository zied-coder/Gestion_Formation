package com.esprit.formations.api;

import com.esprit.formations.api.dto.SessionDto;
import com.esprit.formations.api.dto.SessionRequest;
import com.esprit.formations.model.SessionFormation;
import com.esprit.formations.repository.FormateurRepository;
import com.esprit.formations.repository.InscriptionRepository;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.repository.SessionSpecifications;
import com.esprit.formations.repository.ThemeFormationRepository;
import com.esprit.formations.service.SessionRules;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@Tag(name = "3. Sessions", description = "Lecture et recherche : USER et ADMIN - Modification : ADMIN")
public class SessionApiController {

    private final SessionFormationRepository sessions;
    private final ThemeFormationRepository themes;
    private final FormateurRepository formateurs;
    private final InscriptionRepository inscriptions;
    private final SessionRules rules;

    public SessionApiController(SessionFormationRepository sessions, ThemeFormationRepository themes,
                                FormateurRepository formateurs, InscriptionRepository inscriptions,
                                SessionRules rules) {
        this.sessions = sessions;
        this.themes = themes;
        this.formateurs = formateurs;
        this.inscriptions = inscriptions;
        this.rules = rules;
    }

    @GetMapping
    @Operation(summary = "Liste / recherche des sessions (theme et periode optionnels)")
    public List<SessionDto> liste(
            @Parameter(description = "Identifiant du theme") @RequestParam(required = false) Long themeId,
            @Parameter(description = "Sessions commencant a partir de cette date (AAAA-MM-JJ)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @Parameter(description = "Sessions terminees au plus tard a cette date (AAAA-MM-JJ)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        return sessions.findAll(SessionSpecifications.criteres(themeId, du, au), Sort.by("dateDebut"))
                .stream().map(SessionDto::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail d'une session avec ses apprenants inscrits")
    public SessionDto une(@PathVariable Long id) {
        return SessionDto.detail(trouver(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Creer une session (ADMIN)")
    public ResponseEntity<SessionDto> creer(@Valid @RequestBody SessionRequest demande) {
        SessionFormation s = appliquer(demande, new SessionFormation());
        SessionDto cree = SessionDto.from(sessions.save(s));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.id()).toUri()).body(cree);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Modifier une session (ADMIN)")
    public SessionDto modifier(@PathVariable Long id, @Valid @RequestBody SessionRequest demande) {
        SessionFormation s = appliquer(demande, trouver(id));
        return SessionDto.from(sessions.save(s));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Supprimer une session et ses inscriptions (ADMIN)")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        trouver(id);
        inscriptions.deleteBySessionId(id);
        sessions.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private SessionFormation trouver(Long id) {
        return sessions.findById(id).orElseThrow(ApiException::notFound);
    }

    /** Copie la demande dans l'entite puis applique les memes regles metier que l'interface web. */
    private SessionFormation appliquer(SessionRequest demande, SessionFormation s) {
        s.setDescription(demande.description().trim());
        s.setDateDebut(demande.dateDebut());
        s.setDateFin(demande.dateFin());
        s.setTheme(themes.findById(demande.themeId()).orElse(null));
        s.setFormateur(demande.formateurId() == null ? null
                : formateurs.findById(demande.formateurId()).orElseThrow(ApiException::notFound));

        BeanPropertyBindingResult erreurs = new BeanPropertyBindingResult(s, "session");
        rules.verifier(s, erreurs);
        if (erreurs.hasErrors()) {
            throw new ApiValidationException(erreurs);
        }
        return s;
    }
}
