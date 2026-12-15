package pl.confitura.jelatyna.conference.registration.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;
import pl.confitura.jelatyna.conference.registration.domain.ParticipationData;
import pl.confitura.jelatyna.conference.registration.domain.ParticipationRepository;
import pl.confitura.jelatyna.conference.registration.domain.Voucher;
import pl.confitura.jelatyna.conference.registration.domain.VoucherService;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.admin;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.nonAdmins;

class RegistrationControllerTest extends BaseIntegrationTest {

    @Autowired
    RegistrationController registrationController;

    @Autowired
    ParticipationRepository participationRepository;

    @Autowired
    VoucherService voucherService;

    @Autowired
    UserRepository userRepository;

    private User user;
    private Voucher validVoucher;

    @BeforeEach
    void setup() {
        SecurityHelper.asAdmin();
        this.user = userRepository.save(new User().setName("user1"));
        validVoucher = voucherService.generateVoucher("buyer");
        SecurityHelper.cleanSecurity();

    }


    @Test
    void user_is_able_to_create_participantion() throws Exception {
        //when user tries to register as participationData
        mockMvc.perform(
                post("/participants")
                        .content(voucherJson(validVoucher))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is2xxSuccessful());


        //then participationData is saved
        ParticipationData byVoucher = participationRepository.findByVoucher(validVoucher);
        assertThat(byVoucher).isNotNull();
    }

    @Test
    void participants_cannot_be_listed() throws Exception {
        mockMvc.perform(get("/participants").with(admin()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void a_participant_shows_the_voucher_without_its_admin_fields() {
        String participant = json(new Participant(new ParticipationData().setVoucher(validVoucher), SecurityHelper.ADMIN));

        assertThat(participant).contains(validVoucher.getId()).doesNotContain("originalBuyer", "createdBy");
    }

    private String voucherJson(Voucher voucher) {
        return "{\"voucher\":\"" + voucher.getId() + "\"}";
    }

    @Test
    void user_is_not_able_to_create_participation_without_voucher() throws Exception {
        mockMvc.perform(
                post("/participants")
                        .content("{}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

    }

    @Test
    void should_not_create_if_voucher_already_used() throws Exception {
        //given voucher is already used
        ParticipationData saved = participationRepository.save(new ParticipationData().setVoucher(validVoucher));

        //when user tries to use same voucher
        mockMvc.perform(
                post("/participants")
                        .content(voucherJson(validVoucher))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict());

        //then voucher is assaigned to old user
        ParticipationData byVoucher = participationRepository.findByVoucher(validVoucher);
        assertThat(byVoucher).isEqualTo(saved);
    }

    @Test
    void should_not_accept_invalid_token() throws Exception {
        //when user tries to register with invalid voucher
        mockMvc.perform(
                post("/participants")
                        .content("{\"voucher\" :  \"invalid\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is4xxClientError());

        //then participationData is not registered

    }

    @Test
    void admin_is_able_to_update_participation_data() throws Exception {
        //given user with participationData
        SecurityHelper.asAdmin();
        ParticipationData participationData = participationRepository.save(new ParticipationData().setVoucher(validVoucher));

        Voucher voucher = voucherService.generateVoucher("");
        SecurityHelper.cleanSecurity();

        //when user assigns token
        mockMvc.perform(
                put("/participants/" + participationData.getId())
                        .with(admin())
                        .content(voucherJson(voucher))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is2xxSuccessful());

        //then token is assigned to participationData
        ParticipationData found = participationRepository.findById(participationData.getId());
        assertThat(found.getVoucher()).isNotNull();
        assertThat(found.getVoucher().getId()).isEqualTo(voucher.getId());
    }

    @Test
    void user_cannot_assign_token_already_used() throws Exception {
        //given different user with participationData
        SecurityHelper.asAdmin();
        Voucher voucher = voucherService.generateVoucher("");
        ParticipationData otherParticipation = participationRepository.save(new ParticipationData().setVoucher(voucher));

        ParticipationData participationData = participationRepository.save(new ParticipationData().setVoucher(validVoucher));
        SecurityHelper.cleanSecurity();

        //when user assigns token
        mockMvc.perform(
                put("/participants/" + participationData.getId())
                        .with(admin())
                        .content(voucherJson(voucher))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict());

        //then token is assigned to participationData
        ParticipationData found = participationRepository.findById(participationData.getId());
        assertThat(found.getVoucher()).isNotEqualTo(voucher);
    }

    @Test
    void only_admin_can_update_participation_data() throws Exception {
        SecurityHelper.asAdmin();
        ParticipationData participationData = participationRepository.save(new ParticipationData().setVoucher(validVoucher));
        Voucher voucher = voucherService.generateVoucher("");
        SecurityHelper.cleanSecurity();

        for (RequestPostProcessor nonAdmin : nonAdmins()) {
            mockMvc.perform(
                    put("/participants/" + participationData.getId())
                            .with(nonAdmin)
                            .content(voucherJson(voucher))
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isForbidden());
        }

        ParticipationData found = participationRepository.findById(participationData.getId());
        assertThat(found.getVoucher().getId()).isEqualTo(validVoucher.getId());
    }
}
