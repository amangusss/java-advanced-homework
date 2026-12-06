package com.epam.homework.secrets.secret;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.security.Principal;

@Controller
public class SecretController {

    static final int MAX_LENGTH = 5000;

    private final SecretService service;

    public SecretController(SecretService service) {
        this.service = service;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String form() {
        return "form";
    }

    @PostMapping("/secrets")
    public String create(@RequestParam String text, Principal principal, Model model, HttpServletRequest request) {
        if (text.isBlank() || text.length() > MAX_LENGTH) {
            model.addAttribute("error", "Secret must be 1-" + MAX_LENGTH + " characters");
            return "form";
        }
        String token = service.create(text, principal.getName());
        String link = ServletUriComponentsBuilder.fromContextPath(request).path("/secrets/{token}").build(token).toString();
        model.addAttribute("link", link);
        return "created";
    }

    /** GET only shows a confirmation page, so link previews / prefetchers cannot burn the secret. */
    @GetMapping("/secrets/{token}")
    public String confirm(@PathVariable String token, Model model) {
        model.addAttribute("token", token);
        return service.exists(token) ? "confirm" : "gone";
    }

    @PostMapping("/secrets/{token}/reveal")
    public String reveal(@PathVariable String token, Model model) {
        return service.consume(token).map(text -> {
            model.addAttribute("secret", text);
            return "reveal";
        }).orElse("gone");
    }
}
