package pl.confitura.jelatyna.identity.user.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One identity-provider account (a provider plus that provider's id) that signs in as exactly one {@link User}. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Login {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "varchar(100)")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(columnDefinition = "text")
    private String provider;

    // The provider's id for the person, decoded; "@" and the username for an X Login still waiting for its account id.
    @Column(columnDefinition = "text")
    private String externalId;

    @CreatedDate
    private Instant createdDate;

    public Login(User user, String provider, String externalId) {
        this.user = user;
        this.provider = provider;
        this.externalId = externalId;
    }

    /** Hands this Login to another User, e.g. the survivor of a merge. */
    public void moveTo(User user) {
        this.user = user;
    }
}
