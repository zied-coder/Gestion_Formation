package com.esprit.formations.controller;

import com.esprit.formations.repository.ApprenantRepository;
import com.esprit.formations.repository.InscriptionRepository;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.repository.ThemeFormationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
public class HomeController {

    private final ApprenantRepository apprenants;
    private final ThemeFormationRepository themes;
    private final SessionFormationRepository sessions;
    private final InscriptionRepository inscriptions;

    public HomeController(ApprenantRepository apprenants, ThemeFormationRepository themes,
                          SessionFormationRepository sessions, InscriptionRepository inscriptions) {
        this.apprenants = apprenants;
        this.themes = themes;
        this.sessions = sessions;
        this.inscriptions = inscriptions;
    }

    @GetMapping("/")
    public String accueil(Model model) {
        model.addAttribute("nbApprenants", apprenants.count());
        model.addAttribute("nbThemes", themes.count());
        model.addAttribute("nbSessions", sessions.count());
        model.addAttribute("nbInscriptions", inscriptions.count());
        model.addAttribute("prochaines",
                sessions.findTop5ByDateFinGreaterThanEqualOrderByDateDebutAsc(LocalDate.now()));
        return "index";
    }
}
