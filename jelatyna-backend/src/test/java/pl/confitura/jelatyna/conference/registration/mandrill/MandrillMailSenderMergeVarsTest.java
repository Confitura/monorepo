package pl.confitura.jelatyna.conference.registration.mandrill;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.microtripit.mandrillapp.lutung.MandrillApi;
import pl.confitura.jelatyna.conference.registration.domain.MessageInfo;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static pl.confitura.jelatyna.conference.registration.domain.MailSender.MailType.TICKET;

@ExtendWith(MockitoExtension.class)
class MandrillMailSenderMergeVarsTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    MandrillApi api;

    @Test
    void escapesMergeVariablesForTheHtmlTemplate() throws Exception {
        MessageInfo info = new MessageInfo()
                .setEmail("ada@example.com")
                .setToken("f7c1-participation-id")
                .setName("Zażółć & <b>\"Gęślą\"</b> O'Jaźń");

        new MandrillMailSender(api, new MailConfigurationProperties()).send(TICKET, info);

        verify(api.templates()).render(eq("registration-ticket"), any(), eq(Map.of(
                "token", "f7c1-participation-id",
                "name", "Zażółć &amp; &lt;b&gt;&quot;Gęślą&quot;&lt;/b&gt; O&#39;Jaźń")));
    }
}
