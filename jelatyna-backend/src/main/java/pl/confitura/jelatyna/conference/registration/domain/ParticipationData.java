package pl.confitura.jelatyna.conference.registration.domain;

import static org.springframework.util.StringUtils.hasText;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.ToString;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import tools.jackson.databind.annotation.JsonSerialize;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import pl.confitura.jelatyna.platform.persistence.AuditedEntity;

@Entity
@Data
@EqualsAndHashCode(callSuper = false)
@ToString(onlyExplicitlyIncluded = true)
@Accessors(chain = true)
@Table(uniqueConstraints = {
        @UniqueConstraint(name = "unique_voucher", columnNames = {"voucher_id"})
})
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class ParticipationData extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "varchar(100)")
    @ToString.Include
    private String id;

    @OneToOne(optional = false)
    @ToString.Include
    @JsonSerialize(as = PublicVoucher.class)
    @Schema(implementation = PublicVoucher.class)
    private Voucher voucher;

    private String lastName;
    private String firstName;
    private String email;
    @ToString.Include
    private boolean privacyPolicyAccepted;

    private String gender;
    private String size;
    private String info;

    @ToString.Include
    private LocalDateTime arrivalDate;
    @ToString.Include
    private LocalDateTime registrationDate;
    @ToString.Include
    private String registeredBy;
    @ToString.Include
    private LocalDateTime ticketSendDate;
    @ToString.Include
    private LocalDateTime surveySendDate;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    // The User with its email (ignoring case and surrounding spaces) may take it; anyone may take one without an email.
    public boolean isClaimableBy(String userEmail) {
        return !hasText(email) || userEmail != null && email.trim().equalsIgnoreCase(userEmail.trim());
    }
}
