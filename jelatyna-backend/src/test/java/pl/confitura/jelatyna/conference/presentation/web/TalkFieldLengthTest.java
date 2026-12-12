package pl.confitura.jelatyna.conference.presentation.web;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.confitura.jelatyna.identity.user.web.SecurityHelper.user;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.conference.edition.domain.EditionRepository;
import pl.confitura.jelatyna.conference.presentation.domain.Presentation;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

// Every speaker write endpoint for talks and workshops caps the length of each text field
// and the number of tags, and answers 400 above a cap.
@Transactional
class TalkFieldLengthTest extends BaseIntegrationTest {

    private static final Map<String, Integer> LIMITS = Map.of(
            "title", 255, "shortDescription", 5000, "description", 20000, "level", 255, "language", 255);

    @Autowired
    private PresentationRepository presentationRepository;

    @Autowired
    private EditionRepository editionRepository;

    @Autowired
    private UserRepository userRepository;

    private User speaker;

    enum Endpoint {
        ADD_TALK, EDIT_TALK, ADD_WORKSHOP, EDIT_WORKSHOP;

        boolean workshop() {
            return this == ADD_WORKSHOP || this == EDIT_WORKSHOP;
        }
    }

    @BeforeEach
    void speaker() {
        speaker = userRepository.save(new User().setName("Speaker"));
    }

    @ParameterizedTest
    @EnumSource
    void fieldsAtTheirLimitsAreAccepted(Endpoint endpoint) throws Exception {
        Map<String, Object> fields = new HashMap<>();
        LIMITS.forEach((field, limit) -> fields.put(field, "x".repeat(limit)));

        send(endpoint, fields).andExpect(status().isOk());
    }

    @ParameterizedTest
    @MethodSource("everyFieldOnEveryEndpoint")
    void aFieldOverItsLimitIsRefused(Endpoint endpoint, String field) throws Exception {
        send(endpoint, Map.of(field, "x".repeat(LIMITS.get(field) + 1))).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource
    void moreThanTwentyTagsAreRefused(Endpoint endpoint) throws Exception {
        send(endpoint, Map.of("tags", Collections.nCopies(21, "java"))).andExpect(status().isBadRequest());
    }

    static Stream<Arguments> everyFieldOnEveryEndpoint() {
        return Arrays.stream(Endpoint.values())
                .flatMap(endpoint -> LIMITS.keySet().stream().map(field -> Arguments.of(endpoint, field)));
    }

    private ResultActions send(Endpoint endpoint, Map<String, Object> overrides) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("title", "Talk", "shortDescription", "short",
                "description", "long", "level", "beginner", "language", "Polish", "tags", List.of()));
        if (endpoint.workshop()) {
            body.putAll(Map.of("isFree", true, "expectedPrice", 0.0, "durationInMinutes", 180, "maxGroupSize", 20));
        }
        body.putAll(overrides);
        String path = "/users/" + speaker.getId() + (endpoint.workshop() ? "/workshops" : "/presentations");
        if (endpoint == Endpoint.EDIT_TALK || endpoint == Endpoint.EDIT_WORKSHOP) {
            path += "/" + talk(endpoint.workshop()).getId();
        }
        return mockMvc.perform(post(path).with(user(speaker)).contentType(APPLICATION_JSON).content(json(body)));
    }

    private Presentation talk(boolean workshop) {
        return presentationRepository.save(new Presentation()
                .setTitle("Talk")
                .setShortDescription("short")
                .setDescription("description")
                .setLevel("beginner")
                .setLanguage("Polish")
                .setWorkshop(workshop)
                .setSpeakers(new HashSet<>(Set.of(speaker)))
                .setEdition(editionRepository.findCurrent()));
    }
}
