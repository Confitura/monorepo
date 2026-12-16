package pl.confitura.jelatyna.platform.web;

import java.time.Clock;
import java.time.Duration;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * How many times one client address may do something per hour. The address is the request's remote address,
 * which Tomcat resolves from the trusted proxy's headers.
 */
// shortcut: kept in memory, so a restart resets it and it holds for one instance only; move it to the
// database if the backend ever runs more than one.
public class ClientLimit {

    private final RateLimiter limiter;

    public ClientLimit(int permitsPerHour) {
        this.limiter = new RateLimiter(permitsPerHour, Duration.ofHours(1), Clock.systemUTC());
    }

    /** @return true if the request's client had a permit left, and takes it. */
    public boolean tryAcquire(HttpServletRequest request) {
        return limiter.tryAcquire(request.getRemoteAddr());
    }

    /** Takes a permit for the request's client, or answers 429 when it has none left. */
    public void requirePermit(HttpServletRequest request) {
        if (!tryAcquire(request)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
    }
}
