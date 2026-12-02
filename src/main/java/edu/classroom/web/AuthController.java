package edu.classroom.web;

import edu.classroom.model.Role;
import edu.classroom.model.User;
import edu.classroom.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {
    private final UserService userService;
    public AuthController(UserService userService) { this.userService = userService; }

    @GetMapping("/")
    public String home(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_LECTURER"))
                ? "redirect:/lecturer" : "redirect:/student";
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/register")
    public String registerForm() { return "register"; }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String fullName, @RequestParam String password,
                           @RequestParam Role role, @RequestParam(required = false) String code,
                           Model model, RedirectAttributes ra) {
        try {
            User u = userService.register(username, fullName, password, role, code);
            ra.addFlashAttribute("success", "Account created for " + u.getFullName() + ". Please sign in.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            model.addAttribute("fullName", fullName);
            model.addAttribute("role", role);
            return "register";
        }
    }
}
