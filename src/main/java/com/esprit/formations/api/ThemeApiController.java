package com.esprit.formations.api;

import com.esprit.formations.api.dto.ThemeDto;
import com.esprit.formations.api.dto.ThemeRequest;
import com.esprit.formations.model.ThemeFormation;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.repository.ThemeFormationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/themes")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@Tag(name = "2. Themes", description = "Lecture : USER et ADMIN - Modification : ADMIN")
public class ThemeApiController {

    private final ThemeFormationRepository themes;
    private final SessionFormationRepository sessions;

    public ThemeApiController(ThemeFormationRepository themes, SessionFormationRepository sessions) {
        this.themes = themes;
        this.sessions = sessions;
    }

    @GetMapping
    @Operation(summary = "Liste des themes")
    public List<ThemeDto> liste() {
        return themes.findAll(Sort.by("theme")).stream().map(ThemeDto::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Un theme")
    public ThemeDto un(@PathVariable Long id) {
        return ThemeDto.from(trouver(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Creer un theme (ADMIN)")
    public ResponseEntity<ThemeDto> creer(@Valid @RequestBody ThemeRequest demande) {
        ThemeFormation t = new ThemeFormation();
        appliquer(demande, t);
        ThemeDto cree = ThemeDto.from(themes.save(t));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.id()).toUri()).body(cree);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Modifier un theme (ADMIN)")
    public ThemeDto modifier(@PathVariable Long id, @Valid @RequestBody ThemeRequest demande) {
        ThemeFormation t = trouver(id);
        appliquer(demande, t);
        return ThemeDto.from(themes.save(t));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un theme non utilise (ADMIN)")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        ThemeFormation t = trouver(id);
        if (sessions.existsByThemeId(id)) {
            throw ApiException.conflict("theme.inuse");
        }
        themes.delete(t);
        return ResponseEntity.noContent().build();
    }

    private ThemeFormation trouver(Long id) {
        return themes.findById(id).orElseThrow(ApiException::notFound);
    }

    private static void appliquer(ThemeRequest demande, ThemeFormation t) {
        t.setTheme(demande.theme().trim());
        t.setMotsCles(demande.motsCles() == null || demande.motsCles().isBlank() ? null : demande.motsCles().trim());
    }
}
