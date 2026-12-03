package com.esprit.formations.controller;

import com.esprit.formations.model.SessionFormation;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.repository.SessionSpecifications;
import com.esprit.formations.repository.ThemeFormationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
public class RechercheController {

    private final SessionFormationRepository sessions;
    private final ThemeFormationRepository themes;

    public RechercheController(SessionFormationRepository sessions, ThemeFormationRepository themes) {
        this.sessions = sessions;
        this.themes = themes;
    }

    @GetMapping("/recherche")
    public String recherche(@RequestParam(required = false) Long themeId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
                            @RequestParam(required = false) String lancer,
                            Model model) {
        model.addAttribute("themes", themes.findAll(Sort.by("theme")));
        model.addAttribute("themeId", themeId);
        model.addAttribute("du", du);
        model.addAttribute("au", au);

        if (lancer != null) {
            List<SessionFormation> resultats = sessions.findAll(
                    SessionSpecifications.criteres(themeId, du, au), Sort.by("dateDebut"));
            model.addAttribute("resultats", resultats);
        }
        return "recherche";
    }
}
