package com.example.demo;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Entity
public class Fixture {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Team team;

    @Column(nullable = false, length = 120)
    private String opponent;

    @Column(nullable = false)
    private LocalDateTime kickoff;

    @Column(nullable = false, length = 120)
    private String venue;

    private Long lineupId;
    private Integer teamGoals;
    private Integer opponentGoals;
    private String snapshotTeamName;
    private String snapshotLineupName;

    @Enumerated(EnumType.STRING)
    private Formation snapshotFormation;

    @OneToMany(mappedBy = "fixture", cascade = CascadeType.REMOVE)
    private List<AvailabilityLink> responseLinks = new ArrayList<>();

    @ElementCollection
    @MapKeyColumn(name = "player_id")
    @Enumerated(EnumType.STRING)
    @Column(name = "availability", nullable = false)
    private Map<Long, Availability> availability = new LinkedHashMap<>();

    @ElementCollection
    @MapKeyColumn(name = "slot_code")
    @Column(name = "player_name", length = 511)
    private Map<String, String> snapshotStarters = new LinkedHashMap<>();

    @ElementCollection
    @OrderColumn(name = "bench_order")
    @Column(name = "player_name", length = 770)
    private List<String> snapshotBench = new ArrayList<>();

    protected Fixture() {}

    Fixture(Team team, String opponent, LocalDateTime kickoff, String venue, Long lineupId) {
        this.team = team;
        schedule(opponent, kickoff, venue, lineupId);
    }

    public Long getId() { return id; }
    public String getOpponent() { return opponent; }
    public LocalDateTime getKickoff() { return kickoff; }
    public String getVenue() { return venue; }
    public Long getLineupId() { return lineupId; }
    public Integer getTeamGoals() { return teamGoals; }
    public Integer getOpponentGoals() { return opponentGoals; }
    public boolean isCompleted() { return teamGoals != null; }
    public boolean isAcceptingReplies() { return !isCompleted() && kickoff.isAfter(LocalDateTime.now()); }

    Team team() { return team; }

    void schedule(String opponent, LocalDateTime kickoff, String venue, Long lineupId) {
        this.opponent = opponent;
        this.kickoff = kickoff;
        this.venue = venue;
        this.lineupId = lineupId;
    }

    Availability availabilityFor(Long playerId) {
        return availability.getOrDefault(playerId, Availability.UNDECIDED);
    }

    void setPlayerAvailability(Long playerId, Availability status) {
        if (status == Availability.UNDECIDED) {
            availability.remove(playerId);
        } else {
            availability.put(playerId, status);
        }
    }

    void recordResult(int scored, int conceded, MatchLineup lineup) {
        if (!isCompleted()) {
            snapshotTeamName = team.getName();
            snapshotLineupName = lineup.name();
            snapshotFormation = lineup.formation();
            snapshotStarters.putAll(lineup.starters());
            snapshotBench.addAll(lineup.substitutes());
        }
        teamGoals = scored;
        opponentGoals = conceded;
    }

    String displayTeamName(Team team) {
        return isCompleted() ? snapshotTeamName : team.getName();
    }

    MatchLineup archivedLineup() {
        return new MatchLineup(snapshotLineupName, snapshotFormation, snapshotStarters, snapshotBench);
    }
}
