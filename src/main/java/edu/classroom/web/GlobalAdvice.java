package edu.classroom.web;

import edu.classroom.model.User;
import edu.classroom.repo.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes the logged-in user available to every template as ${me}. */
@ControllerAdvice
public class GlobalAdvice {
    private final UserRepository users;
    public GlobalAdvice(UserRepository users) { this.users = users; }

    @ModelAttribute("me")
    public User me(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) return null;
        return users.findByUsername(auth.getName()).orElse(null);
    }
}
