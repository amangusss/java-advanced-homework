package com.epam.homework.secrets;

import com.epam.homework.secrets.secret.SecretRepository;
import com.epam.homework.secrets.user.AppUser;
import com.epam.homework.secrets.user.AppUserRepository;
import com.epam.homework.secrets.user.Permission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecretProvidersTests {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired SecretRepository secrets;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        secrets.deleteAll();
        users.deleteAll();
        users.save(new AppUser("alice@example.com", encoder.encode("alice123"), Set.of(Permission.STANDARD)));
        users.save(new AppUser("bob@example.com", encoder.encode("bob123"), Set.of(Permission.STANDARD)));
        users.save(new AppUser("guest@example.com", encoder.encode("guest123"), Set.of()));
    }

    @Test
    void anonymousAndUsersWithoutStandardAreRejected() throws Exception {
        mvc.perform(get("/")).andExpect(status().isUnauthorized());
        mvc.perform(get("/").with(httpBasic("guest@example.com", "guest123"))).andExpect(status().isForbidden());
    }

    @Test
    void secretCanBeReadExactlyOnce() throws Exception {
        String body = mvc.perform(post("/secrets").param("text", "top <b>secret</b>").with(csrf())
                        .with(httpBasic("alice@example.com", "alice123")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("/secrets/([A-Za-z0-9_-]{43})").matcher(body);
        assertThat(m.find()).isTrue();
        String token = m.group(1);

        // opening the link does not consume the secret
        mvc.perform(get("/secrets/" + token).with(httpBasic("bob@example.com", "bob123")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Reveal")));
        assertThat(secrets.count()).isEqualTo(1);

        // first reveal shows it (HTML-escaped) and removes it
        mvc.perform(post("/secrets/" + token + "/reveal").with(csrf()).with(httpBasic("bob@example.com", "bob123")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("top &lt;b&gt;secret&lt;/b&gt;")));
        assertThat(secrets.count()).isZero();

        // second attempt: gone
        mvc.perform(post("/secrets/" + token + "/reveal").with(csrf()).with(httpBasic("bob@example.com", "bob123")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("already been read")));
        mvc.perform(get("/secrets/" + token).with(httpBasic("bob@example.com", "bob123")))
                .andExpect(content().string(containsString("Secret not found")));
    }

    @Test
    void guestCannotReadSecret() throws Exception {
        mvc.perform(post("/secrets/anything/reveal").with(csrf()).with(httpBasic("guest@example.com", "guest123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void blankSecretIsRejected() throws Exception {
        mvc.perform(post("/secrets").param("text", "  ").with(csrf()).with(httpBasic("alice@example.com", "alice123")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Secret must be")));
        assertThat(secrets.count()).isZero();
    }
}
