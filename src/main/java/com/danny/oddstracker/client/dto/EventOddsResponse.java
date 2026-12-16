package com.danny.oddstracker.client.dto;

import com.danny.oddstracker.entity.OddsSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record EventOddsResponse(Long eventId, String homeTeam, String awayTeam, Instant startTime, Map<String, List<OddsLine>> markets) {}
