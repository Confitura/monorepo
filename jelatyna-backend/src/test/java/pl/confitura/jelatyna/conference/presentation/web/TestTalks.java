package pl.confitura.jelatyna.conference.presentation.web;

import java.util.HashSet;
import java.util.Set;

import pl.confitura.jelatyna.conference.edition.domain.Edition;
import pl.confitura.jelatyna.conference.presentation.domain.Presentation;
import pl.confitura.jelatyna.identity.user.domain.User;

// A talk (or workshop) of the given speakers, ready to save.
class TestTalks {

    static Presentation of(Edition edition, boolean workshop, User... speakers) {
        return new Presentation()
                .setTitle("Talk")
                .setShortDescription("short")
                .setDescription("description")
                .setLevel("beginner")
                .setLanguage("Polish")
                .setWorkshop(workshop)
                .setSpeakers(new HashSet<>(Set.of(speakers)))
                .setEdition(edition);
    }
}
