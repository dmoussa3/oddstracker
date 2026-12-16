package com.danny.oddstracker.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

public class OddsApiDto {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Event(
            String id,
            @JsonProperty("sport_key") String sportKey,
            @JsonProperty("sport_title") String sportTitle,
            @JsonProperty("commence_time") Instant commenceTime,
            @JsonProperty("home_team") String homeTeam,
            @JsonProperty("away_team") String awayTeam,
            List<Bookmaker> bookmakers) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Bookmaker(String key, String title, List<Market> markets) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Market(String key, List<Outcome> outcomes) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Outcome(String name, Double price, Double point) {}
}
