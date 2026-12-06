package com.epam.homework.security.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Creates three demo users with different permission sets when the table is empty. */
@Component
public class DemoUsersInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUsersInitializer.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    public DemoUsersInitializer(AppUserRepository users, PasswordEncoder encoder,
                                @Value("${app.security.seed-demo-users:false}") boolean enabled) {
        this.users = users;
        this.encoder = encoder;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled || users.count() > 0) {
            return;
        }
        users.save(new AppUser("info@example.com", encoder.encode("info123"), Set.of(Permission.VIEW_INFO)));
        users.save(new AppUser("admin@example.com", encoder.encode("admin123"), Set.of(Permission.VIEW_ADMIN)));
        users.save(new AppUser("super@example.com", encoder.encode("super123"),
                Set.of(Permission.VIEW_INFO, Permission.VIEW_ADMIN)));
        log.info("Created demo users: info@example.com, admin@example.com, super@example.com");
    }
}
