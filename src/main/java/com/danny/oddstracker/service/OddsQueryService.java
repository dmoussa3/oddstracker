package com.danny.oddstracker.service;

import com.danny.oddstracker.client.dto.OddsLine;
import com.danny.oddstracker.client.dto.EventOddsResponse;
import com.danny.oddstracker.client.dto.MovementPoint;
import com.danny.oddstracker.client.dto.LineMovementResponse;
import com.danny.oddstracker.client.dto.BestLine;
import com.danny.oddstracker.client.dto.EventBestOdds;
import com.danny.oddstracker.entity.Event;
import com.danny.oddstracker.entity.OddsSnapshot;
import com.danny.oddstracker.repository.EventRepository;
import com.danny.oddstracker.repository.OddsSnapshotRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;
import java.time.Instant;

@Service
public class OddsQueryService {
    private final OddsSnapshotRepository snapshotRepo;
    private final EventRepository eventRepo;

    public OddsQueryService(OddsSnapshotRepository snapshotRepo, EventRepository eventRepo) {
        this.snapshotRepo = snapshotRepo;
        this.eventRepo = eventRepo;
    }

    @Transactional(readOnly = true)
    public EventOddsResponse currentOdds(Long eventId) {
        Event event = eventRepo.findById(eventId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found: " + eventId));

        List<OddsLine> lines = snapshotRepo.findCurrentByEventId(eventId).stream()
                .map(s -> new OddsLine(
                        s.getBookmaker().getTitle(),
                        s.getMarket(),
                        s.getOutcomeName(),
                        s.getPrice(),
                        s.getPoint(),
                        s.getFetchedAt()))
                .toList();

        Map<String, List<OddsLine>> byMarket = lines.stream()
                .collect(Collectors.groupingBy(OddsLine::market, TreeMap:: new, Collectors.toList()));

        return new EventOddsResponse(event.getId(), event.getHomeTeam(), event.getAwayTeam(), event.getStartTime(), byMarket);
    }

    @Transactional(readOnly = true)
    public LineMovementResponse movement(Long eventId, String bookmaker, String market, String outcome) {
        List<OddsSnapshot> snapshots = snapshotRepo.findByEventIdAndBookmakerKeyAndMarketAndOutcomeNameOrderByFetchedAtAsc(eventId, bookmaker, market, outcome);

        if (snapshots.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No history for that event, bookmaker, market, and outcome");
        }

        List<MovementPoint> history = snapshots.stream().map(s -> new MovementPoint(s.getPrice(), s.getPoint(), s.getFetchedAt())).toList();

        return new LineMovementResponse(eventId, snapshots.get(0).getBookmaker().getTitle(), market, outcome, history);
    }

    @Transactional(readOnly = true)
    public List<EventBestOdds> bestOdds(String sport, String market) {
        List<OddsSnapshot> current = snapshotRepo.findByCurrentMarket(sport, market, Instant.now());

        return current.stream()
                .collect(Collectors.groupingBy(s -> s.getEvent().getId()))
                .values().stream()
                .map(this::toEventBestOdds)
                .sorted(Comparator.comparing(EventBestOdds::startTime))
                .toList();

    }

    private EventBestOdds toEventBestOdds(List<OddsSnapshot> snapshots) {
        Event event = snapshots.get(0).getEvent();

        Map<String, OddsSnapshot> bestByLine = new LinkedHashMap<>();
        for  (OddsSnapshot s : snapshots) {
            String key = s.getOutcomeName() + "|" + s.getPoint();
            bestByLine.merge(key, s, (a,b) -> b.getPrice() > a.getPrice() ? b : a);
        }

        List<BestLine> best = bestByLine.values().stream()
                .map(s -> new BestLine(s.getOutcomeName(), s.getPoint(), s.getPrice(), s.getBookmaker().getTitle()))
                .toList();

        return new EventBestOdds(event.getId(), event.getHomeTeam(), event.getAwayTeam(), event.getStartTime(), best);
    }
}
