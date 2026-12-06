package com.epam.homework.security.web;

import com.epam.homework.security.bruteforce.LoginAttemptService;
import com.epam.homework.security.bruteforce.LoginAttemptService.BlockedUser;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Controller
public class PageController {

    private final LoginAttemptService attempts;

    public PageController(LoginAttemptService attempts) {
        this.attempts = attempts;
    }

    @GetMapping("/")
    public String home(Principal principal, Model model) {
        model.addAttribute("username", principal.getName());
        return "home";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping(value = "/info", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, String> info() {
        return Map.of("stats", "MVC application");
    }

    @GetMapping(value = "/about", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, String> about() {
        return Map.of("about", "Security homework application");
    }

    @GetMapping(value = "/admin", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, String> admin() {
        return Map.of("admin", "Admin area");
    }

    @GetMapping(value = "/admin/blocked-users", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<BlockedUser> blockedUsers() {
        return attempts.blockedUsers();
    }
}
