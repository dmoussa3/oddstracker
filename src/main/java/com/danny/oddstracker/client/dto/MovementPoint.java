package com.danny.oddstracker.client.dto;

import java.time.Instant;

public record MovementPoint(Double price, Double point, Instant fetchedAt) {}
