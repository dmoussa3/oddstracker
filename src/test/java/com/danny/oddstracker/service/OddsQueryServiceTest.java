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

    private OddsSnapshot snap(Event e, String bookName, String market, String outcome, double price, Double point) {
        OddsSnapshot s = new OddsSnapshot();
        s.setEvent(e);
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

    // Tests highest payout using American odds system (+/-)
    @Test
    void highestPriceWins_includingNegativeOdds() {
        Event e = event(1L, KICKOFF);
        repoReturns("h2h", List.of(
                snap(e, "DraftKings", "h2h", "Denver Broncos", -110.0, null),
                snap(e, "BetUS", "h2h", "Denver Broncos", 100.0, null),
                snap(e, "FanDuel", "h2h", "Denver Broncos", -105.0, null),
                snap(e, "DraftKings", "h2h", "Las Vegas Raiders", -120.0, null),
                snap(e, "FanDuel", "h2h", "Las Vegas Raiders", -105.0, null)));

        List<EventBestOdds> result = service.bestOdds("americanfootball_nfl", "h2h");

        assertThat(result).hasSize(1);
        BestLine broncos = lineFor(result.get(0), "Denver Broncos");
        assertThat(broncos.price()).isEqualTo(100.0);
        assertThat(broncos.bookmaker()).isEqualTo("BetUS");
        BestLine raiders = lineFor(result.get(0), "Las Vegas Raiders");
        assertThat(raiders.price()).isEqualTo(-105.0);
        assertThat(raiders.bookmaker()).isEqualTo("FanDuel");
    }

    @Test
    void differentPoints_areSeparateLines() {
        Event e = event(1L, KICKOFF);
        repoReturns("spreads", List.of(
                snap(e,"DraftKings", "spreads", "Denver Broncos", -110.0, -5.5),
                snap(e,"BetUS", "spreads", "Denver Broncos", -110.0, -6.0)));

        List<EventBestOdds> result = service.bestOdds("americanfootball_nfl", "spreads");
        List<BestLine> broncos = result.get(0).best().stream()
                .filter(l -> l.outcome().equals("Denver Broncos")).toList();

        assertThat(broncos).hasSize(2);
        assertThat(broncos).extracting(BestLine::point).containsExactlyInAnyOrder(-5.5, -6.0);
    }

    // Tests sorting, instills later game first into repository, then ensures result places earlier game first
    @Test
    void games_comeBackSortedByStartTime() {
        Event later = event(2L, KICKOFF.plusSeconds(86_400));
        Event sooner = event(1L, KICKOFF);

        repoReturns("h2h", List.of(
                snap(later, "DraftKings", "h2h", "Denver Broncos", -110.0, null),
                snap(sooner, "DraftKings", "h2h", "Denver Broncos", -110.0, null)));

        List<EventBestOdds> result = service.bestOdds("americanfootball_nfl", "h2h");

        assertThat(result).extracting(EventBestOdds::eventId).containsExactlyInAnyOrder(1L, 2L);
    }

    // Guards against exceptions like when calling .get(0) when list is empty
    @Test
    void noRows_returnEmptyList() {
        repoReturns("h2h", List.of());
        assertThat(service.bestOdds("americanfootball_nfl", "h2h")).isEmpty();
    }
}
