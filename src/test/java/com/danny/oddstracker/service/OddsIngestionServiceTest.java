package com.danny.oddstracker.service;

import com.danny.oddstracker.client.OddsApiClient;
import com.danny.oddstracker.client.dto.OddsApiDto;
import com.danny.oddstracker.entity.*;
import com.danny.oddstracker.repository.*;

import org.aspectj.lang.annotation.Before;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.InjectMocks;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OddsIngestionServiceTest {
    @Mock OddsApiClient client;
    @Mock EventRepository eventRepo;
    @Mock BookmakerRepository bookmakerRepo;
    @Mock OddsSnapshotRepository snapshotRepo;

    @InjectMocks OddsIngestionService service;

    private Event event;
    private Bookmaker bookmaker;

    @BeforeEach
    void setUp() {
        event = new Event();
        event.setId(1L);
        bookmaker = new Bookmaker();
        bookmaker.setId(10L);

        when(eventRepo.findByExternalId("ext-1")).thenReturn(Optional.of(event));
        when(bookmakerRepo.findByKey("draftkings")).thenReturn(Optional.of(bookmaker));
    }

    private void apiReturns(double price, Double point) {
        var outcome = new OddsApiDto.Outcome("Denver Broncos", price, point);
        var market = new OddsApiDto.Market("h2h", List.of(outcome));
        var book = new OddsApiDto.Bookmaker("draftkings", "Draftkings", List.of(market));
        var game = new OddsApiDto.Event("ext-1", "americanfootball_nfl", "NFL",
                Instant.parse("2026-12-20T21:25:00Z"), "Las Vegas Raiders",
                "Denver Broncos", List.of(book));

        when(client.fetchOdds("americanfootball_nfl"))
                .thenReturn(new OddsApiClient.FetchResult(List.of(game), 400));
    }

    private OddsSnapshot existingSnapshot(double price, Double point, Instant seen) {
        var s = new OddsSnapshot();
        s.setEvent(event);
        s.setBookmaker(bookmaker);
        s.setMarket("h2h");
        s.setOutcomeName("Denver Broncos");
        s.setPrice(price);
        s.setPoint(point);
        s.setFetchedAt(seen);
        s.setLastSeenAt(seen);
        return s;
    }

    private void latestRowIs(Optional<OddsSnapshot> row) {
        when(snapshotRepo.findFirstByEventIdAndBookmakerIdAndMarketAndOutcomeNameOrderByFetchedAtDesc(
                any(), any(), any(), any()))
        .thenReturn(row);
    }

    //No previous row, ingestion service has to save one
    @Test
    void newLine_insertsSnapshotWithBothTimestampsSet() {
        apiReturns(-287.0, null);
        latestRowIs(Optional.empty());

        IngestResult result = service.ingest("americanfootball_nfl");
        ArgumentCaptor<OddsSnapshot> saved = ArgumentCaptor.forClass(OddsSnapshot.class);

        verify(snapshotRepo).save(saved.capture());
        assertThat(saved.getValue().getMarket()).isEqualTo("h2h");
        assertThat(saved.getValue().getPrice()).isEqualTo(-287.0);
        assertThat(saved.getValue().getFetchedAt()).isNotNull();
        assertThat(saved.getValue().getLastSeenAt()).isEqualTo(saved.getValue().getFetchedAt());
        assertThat(result.snapshotsInserted()).isEqualTo(1);
        assertThat(result.creditsRemaining()).isEqualTo(400);
    }

    //Same idea as before, just with different price, same as if done with different point
    @Test
    void changedPrice_insertsNewRow() {
        apiReturns(-290.0, null);
        latestRowIs(Optional.of(existingSnapshot(-287.0, null, Instant.parse("2026-12-14T00:00:00Z"))));

        IngestResult result = service.ingest("americanfootball_nfl");

        verify(snapshotRepo).save(any(OddsSnapshot.class));
        assertThat(result.snapshotsInserted()).isEqualTo(1);
    }

    @Test
    void unchangedLine_onlyRefreshesLastSeenAt() {
        Instant earlier = Instant.parse("2026-12-14T00:00:00Z");
        OddsSnapshot existing =  existingSnapshot(-287.0, null, earlier);

        apiReturns(-287.0, null);
        latestRowIs(Optional.of(existing));

        IngestResult result = service.ingest("americanfootball_nfl");

        verify(snapshotRepo, never()).save(any());
        assertThat(result.snapshotsInserted()).isZero();
        assertThat(existing.getFetchedAt()).isEqualTo(earlier);
        assertThat(existing.getLastSeenAt()).isAfter(earlier); //Proves refresh happened
    }
}
