package pl.confitura.jelatyna.identity.user.web;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

import tools.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import pl.confitura.jelatyna.identity.user.domain.TokenService;
import pl.confitura.jelatyna.platform.security.AuthenticationFilter;
import pl.confitura.jelatyna.platform.security.JelatynaPrincipal;
import pl.confitura.jelatyna.platform.security.SecurityConfiguration;
import pl.confitura.jelatyna.platform.web.JsonError;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

@Slf4j
@RequiredArgsConstructor
class JwtAuthenticationFilter extends AuthenticationFilter {

    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final ObjectMapper mapper;

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        try {
            doAuthorize(request);
            filterChain.doFilter(servletRequest, servletResponse);
        } catch (TokenRefused ex) {
            unauthorized((HttpServletResponse) servletResponse, ex.getMessage());
        } catch (ExpiredJwtException ex) {
            log.error("Error on parsing token", ex);
            unauthorized((HttpServletResponse) servletResponse, "Token Expired!");
        } catch (JwtException ex) {
            // A wrong signature (e.g. a token issued before the secret key was rotated) or no JWT at all.
            log.info("Rejected a token that does not verify ({})", ex.getClass().getSimpleName());
            unauthorized((HttpServletResponse) servletResponse, "Invalid token!");
        }
    }

    // Tokens live for months, so the User they name may have been deleted (or merged into
    // another) since, its roles changed and its sessions ended; loading it by primary key is the
    // one lookup per request, and its roles replace those the token carries.
    private void doAuthorize(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null) {
            var principal = tokenService.toUser(authorization.replaceFirst("Bearer ", ""));
            User user = userRepository.findById(principal.getId());
            if (user == null) {
                log.info("Rejected token of user {} that no longer exists", principal.getId());
                throw new TokenRefused("User no longer exists!");
            }
            if (user.refusesTokenIssuedAt(principal.getIssuedAt())) {
                log.info("Rejected token of user {} issued before its session cutoff", principal.getId());
                throw new TokenRefused("Session ended!");
            }
            principal.setAdmin(user.isAdmin()).setVolunteer(user.isVolunteer());
            var authenticationToken = new PreAuthenticatedAuthenticationToken(principal, "", getAuthorities(principal));
            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        }
    }

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        int status = HttpStatus.UNAUTHORIZED.value();
        response.setStatus(status);
        response.getWriter().write(mapper.writeValueAsString(new JsonError().setMessage(message).setStatus(status)));
    }

    private List<GrantedAuthority> getAuthorities(JelatynaPrincipal principal) {
        if (principal.isAdmin()) {
            return Collections.singletonList(new SimpleGrantedAuthority(SecurityConfiguration.ADMIN));
        } else {
            return Collections.emptyList();
        }
    }

    private static class TokenRefused extends RuntimeException {
        TokenRefused(String message) {
            super(message);
        }
    }
}