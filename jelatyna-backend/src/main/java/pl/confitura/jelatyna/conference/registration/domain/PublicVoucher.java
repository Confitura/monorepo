package pl.confitura.jelatyna.conference.registration.domain;

import java.time.LocalDateTime;

/** A Voucher as its holder sees it; the buyer, comment, Allegro sale and created/modified-by fields stay at the admin's GET /vouchers. */
public interface PublicVoucher {
    String getId();

    Voucher.VoucherType getType();

    LocalDateTime getTicketSendDate();

    boolean isEmailSent();
}
