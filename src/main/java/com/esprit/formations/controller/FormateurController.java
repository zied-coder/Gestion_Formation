package com.esprit.formations.controller;

import com.esprit.formations.model.Formateur;
import com.esprit.formations.repository.FormateurRepository;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.service.PersonneRules;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/formateurs")
public class FormateurController {

    private final FormateurRepository formateurs;
    private final SessionFormationRepository sessions;
    private final PersonneRules rules;

    public FormateurController(FormateurRepository formateurs, SessionFormationRepository sessions, PersonneRules rules) {
        this.formateurs = formateurs;
        this.sessions = sessions;
        this.rules = rules;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("formateurs", formateurs.findAll(Sort.by("nom", "prenom")));
        return "formateurs/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        Formateur f = new Formateur();
        f.setDatePremiereFormation(LocalDate.now());
        model.addAttribute("formateur", f);
        return "formateurs/form";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return formateurs.findById(id).map(f -> {
            model.addAttribute("formateur", f);
            return "formateurs/form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "msg.notfound");
            return "redirect:/formateurs";
        });
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@Valid @ModelAttribute("formateur") Formateur formateur,
                              BindingResult result, RedirectAttributes ra) {
        rules.verifier(formateur, result);
        if (result.hasErrors()) {
            return "formateurs/form";
        }
        try {
            formateurs.save(formateur);
        } catch (DataIntegrityViolationException e) {
            result.reject("error.duplicate");
            return "formateurs/form";
        }
        ra.addFlashAttribute("success", "msg.saved");
        return "redirect:/formateurs";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        if (sessions.existsByFormateurId(id)) {
            ra.addFlashAttribute("error", "trainer.inuse");
        } else if (formateurs.existsById(id)) {
            formateurs.deleteById(id);
            ra.addFlashAttribute("success", "msg.deleted");
        }
        return "redirect:/formateurs";
    }
}
