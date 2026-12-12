package pl.confitura.jelatyna.identity.user.web;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.admin;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.user.domain.TokenService;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

class JwtAuthenticationFilterTest extends BaseIntegrationTest {

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.jwt.secret-key}")
    private String jwtSecretKey;

    @Test
    void acceptsTheTokenOfAnExistingUser() throws Exception {
        User user = userRepository.save(new User().setName("Still Here"));

        mockMvc.perform(post("/tokens/refresh-token")
                        .header(AUTHORIZATION, "Bearer " + tokenService.asToken(user)))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsTheTokenOfADeletedUser() throws Exception {
        User user = userRepository.save(new User().setName("Gone"));
        String token = tokenService.asToken(user);
        jdbcTemplate.update("DELETE FROM users WHERE id = ?", user.getId());

        mockMvc.perform(post("/tokens/refresh-token")
                        .header(AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenIssuedBeforeTheUsersSessionCutoffIsRefusedAndOneIssuedAfterItWorks() throws Exception {
        Instant cutoff = Instant.now().minus(Duration.ofHours(1));
        User user = userRepository.save(new User().setName("Signed out").setSessionCutoff(cutoff));
        String issuedBefore = Jwts.builder().claim("isAdmin", false).claim("isVolunteer", false)
                .id(user.getId()).issuedAt(Date.from(cutoff.minusSeconds(1)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecretKey)))
                .compact();

        mockMvc.perform(post("/tokens/refresh-token").header(AUTHORIZATION, "Bearer " + issuedBefore))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/tokens/refresh-token").header(AUTHORIZATION, "Bearer " + tokenService.asToken(user)))
                .andExpect(status().isOk());
    }

    // Tokens live for months, so the roles they carry may be outdated by the next request.
    @Test
    void anAdminWhoseFlagIsClearedLosesAdminAccessWithTheSameToken() throws Exception {
        User user = userRepository.save(new User().setName("Former Admin").setAdmin(true));
        String bearer = "Bearer " + tokenService.asToken(user);
        mockMvc.perform(get("/faq-categories").header(AUTHORIZATION, bearer))
                .andExpect(status().isOk());

        mockMvc.perform(post("/users/{id}/admin/false", user.getId()).with(admin()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/faq-categories").header(AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
    }

    @Test
    void aVolunteerWhoseFlagIsClearedLosesVolunteerAccessWithTheSameToken() throws Exception {
        User user = userRepository.save(new User().setName("Former Volunteer").setVolunteer(true));
        String bearer = "Bearer " + tokenService.asToken(user);
        // No such participant, so a volunteer gets past the role check to a 404 and changes nothing.
        mockMvc.perform(post("/participants/{id}/arrived", "nobody").header(AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/users/{id}/volunteer/false", user.getId()).with(admin()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/participants/{id}/arrived", "nobody").header(AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
    }
}
