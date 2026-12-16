package com.danny.oddstracker.client.dto;

import java.util.List;
import java.time.Instant;

public record EventBestOdds(Long eventId, String homeTeam, String awayTeam, Instant startTime, List<BestLine> best) {}
