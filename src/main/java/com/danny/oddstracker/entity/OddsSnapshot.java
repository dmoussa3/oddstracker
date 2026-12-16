package com.danny.oddstracker.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.Instant;

@Data
@Entity
@Table(name = "odds_snapshots")
public class OddsSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "bookmaker_id")
    private Bookmaker bookmaker;

    @Column(nullable = false)
    private String market;

    private String outcomeName;
    private Double price;
    private Double point;

    @Column(nullable = false)
    private Instant fetchedAt;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;
}
