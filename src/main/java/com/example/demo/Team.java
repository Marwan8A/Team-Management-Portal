package com.example.demo;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import org.hibernate.annotations.DynamicUpdate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.HashMap;
import java.util.stream.Collectors;

@Entity
@DynamicUpdate
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;

    @Enumerated(EnumType.STRING)
    private Formation lineupFormation;

    @Column(length = 300)
    private String lineupAssignments;

    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Lineup> lineups = new ArrayList<>();

    @OneToMany(mappedBy = "team", cascade = CascadeType.REMOVE)
    private List<Fixture> fixtures = new ArrayList<>();

    @OneToMany(mappedBy = "team", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JsonManagedReference
    private List<SoccerPlayer> players = new ArrayList<>();

    public Team(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Team() {

    }





    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    void removeFromLineup(Long playerId) {
        lineups.forEach(lineup -> lineup.removePlayer(playerId));
        Map<String, Long> assignments = savedAssignments();
        if (assignments.values().removeIf(playerId::equals)) {
            setLineup(savedFormation(), assignments);
        }
    }

    List<Lineup> lineups() {
        return lineups;
    }

    public List<SoccerPlayer> getPlayers() {
        return players;
    }

    public void setPlayers(List<SoccerPlayer> players) {
        this.players = players;
    }

    Formation savedFormation() {
        return lineupFormation == null ? Formation.FOUR_THREE_THREE : lineupFormation;
    }

    Map<String, Long> savedAssignments() {
        Map<String, Long> assignments = new HashMap<>();
        if (lineupAssignments != null && !lineupAssignments.isEmpty()) {
            for (String entry : lineupAssignments.split(",")) {
                String[] parts = entry.split("=");
                assignments.put(parts[0], Long.valueOf(parts[1]));
            }
        }
        return assignments;
    }

    void setLineup(Formation formation, Map<String, Long> assignments) {
        lineupFormation = formation;
        lineupAssignments = assignments.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(","));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Team)) return false;
        Team team = (Team) o;
        return Objects.equals(id, team.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

}
