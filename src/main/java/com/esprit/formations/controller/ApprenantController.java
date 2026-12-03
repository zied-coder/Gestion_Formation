package com.esprit.formations.controller;

import com.esprit.formations.model.Apprenant;
import com.esprit.formations.repository.ApprenantRepository;
import com.esprit.formations.repository.InscriptionRepository;
import com.esprit.formations.service.PersonneRules;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/apprenants")
public class ApprenantController {

    private final ApprenantRepository apprenants;
    private final InscriptionRepository inscriptions;
    private final PersonneRules rules;

    public ApprenantController(ApprenantRepository apprenants, InscriptionRepository inscriptions, PersonneRules rules) {
        this.apprenants = apprenants;
        this.inscriptions = inscriptions;
        this.rules = rules;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("apprenants", apprenants.findAll(Sort.by("nom", "prenom")));
        return "apprenants/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        Apprenant a = new Apprenant();
        a.setDatePremiereInscription(LocalDate.now());
        model.addAttribute("apprenant", a);
        return "apprenants/form";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return apprenants.findById(id).map(a -> {
            model.addAttribute("apprenant", a);
            return "apprenants/form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "msg.notfound");
            return "redirect:/apprenants";
        });
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@Valid @ModelAttribute("apprenant") Apprenant apprenant,
                              BindingResult result, RedirectAttributes ra) {
        rules.verifier(apprenant, result);
        if (result.hasErrors()) {
            return "apprenants/form";
        }
        try {
            apprenants.save(apprenant);
        } catch (DataIntegrityViolationException e) {
            result.reject("error.duplicate");
            return "apprenants/form";
        }
        ra.addFlashAttribute("success", "msg.saved");
        return "redirect:/apprenants";
    }

    @PostMapping("/{id}/supprimer")
    @Transactional
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        if (apprenants.existsById(id)) {
            inscriptions.deleteByApprenantId(id);
            apprenants.deleteById(id);
            ra.addFlashAttribute("success", "msg.deleted.cascade");
        }
        return "redirect:/apprenants";
    }
}
