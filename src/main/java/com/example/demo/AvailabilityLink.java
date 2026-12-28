package com.example.demo;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"fixture_id", "player_id"}))
public class AvailabilityLink {
    @Id
    private UUID token;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fixture_id")
    private Fixture fixture;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Column(nullable = false)
    private boolean responded;

    protected AvailabilityLink() {}

    AvailabilityLink(Fixture fixture, Long playerId) {
        this.token = UUID.randomUUID();
        this.fixture = fixture;
        this.playerId = playerId;
    }

    public UUID getToken() { return token; }
    public Long getPlayerId() { return playerId; }
    public boolean isResponded() { return responded; }

    Fixture fixture() { return fixture; }

    void markResponded() {
        responded = true;
    }
}
