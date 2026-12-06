package com.epam.homework.security;

import com.epam.homework.security.bruteforce.LoginAttemptService;
import com.epam.homework.security.user.AppUser;
import com.epam.homework.security.user.AppUserRepository;
import com.epam.homework.security.user.Permission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityApplicationTests {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired LoginAttemptService attempts;
    @Autowired com.epam.homework.security.bruteforce.LoginAttemptRepository attemptRepository;

    @BeforeEach
    void setUp() {
        users.deleteAll();
        attemptRepository.deleteAll();
        users.save(new AppUser("info@example.com", encoder.encode("info123"), Set.of(Permission.VIEW_INFO)));
        users.save(new AppUser("admin@example.com", encoder.encode("admin123"), Set.of(Permission.VIEW_ADMIN)));
        users.save(new AppUser("none@example.com", encoder.encode("none123"), Set.of()));
        for (String e : new String[]{"info@example.com", "admin@example.com", "none@example.com"}) {
            attempts.loginSucceeded(e);
        }
    }

    @Test
    void aboutIsPublic() throws Exception {
        mvc.perform(get("/about")).andExpect(status().isOk());
    }

    @Test
    void infoRequiresAuthentication() throws Exception {
        // API client -> 401 (HTTP Basic challenge), browser -> redirect to the custom login page
        mvc.perform(get("/info")).andExpect(status().isUnauthorized());
        mvc.perform(get("/info").accept(org.springframework.http.MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void infoReturnsStatsForViewInfoPermission() throws Exception {
        mvc.perform(get("/info").with(httpBasic("info@example.com", "info123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats").value("MVC application"));
    }

    @Test
    void permissionsAreEnforcedPerEndpoint() throws Exception {
        mvc.perform(get("/admin").with(httpBasic("info@example.com", "info123"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(httpBasic("admin@example.com", "admin123"))).andExpect(status().isOk());
        mvc.perform(get("/info").with(httpBasic("admin@example.com", "admin123"))).andExpect(status().isForbidden());
        mvc.perform(get("/info").with(httpBasic("none@example.com", "none123"))).andExpect(status().isForbidden());
    }

    @Test
    void passwordsAreStoredAsSaltedHashes() {
        users.save(new AppUser("a@example.com", encoder.encode("same"), Set.of()));
        users.save(new AppUser("b@example.com", encoder.encode("same"), Set.of()));
        String a = users.findByEmailIgnoreCase("a@example.com").orElseThrow().getPasswordHash();
        String b = users.findByEmailIgnoreCase("b@example.com").orElseThrow().getPasswordHash();
        assertThat(a).startsWith("$2").isNotEqualTo("same").isNotEqualTo(b);
    }

    @Test
    void customLoginPageIsServed() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sign in")));
    }

    @Test
    void formLoginAndLogout() throws Exception {
        mvc.perform(formLogin().user("email", "info@example.com").password("password", "info123"))
                .andExpect(authenticated().withUsername("info@example.com"))
                .andExpect(redirectedUrl("/"));
        mvc.perform(formLogin().user("email", "info@example.com").password("password", "bad"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void userIsBlockedAfterThreeFailuresAndListed() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(formLogin().user("email", "info@example.com").password("password", "bad"))
                    .andExpect(unauthenticated());
        }
        // correct password is rejected while blocked
        mvc.perform(formLogin().user("email", "info@example.com").password("password", "info123"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(get("/admin/blocked-users").with(httpBasic("admin@example.com", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("info@example.com"));
    }
}
