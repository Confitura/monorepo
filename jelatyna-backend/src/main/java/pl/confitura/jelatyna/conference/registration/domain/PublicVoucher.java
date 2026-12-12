package pl.confitura.jelatyna.conference.registration.domain;

import java.time.LocalDateTime;

/** A Voucher as its holder sees it; every other field is admin-only (GET /vouchers). */
public interface PublicVoucher {
    String getId();

    Voucher.VoucherType getType();

    LocalDateTime getTicketSendDate();

    boolean isEmailSent();
}
