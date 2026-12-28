package com.example.demo;

import jakarta.persistence.*;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Entity
public class Lineup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Team team;

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Formation formation;

    @ElementCollection
    @MapKeyColumn(name = "slot_code")
    @Column(name = "player_id", nullable = false)
    private Map<String, Long> starters = new LinkedHashMap<>();

    @ElementCollection
    @Column(name = "player_id", nullable = false)
    private Set<Long> bench = new LinkedHashSet<>();

    protected Lineup() {}

    Lineup(Team team, String name, Formation formation, Map<String, Long> starters, Set<Long> bench) {
        this.team = team;
        this.name = name;
        update(formation, starters, bench);
    }

    public Long getId() { return id; }
    public String getName() { return name; }

    Formation formation() { return formation; }
    Map<String, Long> starters() { return starters; }
    Set<Long> bench() { return bench; }

    void rename(String name) {
        this.name = name;
    }

    void update(Formation formation, Map<String, Long> starters, Set<Long> bench) {
        this.formation = formation;
        this.starters.clear();
        this.starters.putAll(starters);
        this.bench.clear();
        this.bench.addAll(bench);
    }

    void removePlayer(Long playerId) {
        starters.values().removeIf(playerId::equals);
        bench.remove(playerId);
    }
}
