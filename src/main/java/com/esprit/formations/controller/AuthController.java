package com.esprit.formations.controller;

import com.esprit.formations.dto.ForgotForm;
import com.esprit.formations.dto.RegisterForm;
import com.esprit.formations.dto.ResetForm;
import com.esprit.formations.model.AppUser;
import com.esprit.formations.model.Role;
import com.esprit.formations.repository.AppUserRepository;
import com.esprit.formations.service.PasswordResetService;
import com.esprit.formations.service.TurnstileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final TurnstileService turnstile;
    private final PasswordResetService resetService;

    public AuthController(AppUserRepository users, PasswordEncoder encoder,
                          TurnstileService turnstile, PasswordResetService resetService) {
        this.users = users;
        this.encoder = encoder;
        this.turnstile = turnstile;
        this.resetService = resetService;
    }

    private void captcha(Model model) {
        model.addAttribute("turnstileEnabled", turnstile.isEnabled());
        model.addAttribute("turnstileSiteKey", turnstile.getSiteKey());
    }

    // ---------- Connexion ----------
    @GetMapping("/login")
    public String login(Model model) {
        captcha(model);
        return "login";
    }

    // ---------- Inscription ----------
    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        captcha(model);
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerForm") RegisterForm form, BindingResult br,
                           @RequestParam(name = "cf-turnstile-response", required = false) String token,
                           HttpServletRequest request, Model model) {
        if (!br.hasFieldErrors("password") && !br.hasFieldErrors("confirmPassword")
                && !form.getPassword().equals(form.getConfirmPassword())) {
            br.rejectValue("confirmPassword", "error.password.mismatch");
        }
        if (!br.hasFieldErrors("username") && users.existsByUsernameIgnoreCase(form.getUsername())) {
            br.rejectValue("username", "error.username.duplicate");
        }
        if (!br.hasFieldErrors("email") && users.existsByEmailIgnoreCase(form.getEmail())) {
            br.rejectValue("email", "error.email.duplicate");
        }
        if (!turnstile.verify(token, request.getRemoteAddr())) {
            br.reject("error.captcha");
        }
        if (br.hasErrors()) {
            captcha(model);
            return "register";
        }
        AppUser u = new AppUser();
        u.setUsername(form.getUsername());
        u.setEmail(form.getEmail().toLowerCase());
        u.setPassword(encoder.encode(form.getPassword()));
        u.setRole(Role.USER);
        users.save(u);
        return "redirect:/login?registered";
    }

    // ---------- Mot de passe oublie ----------
    @GetMapping("/forgot-password")
    public String forgotForm(Model model) {
        model.addAttribute("forgotForm", new ForgotForm());
        captcha(model);
        return "forgot";
    }

    @PostMapping("/forgot-password")
    public String forgot(@Valid @ModelAttribute("forgotForm") ForgotForm form, BindingResult br,
                         @RequestParam(name = "cf-turnstile-response", required = false) String token,
                         HttpServletRequest request, Model model, RedirectAttributes ra) {
        if (!turnstile.verify(token, request.getRemoteAddr())) {
            br.reject("error.captcha");
        }
        if (br.hasErrors()) {
            captcha(model);
            return "forgot";
        }
        resetService.demander(form.getEmail());
        // Reponse identique que le compte existe ou non (pas d'enumeration d'utilisateurs)
        ra.addFlashAttribute("info", "auth.forgot.sent");
        return "redirect:/forgot-password";
    }

    // ---------- Nouveau mot de passe (via jeton) ----------
    @GetMapping("/reset-password")
    public String resetForm(@RequestParam(required = false) String token, Model model) {
        if (!resetService.estValide(token)) {
            model.addAttribute("invalidToken", true);
        }
        ResetForm f = new ResetForm();
        f.setToken(token);
        model.addAttribute("resetForm", f);
        return "reset";
    }

    @PostMapping("/reset-password")
    public String reset(@Valid @ModelAttribute("resetForm") ResetForm form, BindingResult br, Model model) {
        if (!br.hasFieldErrors("password") && !br.hasFieldErrors("confirmPassword")
                && !form.getPassword().equals(form.getConfirmPassword())) {
            br.rejectValue("confirmPassword", "error.password.mismatch");
        }
        if (br.hasErrors()) {
            return "reset";
        }
        if (!resetService.reinitialiser(form.getToken(), form.getPassword())) {
            model.addAttribute("invalidToken", true);
            return "reset";
        }
        return "redirect:/login?reset";
    }
}
