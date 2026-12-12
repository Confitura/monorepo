package pl.confitura.jelatyna.conference.agenda.web;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import pl.confitura.jelatyna.conference.agenda.domain.*;

import java.util.List;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/rooms")
public class RoomController {

    private final RoomRepository roomRepository;
    private final DayRepository dayRepository;

    public RoomController(RoomRepository roomRepository, DayRepository dayRepository) {
        this.roomRepository = roomRepository;
        this.dayRepository = dayRepository;
    }

    @GetMapping
    public List<InlineRoom> getAllRooms() {
        return roomRepository.findAllInCurrentEdition().stream().map(InlineRoom::from).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<InlineRoom> getRoomById(@PathVariable String id) {
        Room room = roomRepository.findInCurrentEditionById(id);
        if (room == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(InlineRoom.from(room));
    }

    @PostMapping
    public ResponseEntity<InlineRoom> saveRoom(@RequestBody Room room) {
        Day day = dayRepository.findInCurrentEditionById(room.getDay().getId());
        if (day == null) {
            return ResponseEntity.notFound().build();
        }
        // Room ids are global: saving another Edition's room id would take that room over (ADR-0004).
        Room existing = roomRepository.findById(room.getId());
        if (existing != null && !existing.getDay().getEdition().isCurrent()) {
            return ResponseEntity.status(CONFLICT).build();
        }
        Room savedRoom = roomRepository.save(room.setDay(day));
        return ResponseEntity.status(CREATED).body(InlineRoom.from(savedRoom));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable String id) {
        if (roomRepository.findInCurrentEditionById(id) == null) {
            return ResponseEntity.notFound().build();
        }
        roomRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
