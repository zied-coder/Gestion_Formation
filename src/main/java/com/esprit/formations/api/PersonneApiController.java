package com.esprit.formations.api;

import com.esprit.formations.api.dto.ApprenantDto;
import com.esprit.formations.api.dto.FormateurDto;
import com.esprit.formations.repository.ApprenantRepository;
import com.esprit.formations.repository.FormateurRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Donnees personnelles (CIN, email, date de naissance) : reservees a l'administrateur. */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "4. Apprenants et formateurs", description = "Consultation - ADMIN uniquement (donnees personnelles)")
public class PersonneApiController {

    private final ApprenantRepository apprenants;
    private final FormateurRepository formateurs;

    public PersonneApiController(ApprenantRepository apprenants, FormateurRepository formateurs) {
        this.apprenants = apprenants;
        this.formateurs = formateurs;
    }

    @GetMapping("/apprenants")
    @Operation(summary = "Liste des apprenants (ADMIN)")
    public List<ApprenantDto> apprenants() {
        return apprenants.findAll(Sort.by("nom", "prenom")).stream().map(ApprenantDto::from).toList();
    }

    @GetMapping("/apprenants/{id}")
    @Operation(summary = "Un apprenant (ADMIN)")
    public ApprenantDto apprenant(@PathVariable Long id) {
        return apprenants.findById(id).map(ApprenantDto::from).orElseThrow(ApiException::notFound);
    }

    @GetMapping("/formateurs")
    @Operation(summary = "Liste des formateurs (ADMIN)")
    public List<FormateurDto> formateurs() {
        return formateurs.findAll(Sort.by("nom", "prenom")).stream().map(FormateurDto::from).toList();
    }

    @GetMapping("/formateurs/{id}")
    @Operation(summary = "Un formateur (ADMIN)")
    public FormateurDto formateur(@PathVariable Long id) {
        return formateurs.findById(id).map(FormateurDto::from).orElseThrow(ApiException::notFound);
    }
}
