package pl.confitura.jelatyna.conference.registration.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

public interface ParticipationRepository extends Repository<ParticipationData, String> {
    ParticipationData save(ParticipationData participationData);

    @PreAuthorize("@security.isAdmin()")
    Collection<ParticipationData> findAll();

    ParticipationData findById(String id);

    @Query("FROM ParticipationData WHERE registrationDate IS NULL")
    Collection<ParticipationData> findAllUnregistered();

    @Query("FROM ParticipationData WHERE registrationDate IS NOT NULL")
    Collection<ParticipationData> findAllRegistered();

    Long count();


    @Query("SELECT count(p.id) FROM ParticipationData p WHERE p.registrationDate IS NOT NULL")
    Long countRegistered();

    @Query("SELECT count(p.id) FROM ParticipationData p WHERE p.arrivalDate IS NOT NULL")
    Long countArrived();

    // One conditional statement, so a ticket scanned twice at the same moment is checked in once.
    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("UPDATE ParticipationData p SET p.arrivalDate = :arrivalDate, p.registeredBy = :registeredBy"
            + " WHERE p.id = :id AND p.arrivalDate IS NULL")
    int markArrived(String id, LocalDateTime arrivalDate, String registeredBy);

    ParticipationData findByVoucher(Voucher voucher);


    @Query("SELECT u FROM ParticipationData u" +
            " WHERE u.ticketSendDate IS NULL")
    @PreAuthorize("@security.isAdmin()")
    List<ParticipationData> findUsersToSendTickets();

    @Query("SELECT u FROM ParticipationData u WHERE u.arrivalDate IS NOT NULL")
    @PreAuthorize("@security.isAdmin()")
    List<ParticipationData> findAllPresentOnConference();
}
