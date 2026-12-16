package com.danny.oddstracker.repository;

import com.danny.oddstracker.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {
    Optional<Event> findByExternalId(String externalId);

    List<Event> findBySportAndStartTimeAfterOrderByStartTimeAsc(String sport, Instant after);
}
