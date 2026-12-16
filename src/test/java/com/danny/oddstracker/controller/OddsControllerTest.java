package com.danny.oddstracker.controller;

import com.danny.oddstracker.client.dto.BestLine;
import com.danny.oddstracker.client.dto.EventBestOdds;
import com.danny.oddstracker.service.OddsQueryService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OddsController.class)
class OddsControllerTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean OddsQueryService service;

    @Test
    void unknownEvent_returns404() throws Exception {
        when(service.currentOdds(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        mockMvc.perform(get("/events/999/odds")).andExpect(status().isNotFound());
    }

    @Test
    void bestOdds_withNoParams_usesDefaultSportsAndMarket() throws Exception {
        when(service.bestOdds("americanfootball_nfl", "h2h")).thenReturn(List.of());

        mockMvc.perform(get("/odds/best")).
                andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());

        verify(service).bestOdds("americanfootball_nfl", "h2h");
    }

    @Test
    void bestOdds_returnsExpectedJsonShape() throws Exception {
        var line = new BestLine("Denver Broncos", null, 100.0, "BetUS");
        var game = new EventBestOdds(1L, "Las Vegas Raiders", "Denver Broncos",
                Instant.parse("2026-12-20T21:25:00Z"), List.of(line));

        when(service.bestOdds("americanfootball_nfl", "h2h")).thenReturn(List.of(game));

        mockMvc.perform(get("/odds/best"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value(1))
                .andExpect(jsonPath("$[0].best[0].outcome").value("Denver Broncos"))
                .andExpect(jsonPath("$[0].best[0].price").value(100.0))
                .andExpect(jsonPath("$[0].best[0].bookmaker").value("BetUS"));
    }
}
