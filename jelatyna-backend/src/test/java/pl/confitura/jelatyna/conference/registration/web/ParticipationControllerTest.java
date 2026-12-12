package pl.confitura.jelatyna.conference.registration.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.admin;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.user;

import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;
import pl.confitura.jelatyna.conference.registration.domain.ParticipationData;
import pl.confitura.jelatyna.conference.registration.domain.ParticipationRepository;
import pl.confitura.jelatyna.conference.registration.domain.Voucher;
import pl.confitura.jelatyna.conference.registration.domain.VoucherService;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

class ParticipationControllerTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ParticipationRepository participationRepository;

    @Autowired
    private VoucherService voucherService;

    @Test
    void aUserTakesATicketAndTheirProfileShowsIt() throws Exception {
        User owner = userRepository.save(new User().setName("Owner"));
        ParticipationData ticket = ticket();

        assign(ticket, owner, owner)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(owner.getId()))
                .andExpect(jsonPath("$.participant").value(true))
                .andExpect(jsonPath("$.speaker").value(false))
                .andExpect(jsonPath("$.participationData.id").value(ticket.getId()));
        mockMvc.perform(get("/current-user").with(user(owner)))
                .andExpect(jsonPath("$.participationData.id").value(ticket.getId()));
    }

    @Test
    void aUsersTicketLeavesOutTheVouchersAdminFields() throws Exception {
        User owner = userRepository.save(new User().setName("Owner"));
        ParticipationData ticket = ticket();
        assign(ticket, owner, owner).andExpect(status().isOk());

        mockMvc.perform(get("/current-user").with(user(owner)))
                .andExpect(jsonPath("$.participationData.voucher.id").value(ticket.getVoucher().getId()))
                .andExpect(jsonPath("$.participationData.voucher", not(hasKey("originalBuyer"))))
                .andExpect(jsonPath("$.participationData.voucher", not(hasKey("comment"))))
                .andExpect(jsonPath("$.participationData.voucher", not(hasKey("allegro"))))
                .andExpect(jsonPath("$.participationData.voucher", not(hasKey("createdBy"))));
        mockMvc.perform(get("/vouchers").with(admin()))
                .andExpect(jsonPath("$[*].originalBuyer", hasItem("buyer@example.com")));
    }

    // The spec's PublicVoucher (@Schema) and the wire format (@JsonSerialize) are declared apart; this keeps them equal.
    @Test
    void aTicketsVoucherHasExactlyTheFieldsTheSpecDocuments() throws Exception {
        User owner = userRepository.save(new User().setName("Owner"));
        assign(ticket(), owner, owner).andExpect(status().isOk());

        Map<String, Object> voucher = JsonPath.read(body(get("/current-user").with(user(owner))), "$.participationData.voucher");
        Map<String, Object> documented = JsonPath.read(body(get("/v3/api-docs")), "$.components.schemas.PublicVoucher.properties");
        assertThat(voucher.keySet()).isEqualTo(documented.keySet());
    }

    @Test
    void nobodyElseGivesAUserATicket() throws Exception {
        User owner = userRepository.save(new User().setName("Owner"));
        User other = userRepository.save(new User().setName("Other"));

        assign(ticket(), owner, other).andExpect(status().isForbidden());
        mockMvc.perform(get("/current-user").with(user(owner)))
                .andExpect(jsonPath("$.participant").value(false));
    }

    private String body(RequestBuilder request) throws Exception {
        return mockMvc.perform(request).andReturn().getResponse().getContentAsString();
    }

    private ResultActions assign(ParticipationData ticket, User owner, User actor) throws Exception {
        return mockMvc.perform(post("/users/" + owner.getId() + "/participationData").with(user(actor))
                .contentType(APPLICATION_JSON).content("{\"id\":\"" + ticket.getId() + "\"}"));
    }

    private ParticipationData ticket() {
        // Only an admin issues vouchers.
        SecurityHelper.asAdmin();
        ParticipationData ticket = participationRepository.save(new ParticipationData()
                .setVoucher(voucherService.generateVoucher("buyer@example.com", Voucher.VoucherType.PARTICIPANT, "paid by transfer")));
        SecurityHelper.cleanSecurity();
        return ticket;
    }
}
