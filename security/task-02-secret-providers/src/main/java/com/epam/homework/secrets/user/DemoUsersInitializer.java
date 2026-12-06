package com.epam.homework.secrets.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Demo users: alice and bob have STANDARD, guest has no permission. */
@Component
public class DemoUsersInitializer implements ApplicationRunner {

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    public DemoUsersInitializer(AppUserRepository users, PasswordEncoder encoder,
                                @Value("${app.seed-demo-users:false}") boolean enabled) {
        this.users = users;
        this.encoder = encoder;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled || users.count() > 0) {
            return;
        }
        users.save(new AppUser("alice@example.com", encoder.encode("alice123"), Set.of(Permission.STANDARD)));
        users.save(new AppUser("bob@example.com", encoder.encode("bob123"), Set.of(Permission.STANDARD)));
        users.save(new AppUser("guest@example.com", encoder.encode("guest123"), Set.of()));
    }
}
