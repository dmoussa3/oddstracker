package com.danny.oddstracker.repository;

import com.danny.oddstracker.entity.OddsSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OddsSnapshotRepository extends JpaRepository<OddsSnapshot, Long> {
    List<OddsSnapshot> findByEventIdOrderByFetchedAtAsc(Long eventId);

    Optional<OddsSnapshot> findFirstByEventIdAndBookmakerIdAndMarketAndOutcomeNameOrderByFetchedAtDesc(Long eventId, Long bookmakerId, String market, String outcomeName);

    @Query("""
            SELECT s FROM OddsSnapshot s
            JOIN FETCH s.bookmaker
            WHERE s.event.id = :eventId
              AND s.fetchedAt = (
                  SELECT MAX(s2.fetchedAt) FROM OddsSnapshot s2
                  WHERE s2.event.id = s.event.id
                    AND s2.bookmaker.id = s.bookmaker.id
                    AND s2.market = s.market
                    AND s2.outcomeName = s.outcomeName)
              AND s.lastSeenAt = (
                  SELECT MAX(s3.lastSeenAt) FROM OddsSnapshot s3
                  WHERE s3.event.id = s.event.id)
            """)
    List<OddsSnapshot> findCurrentByEventId(@Param("eventId")Long eventId);

    List<OddsSnapshot> findByEventIdAndBookmakerKeyAndMarketAndOutcomeNameOrderByFetchedAtAsc(Long eventId, String bookmakerKey, String market, String outcomeName);

    @Query("""
           SELECT s from OddsSnapshot s
           JOIN FETCH s.bookmaker
           JOIN FETCH s.event e
           WHERE e.sport = :sport
             AND e.startTime > :now
             AND s.market = :market
             AND s.fetchedAt = (
                 SELECT MAX(s2.fetchedAt) FROM OddsSnapshot s2
                 WHERE s2.event.id = s.event.id
                   AND s2.bookmaker.id = s.bookmaker.id
                   AND s2.market = s.market
                   AND s2.outcomeName = s.outcomeName)
             AND s.lastSeenAt = (
                  SELECT MAX(s3.lastSeenAt) FROM OddsSnapshot s3
                  WHERE s3.event.id = s.event.id)
           """)
    List<OddsSnapshot> findByCurrentMarket(@Param("sport") String sport, @Param("market") String market, @Param("now") Instant now);
}
