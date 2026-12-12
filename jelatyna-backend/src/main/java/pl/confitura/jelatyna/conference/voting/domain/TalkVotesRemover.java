package pl.confitura.jelatyna.conference.voting.domain;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationDeleted;

/** Deletes a deleted talk's or workshop's votes, in the transaction that deletes it. */
@RequiredArgsConstructor
class TalkVotesRemover {

    private final VoteRepository voteRepository;

    @EventListener
    public void deleteTheVotes(PresentationDeleted event) {
        voteRepository.deleteByPresentationId(event.presentationId());
    }
}
