package com.danny.oddstracker.controller;

import com.danny.oddstracker.client.dto.EventBestOdds;
import com.danny.oddstracker.client.dto.EventOddsResponse;
import com.danny.oddstracker.service.OddsQueryService;
import com.danny.oddstracker.client.dto.LineMovementResponse;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class OddsController {
    private final OddsQueryService queryService;

    public OddsController(OddsQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/events/{id}/odds")
    public EventOddsResponse currentOdds(@PathVariable Long id) {
        return queryService.currentOdds(id);
    }

    @GetMapping("/events/{id}/movement")
    public LineMovementResponse movement(@PathVariable Long id,
                                         @RequestParam String bookmaker,
                                         @RequestParam String market,
                                         @RequestParam String outcome) {
        return queryService.movement(id, bookmaker, market, outcome);
    }

    @GetMapping("/odds/best")
    public List<EventBestOdds> best(@RequestParam(defaultValue = "americanfootball_nfl") String sport,
                                    @RequestParam(defaultValue = "h2h") String market) {
        return queryService.bestOdds(sport, market);
    }
}
