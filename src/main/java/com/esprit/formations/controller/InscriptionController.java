package com.esprit.formations.controller;

import com.esprit.formations.model.Apprenant;
import com.esprit.formations.model.Inscription;
import com.esprit.formations.model.SessionFormation;
import com.esprit.formations.repository.ApprenantRepository;
import com.esprit.formations.repository.InscriptionRepository;
import com.esprit.formations.repository.SessionFormationRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/inscriptions")
public class InscriptionController {

    private final InscriptionRepository inscriptions;
    private final ApprenantRepository apprenants;
    private final SessionFormationRepository sessions;

    public InscriptionController(InscriptionRepository inscriptions, ApprenantRepository apprenants,
                                 SessionFormationRepository sessions) {
        this.inscriptions = inscriptions;
        this.apprenants = apprenants;
        this.sessions = sessions;
    }

    private void remplirListes(Model model) {
        model.addAttribute("apprenants", apprenants.findAll(Sort.by("nom", "prenom")));
        model.addAttribute("sessions", sessions.findAll(Sort.by(Sort.Direction.DESC, "dateDebut")));
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("inscriptions", inscriptions.findAll(Sort.by(Sort.Direction.DESC, "dateInscription")));
        return "inscriptions/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        Inscription i = new Inscription();
        i.setDateInscription(LocalDate.now());
        i.setApprenant(new Apprenant());
        i.setSession(new SessionFormation());
        model.addAttribute("inscription", i);
        remplirListes(model);
        return "inscriptions/form";
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@Valid @ModelAttribute("inscription") Inscription inscription,
                              BindingResult result, Model model, RedirectAttributes ra) {
        boolean apprenantOk = inscription.getApprenant() != null && inscription.getApprenant().getId() != null;
        boolean sessionOk = inscription.getSession() != null && inscription.getSession().getId() != null;
        if (!apprenantOk) {
            result.rejectValue("apprenant", "error.learner.required");
        }
        if (!sessionOk) {
            result.rejectValue("session", "error.session.required");
        }
        if (apprenantOk && sessionOk && inscriptions.existsByApprenantIdAndSessionId(
                inscription.getApprenant().getId(), inscription.getSession().getId())) {
            result.rejectValue("session", "error.enroll.duplicate");
        }
        if (result.hasErrors()) {
            remplirListes(model);
            return "inscriptions/form";
        }
        inscriptions.save(inscription);
        ra.addFlashAttribute("success", "msg.saved");
        return "redirect:/inscriptions";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        if (inscriptions.existsById(id)) {
            inscriptions.deleteById(id);
            ra.addFlashAttribute("success", "msg.deleted");
        }
        return "redirect:/inscriptions";
    }
}
