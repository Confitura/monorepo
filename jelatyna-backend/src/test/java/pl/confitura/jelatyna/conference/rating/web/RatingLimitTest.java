package pl.confitura.jelatyna.conference.rating.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.ResultActions;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.conference.agenda.domain.Day;
import pl.confitura.jelatyna.conference.agenda.domain.DayRepository;
import pl.confitura.jelatyna.conference.edition.domain.EditionRepository;
import pl.confitura.jelatyna.conference.presentation.domain.Presentation;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;
import pl.confitura.jelatyna.platform.web.ClientLimit;

class RatingLimitTest extends BaseIntegrationTest {

    @Autowired
    ClientLimit ratingLimit;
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

    @Test
    void ratingFromAnAddressOverTheLimitIsRefused() throws Exception {
        useUpTheLimitOf("198.51.100.1");

        rate("reviewer-elsewhere", "198.51.100.2").andExpect(status().isCreated());
        rate("next-reviewer", "198.51.100.1").andExpect(status().isTooManyRequests());
    }

    @Test
    void changingARatingIsNotLimited() throws Exception {
        rate("first-reviewer", "198.51.100.3").andExpect(status().isCreated());
        useUpTheLimitOf("198.51.100.3");

        rate("first-reviewer", "198.51.100.3").andExpect(status().isCreated());
    }

    private void useUpTheLimitOf(String address) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(address);
        while (ratingLimit.tryAcquire(request)) {
        }
    }

    private ResultActions rate(String reviewerToken, String address) throws Exception {
        return mockMvc.perform(post("/presentations/" + presentation.getId() + "/ratings")
                .content(json(new RateRequest().setReviewerToken(reviewerToken).setValue(5)))
                .contentType(MediaType.APPLICATION_JSON)
                .remoteAddress(address));
    }
}
