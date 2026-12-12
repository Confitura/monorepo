package pl.confitura.jelatyna.webpage.faq.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;
import pl.confitura.jelatyna.webpage.faq.domain.FaqCategory;
import pl.confitura.jelatyna.webpage.faq.domain.FaqCategoryRepository;
import pl.confitura.jelatyna.webpage.faq.domain.FaqEntry;
import pl.confitura.jelatyna.webpage.faq.domain.FaqEntryRepository;
import pl.confitura.jelatyna.webpage.page.web.PageController;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.admin;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.nonAdmins;

class FaqEntryControllerTest extends BaseIntegrationTest {

    @Autowired
    private FaqEntryRepository repository;

    @Autowired
    private FaqCategoryRepository categoryRepository;

    @Autowired
    private TransactionTemplate txTemplate;

    @Autowired
    private PageController pageController;

    private FaqEntry first;
    private FaqEntry second;
    private FaqEntry hidden;

    @BeforeEach
    public void setUp() {
        SecurityHelper.asAdmin();
        txTemplate.executeWithoutResult(status -> {
            repository.findAllOrdered().forEach(e -> repository.deleteById(e.getId()));
            categoryRepository.findAllByOrderByDisplayOrderAsc()
                    .forEach(c -> categoryRepository.deleteById(c.getId()));
        });

        txTemplate.executeWithoutResult(status -> {
            FaqCategory general = categoryRepository.save(
                    new FaqCategory().setName("General").setDisplayOrder(0).setPublished(true));
            first = repository.save(new FaqEntry()
                    .setCategory(general).setQuestion("First").setAnswer("A1")
                    .setDisplayOrder(0).setPublished(true));
            second = repository.save(new FaqEntry()
                    .setCategory(general).setQuestion("Second").setAnswer("A2")
                    .setDisplayOrder(1).setPublished(true));
            hidden = repository.save(new FaqEntry()
                    .setCategory(general).setQuestion("Hidden").setAnswer("A3")
                    .setDisplayOrder(2).setPublished(false));
        });
    }

    @Test
    void publicListReturnsOnlyPublishedEntriesInOrder() throws Exception {
        mockMvc.perform(get("/faq-entries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].question", is("First")))
                .andExpect(jsonPath("$[1].question", is("Second")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminListReturnsAllEntriesIncludingUnpublished() throws Exception {
        mockMvc.perform(get("/faq-entries/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void returnsEntryById() throws Exception {
        mockMvc.perform(get("/faq-entries/" + first.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question", is("First")))
                .andExpect(jsonPath("$.category", is("General")));
    }

    @Test
    void anUnpublishedEntryIsNotFoundButStaysInTheAdminsList() throws Exception {
        SecurityHelper.cleanSecurity();
        mockMvc.perform(get("/faq-entries/" + hidden.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/faq-entries/all").with(admin()))
                .andExpect(jsonPath("$[*].question", hasItem("Hidden")));
    }

    @Test
    void anEntryInAnUnpublishedCategoryIsNotFoundButStaysInTheAdminsList() throws Exception {
        categoryRepository.save(first.getCategory().setPublished(false));
        SecurityHelper.cleanSecurity();

        mockMvc.perform(get("/faq-entries/" + first.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/faq-entries/all").with(admin()))
                .andExpect(jsonPath("$[*].question", hasItem("First")));
    }

    @Test
    void returns404WhenEntryNotFound() throws Exception {
        mockMvc.perform(get("/faq-entries/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsEntry() throws Exception {
        String body = """
                {
                  "category":"Venue",
                  "question":"Where is it?",
                  "answer":"At the venue.",
                  "displayOrder":0,
                  "published":true
                }""";
        mockMvc.perform(post("/faq-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.question", is("Where is it?")))
                .andExpect(jsonPath("$.published", is(true)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updatesEntry() throws Exception {
        String body = """
                {
                  "question":"Updated question",
                  "published":false
                }""";
        mockMvc.perform(put("/faq-entries/" + first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question", is("Updated question")))
                .andExpect(jsonPath("$.published", is(false)))
                .andExpect(jsonPath("$.category", is("General")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deletesEntry() throws Exception {
        mockMvc.perform(delete("/faq-entries/" + first.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/faq-entries/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void importsEntriesFromLegacyFaqPage() throws Exception {
        // start from a clean slate and seed the legacy single-blob faq page
        SecurityHelper.asAdmin();
        txTemplate.executeWithoutResult(status ->
                repository.findAllOrdered().forEach(e -> repository.deleteById(e.getId())));
        txTemplate.executeWithoutResult(status -> pageController.createPage("faq",
                new PageController.PageContent("## Registration\n### How to sign up?\nBuy a ticket.\n### Cost?\nFree.\n## Venue\n### Where?\nWarsaw.\n")));

        mockMvc.perform(post("/faq-entries/import"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imported", is(3)));

        mockMvc.perform(get("/faq-entries/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].category", is("Registration")))
                .andExpect(jsonPath("$[0].question", is("How to sign up?")));

        // running again is a no-op (entries already exist)
        mockMvc.perform(post("/faq-entries/import"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void reusesExistingCategoryCaseInsensitivelyWhenCreating() throws Exception {
        // "general" (different casing) must reuse the existing "General" category, not create a new one.
        String body = """
                {
                  "category":"  general  ",
                  "question":"Casing?",
                  "answer":"Reused.",
                  "published":true
                }""";
        mockMvc.perform(post("/faq-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category", is("General")));

        mockMvc.perform(get("/faq-categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void reordersEntries() throws Exception {
        String body = "{\"ids\":[\"" + second.getId() + "\",\"" + first.getId() + "\"]}";
        mockMvc.perform(put("/faq-entries/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNoContent());

        // second now has displayOrder 0, so it sorts before first within the category
        mockMvc.perform(get("/faq-entries/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question", is("Second")))
                .andExpect(jsonPath("$[1].question", is("First")));
    }

    @Test
    void refusesEntryWritesAndReorderToNonAdmins() throws Exception {
        SecurityHelper.cleanSecurity();
        String body = "{\"question\":\"Changed\"}";
        for (RequestPostProcessor nonAdmin : nonAdmins()) {
            mockMvc.perform(post("/faq-entries").with(nonAdmin).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());
            // an unknown id: the admin check comes before the lookup
            mockMvc.perform(put("/faq-entries/does-not-exist").with(nonAdmin)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/faq-entries/order").with(nonAdmin)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[\"does-not-exist\"]}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/faq-entries/" + first.getId()).with(nonAdmin))
                    .andExpect(status().isForbidden());
        }
    }
}
