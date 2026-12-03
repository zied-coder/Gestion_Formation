package com.esprit.formations.controller;

import com.esprit.formations.model.Formateur;
import com.esprit.formations.model.SessionFormation;
import com.esprit.formations.model.ThemeFormation;
import com.esprit.formations.repository.FormateurRepository;
import com.esprit.formations.repository.InscriptionRepository;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.repository.ThemeFormationRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/sessions")
public class SessionController {

    private final SessionFormationRepository sessions;
    private final ThemeFormationRepository themes;
    private final FormateurRepository formateurs;
    private final InscriptionRepository inscriptions;

    public SessionController(SessionFormationRepository sessions, ThemeFormationRepository themes,
                             FormateurRepository formateurs, InscriptionRepository inscriptions) {
        this.sessions = sessions;
        this.themes = themes;
        this.formateurs = formateurs;
        this.inscriptions = inscriptions;
    }

    private void remplirListes(Model model) {
        model.addAttribute("themes", themes.findAll(Sort.by("theme")));
        model.addAttribute("formateurs", formateurs.findAll(Sort.by("nom", "prenom")));
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("sessions", sessions.findAll(Sort.by(Sort.Direction.DESC, "dateDebut")));
        return "sessions/liste";
    }

    @GetMapping("/voir/{id}")
    public String voir(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return sessions.findById(id).map(s -> {
            model.addAttribute("sessionFormation", s);
            return "sessions/detail";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "msg.notfound");
            return "redirect:/sessions";
        });
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        SessionFormation s = new SessionFormation();
        s.setTheme(new ThemeFormation());
        s.setFormateur(new Formateur());
        model.addAttribute("sessionFormation", s);
        remplirListes(model);
        return "sessions/form";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return sessions.findById(id).map(s -> {
            if (s.getFormateur() == null) {
                s.setFormateur(new Formateur());
            }
            model.addAttribute("sessionFormation", s);
            remplirListes(model);
            return "sessions/form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "msg.notfound");
            return "redirect:/sessions";
        });
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@Valid @ModelAttribute("sessionFormation") SessionFormation session,
                              BindingResult result, Model model, RedirectAttributes ra) {
        if (session.getTheme() == null || session.getTheme().getId() == null) {
            result.rejectValue("theme", "error.theme.required");
        }
        if (session.getDateDebut() != null && session.getDateFin() != null
                && session.getDateFin().isBefore(session.getDateDebut())) {
            result.rejectValue("dateFin", "error.date.order");
        }
        if (!result.hasFieldErrors("dateFin") && session.getDateDebut() != null && session.getDateFin() != null
                && java.time.temporal.ChronoUnit.DAYS.between(session.getDateDebut(), session.getDateFin()) > 365) {
            result.rejectValue("dateFin", "error.session.duration");
        }
        if (session.getFormateur() != null && session.getFormateur().getId() == null) {
            session.setFormateur(null);
        }
        if (result.hasErrors()) {
            if (session.getFormateur() == null) {
                session.setFormateur(new Formateur());
            }
            remplirListes(model);
            return "sessions/form";
        }
        sessions.save(session);
        ra.addFlashAttribute("success", "msg.saved");
        return "redirect:/sessions";
    }

    @PostMapping("/{id}/supprimer")
    @Transactional
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        if (sessions.existsById(id)) {
            inscriptions.deleteBySessionId(id);
            sessions.deleteById(id);
            ra.addFlashAttribute("success", "msg.deleted.cascade");
        }
        return "redirect:/sessions";
    }
}
