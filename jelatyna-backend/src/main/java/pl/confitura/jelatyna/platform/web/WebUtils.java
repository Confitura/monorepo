package pl.confitura.jelatyna.platform.web;

import jakarta.servlet.http.HttpServletRequest;

public class WebUtils {

    private HttpServletRequest request;

    public WebUtils(HttpServletRequest request) {
        this.request = request;
    }

    // Already resolved from the trusted proxy's forwarded headers (server.forward-headers-strategy).
    public String getClientIp() {
        return request.getRemoteAddr();
    }

}
