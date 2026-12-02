package edu.classroom.service;

import edu.classroom.model.Role;
import edu.classroom.model.User;
import edu.classroom.repo.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String lecturerCode;

    public UserService(UserRepository users, PasswordEncoder encoder, @Value("${app.lecturer-code}") String lecturerCode) {
        this.users = users; this.encoder = encoder; this.lecturerCode = lecturerCode;
    }

    public User current(Authentication auth) {
        return users.findByUsername(auth.getName()).orElseThrow();
    }

    public User register(String username, String fullName, String password, Role role, String code) {
        username = username == null ? "" : username.trim().toLowerCase();
        fullName = fullName == null ? "" : fullName.trim();
        if (!username.matches("[a-z0-9_.-]{3,30}"))
            throw new IllegalArgumentException("Username must be 3-30 characters: letters, digits, . _ -");
        if (fullName.isEmpty() || fullName.length() > 80) throw new IllegalArgumentException("Please enter your full name.");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
        if (users.existsByUsername(username)) throw new IllegalArgumentException("That username is already taken.");
        if (role == Role.LECTURER && !lecturerCode.equals(code))
            throw new IllegalArgumentException("Invalid lecturer access code.");
        return users.save(new User(username, fullName, encoder.encode(password), role));
    }
}
