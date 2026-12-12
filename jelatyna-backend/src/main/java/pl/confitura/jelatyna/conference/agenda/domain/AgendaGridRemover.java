package pl.confitura.jelatyna.conference.agenda.domain;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import pl.confitura.jelatyna.conference.edition.domain.EditionDeleted;

/** Deletes a deleted Edition's agenda grid: its Days with their rooms and time slots, which hold no agenda entries. */
@RequiredArgsConstructor
class AgendaGridRemover {

    private final DayRepository dayRepository;
    private final RoomRepository roomRepository;
    private final TimeSlotsRepository timeSlotsRepository;

    @EventListener
    public void deleteTheAgendaGrid(EditionDeleted event) {
        for (Day day : dayRepository.findAllIn(event.edition())) {
            timeSlotsRepository.findByDay(day).forEach(slot -> timeSlotsRepository.deleteById(slot.getId()));
            roomRepository.findByDay(day).forEach(room -> roomRepository.deleteById(room.getId()));
            dayRepository.delete(day);
        }
    }
}
