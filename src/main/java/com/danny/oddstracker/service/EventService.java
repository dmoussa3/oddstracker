package com.danny.oddstracker.service;

import com.danny.oddstracker.entity.Event;
import com.danny.oddstracker.repository.EventRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.time.Instant;

@Service
public class EventService {
    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public Event createEvent(Event event) {
        return eventRepository.save(event);
    }

    public List<Event> upcoming(String sport) {
        return eventRepository.findBySportAndStartTimeAfterOrderByStartTimeAsc(sport, Instant.now());
    }

    public Event getById(Long id) {
        return eventRepository.findById(id).orElseThrow(() -> new RuntimeException("Event not found: " + id));
    }
}
