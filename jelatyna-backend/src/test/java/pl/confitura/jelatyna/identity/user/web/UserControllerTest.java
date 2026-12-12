package pl.confitura.jelatyna.identity.user.web;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;
import pl.confitura.jelatyna.platform.storage.ResourceConfigurationProperties;

class UserControllerTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResourceConfigurationProperties resources;

    @Test
    void aUserUploadsTheirProfilePicture() throws Exception {
        User speaker = userRepository.save(new User().setName("Speaker"));

        uploadProfilePicture(speaker, user(speaker))
                .andExpect(status().isOk())
                .andExpect(content().string(endsWith("/photos/" + speaker.getId() + ".png")));
    }

    @Test
    void refusesAProfilePictureForSomeoneElse() throws Exception {
        User speaker = userRepository.save(new User().setName("Speaker"));

        uploadProfilePicture(speaker, user("someone-else")).andExpect(status().isForbidden());
    }

    @Test
    void aNewProfilePictureWithAnotherExtensionReplacesTheOneBefore() throws Exception {
        User speaker = userRepository.save(new User().setName("Speaker"));
        uploadProfilePicture(speaker, user(speaker)).andExpect(status().isOk());

        uploadProfilePicture(speaker, user(speaker), "me.jpg").andExpect(status().isOk());

        photo(speaker, "png").andExpect(status().isNotFound());
        photo(speaker, "jpg").andExpect(status().isOk());
    }

    @Test
    void refusesAnSvgProfilePicture() throws Exception {
        User speaker = userRepository.save(new User().setName("Speaker"));

        assertThatThrownBy(() -> uploadProfilePicture(speaker, user(speaker), "me.svg"))
                .hasRootCauseInstanceOf(IllegalArgumentException.class);

        photo(speaker, "svg").andExpect(status().isNotFound());
    }

    private ResultActions uploadProfilePicture(User owner, RequestPostProcessor signedIn) throws Exception {
        return uploadProfilePicture(owner, signedIn, "me.png");
    }

    private ResultActions uploadProfilePicture(User owner, RequestPostProcessor signedIn, String fileName) throws Exception {
        MockMultipartFile photo = new MockMultipartFile("file", fileName, "image/png", new byte[]{1, 2, 3});
        return mockMvc.perform(multipart("/resources/" + owner.getId()).file(photo).with(signedIn));
    }

    private ResultActions photo(User owner, String extension) throws Exception {
        return mockMvc.perform(get(resources.path() + "/photos/" + owner.getId() + "." + extension));
    }
}
