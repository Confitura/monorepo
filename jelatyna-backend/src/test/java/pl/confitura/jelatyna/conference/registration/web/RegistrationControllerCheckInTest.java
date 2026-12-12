package pl.confitura.jelatyna.conference.registration.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.conference.registration.domain.ParticipationData;
import pl.confitura.jelatyna.conference.registration.domain.ParticipationRepository;
import pl.confitura.jelatyna.conference.registration.domain.VoucherService;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.admin;

// Rolled back: other tests count who arrived.
@Transactional
class RegistrationControllerCheckInTest extends BaseIntegrationTest {

    @Autowired
    ParticipationRepository participationRepository;

    @Autowired
    VoucherService voucherService;

    @Test
    void a_second_check_in_of_the_same_ticket_is_a_conflict() throws Exception {
        SecurityHelper.asAdmin();
        ParticipationData ticket = participationRepository.save(
                new ParticipationData().setVoucher(voucherService.generateVoucher("")));
        SecurityHelper.cleanSecurity();

        mockMvc.perform(post("/participants/{id}/arrived", ticket.getId()).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrivalDate").isNotEmpty())
                .andExpect(jsonPath("$.registeredBy").value("ADMIN"));

        mockMvc.perform(post("/participants/{id}/arrived", ticket.getId()).with(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.arrivalDate").isNotEmpty());
    }

    @Test
    void checking_in_an_unknown_ticket_is_not_found() throws Exception {
        mockMvc.perform(post("/participants/{id}/arrived", "unknown").with(admin()))
                .andExpect(status().isNotFound());
    }
}
