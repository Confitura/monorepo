package pl.confitura.jelatyna.identity.login.providers.twitter;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "twitter")
public class TwitterConfigurationProperties {
    private String apiKey;
    private String apiSecret;
    private String callback;
    /**
     * X sign-ins one client address may start per hour. A person needs one or two; high because everyone on the
     * venue's Wi-Fi shares one address.
     */
    private int signInsPerClientPerHour = 100;

}
