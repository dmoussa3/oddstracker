package com.danny.oddstracker.client;

import com.danny.oddstracker.client.dto.OddsApiDto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.ResponseEntity;

import java.util.List;

@Component
public class OddsApiClient {
    private final RestClient restClient;
    private final String apiKey;

    public OddsApiClient(@Value("${odds.api.base-url}") String baseUrl, @Value("${odds.api.key}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    public record FetchResult(List<OddsApiDto.Event> events, Integer creditsRemaining) {}

    public FetchResult fetchOdds(String sport) {
        ResponseEntity<List<OddsApiDto.Event>> response = restClient.get()
                .uri("/sports/{sport}/odds?regions=us&markets=h2h,spreads,totals&oddsFormat=american&apiKey={key}", sport, apiKey)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<List<OddsApiDto.Event>>() {});

        String remaining = response.getHeaders().getFirst("x-requests-remaining");
        Integer credits = remaining == null ? null : (int) Double.parseDouble(remaining.trim());

        return new  FetchResult(response.getBody(), credits);
    }
}
