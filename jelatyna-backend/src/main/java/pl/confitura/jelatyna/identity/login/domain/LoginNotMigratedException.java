package pl.confitura.jelatyna.identity.login.domain;

/** The sign-in matches no Login, but one still waiting for its account id may be this person's. */
public class LoginNotMigratedException extends RuntimeException {
}
