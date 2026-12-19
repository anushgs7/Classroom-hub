package edu.classroom.config;

import edu.classroom.model.Role;
import edu.classroom.model.User;
import edu.classroom.repo.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DemoDataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    public DemoDataSeeder(UserRepository users, PasswordEncoder encoder, @Value("${app.seed-demo}") boolean enabled) {
        this.users = users;
        this.encoder = encoder;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled || users.count() > 0)
            return;
        users.save(new User("lecturer", "Demo Lecturer", encoder.encode("lecturer123"), Role.LECTURER));
        users.save(new User("student", "Demo Student", encoder.encode("student123"), Role.STUDENT));
    }
}
