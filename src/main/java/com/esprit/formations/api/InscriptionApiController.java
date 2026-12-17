package com.esprit.formations.api;

import com.esprit.formations.api.dto.InscriptionDto;
import com.esprit.formations.api.dto.InscriptionRequest;
import com.esprit.formations.model.Inscription;
import com.esprit.formations.repository.ApprenantRepository;
import com.esprit.formations.repository.InscriptionRepository;
import com.esprit.formations.repository.SessionFormationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/inscriptions")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "5. Inscriptions", description = "ADMIN uniquement")
public class InscriptionApiController {

    private final InscriptionRepository inscriptions;
    private final ApprenantRepository apprenants;
    private final SessionFormationRepository sessions;

    public InscriptionApiController(InscriptionRepository inscriptions, ApprenantRepository apprenants,
                                    SessionFormationRepository sessions) {
        this.inscriptions = inscriptions;
        this.apprenants = apprenants;
        this.sessions = sessions;
    }

    @GetMapping
    @Operation(summary = "Liste des inscriptions (ADMIN)")
    public List<InscriptionDto> liste() {
        return inscriptions.findAll(Sort.by(Sort.Direction.DESC, "dateInscription"))
                .stream().map(InscriptionDto::from).toList();
    }

    @PostMapping
    @Operation(summary = "Inscrire un apprenant a une session (ADMIN)")
    public ResponseEntity<InscriptionDto> creer(@Valid @RequestBody InscriptionRequest demande) {
        Inscription i = new Inscription();
        i.setApprenant(apprenants.findById(demande.apprenantId()).orElseThrow(ApiException::notFound));
        i.setSession(sessions.findById(demande.sessionId()).orElseThrow(ApiException::notFound));
        i.setDateInscription(demande.dateInscription() == null ? LocalDate.now() : demande.dateInscription());
        if (inscriptions.existsByApprenantIdAndSessionId(demande.apprenantId(), demande.sessionId())) {
            throw ApiException.conflict("error.enroll.duplicate");
        }
        InscriptionDto cree = InscriptionDto.from(inscriptions.save(i));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.id()).toUri()).body(cree);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Annuler une inscription (ADMIN)")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        if (!inscriptions.existsById(id)) {
            throw ApiException.notFound();
        }
        inscriptions.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
