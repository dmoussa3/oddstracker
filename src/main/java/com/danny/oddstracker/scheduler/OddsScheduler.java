package com.danny.oddstracker.scheduler;

import com.danny.oddstracker.service.IngestResult;
import com.danny.oddstracker.service.OddsIngestionService;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(name = "odds.scheduler.enabled", havingValue = "true")
public class OddsScheduler {
    private final OddsIngestionService ingestionService;
    private final List<String> sports;
    private final int minCredits;
    private volatile Integer lastKnownCredits;

    public OddsScheduler(OddsIngestionService ingestionService,
                         @Value("${odds.scheduler.sports}") List<String> sports,
                         @Value("${odds.scheduler.min-credits-remaining}") int minCredits) {
        this.ingestionService = ingestionService;
        this.sports = sports;
        this.minCredits = minCredits;
    }

    @Scheduled(fixedDelayString = "${odds.scheduler.interval}", initialDelayString = "${odds.scheduler.initial-delay}")
    public void run() {
        for(String sport: sports) {
            if (lastKnownCredits != null && lastKnownCredits < minCredits) {
                log.warn("Skipping ingest: {} credits left, below the floor of {}",  lastKnownCredits, minCredits);
                return;
            }
            try {
                IngestResult result = ingestionService.ingest(sport);
                lastKnownCredits = result.creditsRemaining();
                log.info("Ingested {}: {} new snapshots, {} credits remaining", sport, result.snapshotsInserted(), result.creditsRemaining());
            } catch (Exception e) {
                log.error("Ingest failed for {}", sport, e);
            }
        }
    }
}