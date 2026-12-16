package com.danny.oddstracker.service;

import com.danny.oddstracker.client.*;
import com.danny.oddstracker.client.dto.OddsApiDto;
import com.danny.oddstracker.client.OddsApiClient;
import com.danny.oddstracker.entity.*;
import com.danny.oddstracker.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.time.Instant;
import java.util.Optional;

@Service
public class OddsIngestionService {
    private final OddsApiClient client;
    private final EventRepository eventRepo;
    private final BookmakerRepository bookmakerRepo;
    private final OddsSnapshotRepository snapshotRepo;

    public OddsIngestionService(
            OddsApiClient client,
            EventRepository eventRepo,
            BookmakerRepository bookmakerRepo,
            OddsSnapshotRepository snapshotRepo)
    {
        this.client = client;
        this.eventRepo = eventRepo;
        this.bookmakerRepo = bookmakerRepo;
        this.snapshotRepo = snapshotRepo;
    }

    @Transactional
    public IngestResult ingest(String sport) {
        Instant runTime = Instant.now();
        OddsApiClient.FetchResult fetched = client.fetchOdds(sport);
        int inserted = 0;

        for (OddsApiDto.Event eventDto : fetched.events()) {
            Event event = findOrCreateEvent(eventDto);

            for (OddsApiDto.Bookmaker bookmakerDto : eventDto.bookmakers()) {
                Bookmaker bookmaker = findOrCreateBookmaker(bookmakerDto);

                for (OddsApiDto.Market market : bookmakerDto.markets()) {
                    for (OddsApiDto.Outcome outcome : market.outcomes()) {
                        Optional<OddsSnapshot> latest = snapshotRepo
                                .findFirstByEventIdAndBookmakerIdAndMarketAndOutcomeNameOrderByFetchedAtDesc(
                                        event.getId(), bookmaker.getId(), market.key(), outcome.name());

                        boolean changed = latest.isEmpty()
                                || !Objects.equals(latest.get().getPoint(), outcome.point())
                                || !Objects.equals(latest.get().getPrice(), outcome.price());

                        if (changed) {
                            OddsSnapshot snap = new OddsSnapshot();
                            snap.setEvent(event);
                            snap.setBookmaker(bookmaker);
                            snap.setMarket(market.key());
                            snap.setOutcomeName(outcome.name());
                            snap.setPoint(outcome.point());
                            snap.setPrice(outcome.price());
                            snap.setFetchedAt(runTime);
                            snap.setLastSeenAt(runTime);
                            snapshotRepo.save(snap);
                            inserted++;
                        } else { latest.get().setLastSeenAt(runTime); }
                    }
                }
            }
        }
        return new IngestResult(inserted, fetched.creditsRemaining());
    }

    private Event findOrCreateEvent(OddsApiDto.Event dto) {
        return eventRepo.findByExternalId(dto.id()).orElseGet(() -> {
            Event e =  new Event();
            e.setExternalId(dto.id());
            e.setSport(dto.sportKey());
            e.setLeague(dto.sportTitle());
            e.setHomeTeam(dto.homeTeam());
            e.setAwayTeam(dto.awayTeam());
            e.setStartTime(dto.commenceTime());
            return eventRepo.save(e);
        });
    }

    private Bookmaker findOrCreateBookmaker(OddsApiDto.Bookmaker dto) {
        return bookmakerRepo.findByKey(dto.key()).orElseGet(() -> {
            Bookmaker b = new Bookmaker();
            b.setKey(dto.key());
            b.setTitle(dto.title());
            return bookmakerRepo.save(b);
        });
    }

    private OddsSnapshot toSnapshot(Event event, Bookmaker bookmaker, String market, OddsApiDto.Outcome outcome,  Instant fetchedAt) {
        OddsSnapshot s = new OddsSnapshot();
        s.setEvent(event);
        s.setBookmaker(bookmaker);
        s.setMarket(market);
        s.setOutcomeName(outcome.name());
        s.setPrice(outcome.price());
        s.setPoint(outcome.point());
        s.setFetchedAt(fetchedAt);
        return s;
    }

}
