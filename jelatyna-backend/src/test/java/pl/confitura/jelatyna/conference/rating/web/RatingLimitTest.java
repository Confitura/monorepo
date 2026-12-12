package pl.confitura.jelatyna.conference.rating.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.conference.agenda.domain.Day;
import pl.confitura.jelatyna.conference.agenda.domain.DayRepository;
import pl.confitura.jelatyna.conference.edition.domain.EditionRepository;
import pl.confitura.jelatyna.conference.presentation.domain.Presentation;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;

@TestPropertySource(properties = "rating.ratings-per-client-per-hour=2")
// Its own context; closing it after the class frees its connections on the shared container.
@DirtiesContext
class RatingLimitTest extends BaseIntegrationTest {

    @Autowired
    PresentationRepository presentationRepository;
    @Autowired
    DayRepository dayRepository;
    @Autowired
    EditionRepository editionRepository;

    private Presentation presentation;

    @BeforeEach
    void createPresentation() {
        SecurityHelper.asAdmin();
        // A past-dated agenda day opens the global rating window.
        dayRepository.save(new Day().setId("rate-limit-test-day")
                .setDate(LocalDate.now().minusDays(1)).setLabel("Day").setDisplayOrder(1).setEdition(editionRepository.findCurrent()));
        presentation = presentationRepository.save(new Presentation()
                .setTitle("Talk")
                .setShortDescription("short")
                .setDescription("description")
                .setLevel("easy")
                .setLanguage("pl")
                .setEdition(editionRepository.findCurrent()));
        SecurityHelper.cleanSecurity();
    }

    @AfterEach
    void cleanUpDay() {
        SecurityHelper.asAdmin();
        dayRepository.delete(dayRepository.findInCurrentEditionById("rate-limit-test-day"));
        SecurityHelper.cleanSecurity();
    }

    // Each test rates from its own address, so the limit used up by one doesn't refuse the next.
    @Test
    void ratingMoreThanTheLimitFromOneAddressIsRefused() throws Exception {
        rate("first-reviewer", "198.51.100.1").andExpect(status().isCreated());
        rate("second-reviewer", "198.51.100.1").andExpect(status().isCreated());
        rate("reviewer-elsewhere", "198.51.100.2").andExpect(status().isCreated());

        rate("third-reviewer", "198.51.100.1").andExpect(status().isTooManyRequests());
    }

    @Test
    void changingARatingIsNotLimited() throws Exception {
        rate("first-reviewer", "198.51.100.3").andExpect(status().isCreated());
        rate("second-reviewer", "198.51.100.3").andExpect(status().isCreated());

        rate("first-reviewer", "198.51.100.3").andExpect(status().isCreated());
    }

    private ResultActions rate(String reviewerToken, String address) throws Exception {
        return mockMvc.perform(post("/presentations/" + presentation.getId() + "/ratings")
                .content(json(new RateRequest().setReviewerToken(reviewerToken).setValue(5)))
                .contentType(MediaType.APPLICATION_JSON)
                .with(request -> {
                    request.setRemoteAddr(address);
                    return request;
                }));
    }
}
