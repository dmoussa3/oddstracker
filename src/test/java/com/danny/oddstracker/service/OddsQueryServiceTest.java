package com.danny.oddstracker.service;

import com.danny.oddstracker.client.dto.BestLine;
import com.danny.oddstracker.client.dto.EventBestOdds;
import com.danny.oddstracker.entity.*;
import com.danny.oddstracker.repository.EventRepository;
import com.danny.oddstracker.repository.OddsSnapshotRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.InjectMocks;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OddsQueryServiceTest {
    @Mock EventRepository eventRepo;
    @Mock OddsSnapshotRepository snapshotRepo;

    @InjectMocks OddsQueryService service;

    private static final Instant KICKOFF = Instant.parse("2026-12-20T21:25:00.00Z");

    private Event event(long id, Instant start) {
        Event e = new Event();
        e.setId(id);
        e.setStartTime(start);
        e.setHomeTeam("Las Vegas Raiders");
        e.setAwayTeam("Denver Broncos");
        return e;
    }

    //key and title are the same name, so test passes regardless
    private Bookmaker book(String name) {
        Bookmaker b = new Bookmaker();
        b.setTitle(name);
        b.setKey(name);
        return b;
    }

    private OddsSnapshot snapshot(Event e, String bookName, String market, String outcome, double price, Double point) {
        OddsSnapshot s = new OddsSnapshot();
        s.setBookmaker(book(bookName));
        s.setMarket(market);
        s.setOutcomeName(outcome);
        s.setPrice(price);
        s.setPoint(point);
        return s;
    }

    private void repoReturns(String market, List<OddsSnapshot> rows) {
        when(snapshotRepo.findByCurrentMarket(eq("americanfootball_nfl"), eq(market), any(Instant.class)))
                .thenReturn(rows);
    }

    private BestLine lineFor(EventBestOdds game, String outcome) {
        return game.best().stream()
                .filter(l -> l.outcome().equals(outcome))
                .findFirst().orElseThrow();
    }


}
