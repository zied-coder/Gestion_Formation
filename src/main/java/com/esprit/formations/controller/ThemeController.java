package com.esprit.formations.controller;

import com.esprit.formations.model.ThemeFormation;
import com.esprit.formations.repository.SessionFormationRepository;
import com.esprit.formations.repository.ThemeFormationRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/themes")
public class ThemeController {

    private final ThemeFormationRepository themes;
    private final SessionFormationRepository sessions;

    public ThemeController(ThemeFormationRepository themes, SessionFormationRepository sessions) {
        this.themes = themes;
        this.sessions = sessions;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("themes", themes.findAll(Sort.by("theme")));
        return "themes/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("themeFormation", new ThemeFormation());
        return "themes/form";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return themes.findById(id).map(t -> {
            model.addAttribute("themeFormation", t);
            return "themes/form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "msg.notfound");
            return "redirect:/themes";
        });
    }

    @PostMapping("/enregistrer")
    public String enregistrer(@Valid @ModelAttribute("themeFormation") ThemeFormation theme,
                              BindingResult result, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return "themes/form";
        }
        themes.save(theme);
        ra.addFlashAttribute("success", "msg.saved");
        return "redirect:/themes";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        if (sessions.existsByThemeId(id)) {
            ra.addFlashAttribute("error", "theme.inuse");
        } else if (themes.existsById(id)) {
            themes.deleteById(id);
            ra.addFlashAttribute("success", "msg.deleted");
        }
        return "redirect:/themes";
    }
}
