package pl.confitura.jelatyna.conference.registration.domain;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;

import static org.assertj.core.api.Assertions.assertThat;

// Rolled back: other tests count who arrived.
@Transactional
class ParticipationRepositoryTest extends BaseIntegrationTest {

    @Autowired
    ParticipationRepository participationRepository;

    @Autowired
    VoucherService voucherService;

    @Test
    void a_ticket_is_marked_arrived_only_once() {
        SecurityHelper.asAdmin();
        ParticipationData ticket = participationRepository.save(
                new ParticipationData().setVoucher(voucherService.generateVoucher("")));
        LocalDateTime firstScan = LocalDateTime.of(2027, 6, 18, 8, 30);

        assertThat(participationRepository.markArrived(ticket.getId(), firstScan, "volunteer-1")).isEqualTo(1);
        assertThat(participationRepository.markArrived(ticket.getId(), firstScan.plusSeconds(1), "volunteer-2")).isZero();

        ParticipationData found = participationRepository.findById(ticket.getId());
        assertThat(found.getArrivalDate()).isEqualTo(firstScan);
        assertThat(found.getRegisteredBy()).isEqualTo("volunteer-1");
    }
}
