package com.danny.oddstracker.controller;

import com.danny.oddstracker.service.EventService;
import com.danny.oddstracker.entity.Event;
import com.danny.oddstracker.client.OddsApiClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/events")
public class EventController {
    private final EventService eventService;
    private final OddsApiClient oddsApiClient;

    public EventController(EventService eventService,  OddsApiClient oddsApiClient) {
        this.eventService = eventService;
        this.oddsApiClient = oddsApiClient;
    }

    @PostMapping
    public Event create(@RequestBody Event event) {
        return eventService.createEvent(event);
    }

    @GetMapping
    public List<Event> upcoming(@RequestParam String sport) {
        return eventService.upcoming(sport);
    }

    @GetMapping("/{id}")
    public Event getById(@PathVariable Long id) {
        return eventService.getById(id);
    }

    @GetMapping("/raw")
    public Object raw(@RequestParam String sport) {
        return oddsApiClient.fetchOdds(sport);
    }
}
