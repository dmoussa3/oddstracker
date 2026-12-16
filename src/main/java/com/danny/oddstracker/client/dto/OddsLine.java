package com.danny.oddstracker.client.dto;

import java.time.Instant;

public record OddsLine(String bookmaker, String market, String outcome, Double price, Double point, Instant updatedAt) {}
