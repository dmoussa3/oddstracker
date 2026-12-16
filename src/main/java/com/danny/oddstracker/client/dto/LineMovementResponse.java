package com.danny.oddstracker.client.dto;

import java.util.List;

public record LineMovementResponse(Long eventId, String bookmaker, String market, String outcome, List<MovementPoint> history) {}
