package pl.confitura.jelatyna.webpage.partner.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.support.TransactionTemplate;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;
import pl.confitura.jelatyna.webpage.partner.domain.Partner;
import pl.confitura.jelatyna.webpage.partner.domain.PartnerRepository;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.admin;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.user;

class PartnerControllerTest extends BaseIntegrationTest {

    @Autowired
    private PartnerRepository repository;

    @Autowired
    private TransactionTemplate txTemplate;

    private Partner gold;
    private Partner hidden;

    @BeforeEach
    public void setUp() {
        SecurityHelper.asAdmin();
        txTemplate.executeWithoutResult(status ->
                repository.findAll().forEach(p -> repository.deleteById(p.getId())));

        txTemplate.executeWithoutResult(status -> {
            Partner g = new Partner();
            g.setName("XTB");
            g.setType("gold");
            g.setWww("https://xtb.com");
            g.setDescription("A **gold** partner.");
            g.setOrientation("horizontal");
            g.setPublished(true);
            gold = repository.save(g);

            Partner h = new Partner();
            h.setName("Draft Co");
            h.setType("bronze");
            h.setPublished(false);
            hidden = repository.save(h);
        });
    }

    @Test
    void newPartnerGetsARandomUuidString() {
        assertThat(gold.getId()).hasSize(36);
        assertThat(UUID.fromString(gold.getId())).hasToString(gold.getId());
        assertThat(hidden.getId()).isNotEqualTo(gold.getId());
    }

    @Test
    void publicListReturnsOnlyPublishedPartners() throws Exception {
        mockMvc.perform(get("/partners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("XTB")))
                .andExpect(jsonPath("$[0].type", is("gold")))
                .andExpect(jsonPath("$[0].orientation", is("horizontal")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminListReturnsAllPartnersIncludingUnpublished() throws Exception {
        mockMvc.perform(get("/partners/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void returnsPartnerById() throws Exception {
        mockMvc.perform(get("/partners/" + gold.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("XTB")));
    }

    @Test
    void anUnpublishedPartnerIsNotFoundButStaysInTheAdminsList() throws Exception {
        SecurityHelper.cleanSecurity();
        mockMvc.perform(get("/partners/" + hidden.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/partners/all").with(admin()))
                .andExpect(jsonPath("$[*].name", hasItem("Draft Co")));
    }

    @Test
    void returns404WhenPartnerNotFound() throws Exception {
        mockMvc.perform(get("/partners/nope"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsPartner() throws Exception {
        String body = """
                {
                  "slug":"dpd",
                  "name":"DPD",
                  "type":"bronze",
                  "www":"https://dpd.com",
                  "description":"Delivery partner.",
                  "orientation":"box",
                  "published":true
                }""";
        mockMvc.perform(post("/partners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.slug", is("dpd")))
                .andExpect(jsonPath("$.name", is("DPD")))
                .andExpect(jsonPath("$.type", is("bronze")))
                .andExpect(jsonPath("$.published", is(true)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updatesPartner() throws Exception {
        String body = """
                {
                  "name":"XTB Group",
                  "published":false
                }""";
        mockMvc.perform(put("/partners/" + gold.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("XTB Group")))
                .andExpect(jsonPath("$.published", is(false)))
                .andExpect(jsonPath("$.type", is("gold")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deletesPartner() throws Exception {
        mockMvc.perform(delete("/partners/" + gold.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/partners/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void anAdminUploadsALogo() throws Exception {
        mockMvc.perform(multipart("/resources/partners/" + gold.getId()).file(logo()).with(admin()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/partners/" + gold.getId()))
                .andExpect(jsonPath("$.logo", endsWith("/photos/" + gold.getId() + ".png")));
    }

    @Test
    void refusesALogoFromNonAdmins() throws Exception {
        mockMvc.perform(multipart("/resources/partners/" + gold.getId()).file(logo()).with(user("not-an-admin")))
                .andExpect(status().isForbidden());
    }

    private static MockMultipartFile logo() {
        return new MockMultipartFile("file", "logo.png", "image/png", new byte[]{1, 2, 3});
    }
}
