package com.example.demo;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class LineupService {
    private final SoccerTeamRepository repository;
    private final SoccerTeamService teams;
    private final EntityManager entityManager;

    public LineupService(SoccerTeamRepository repository, SoccerTeamService teams, EntityManager entityManager) {
        this.repository = repository;
        this.teams = teams;
        this.entityManager = entityManager;
    }

    List<Lineup> list(Team team) {
        return team.lineups().isEmpty()
                ? List.of(new Lineup(team, "Starting XI", team.savedFormation(), team.savedAssignments(), Set.of()))
                : team.lineups();
    }

    Lineup find(Team team, Long lineupId) {
        List<Lineup> lineups = list(team);
        if (lineupId == null) {
            return lineups.getFirst();
        }
        return lineups.stream().filter(lineup -> lineupId.equals(lineup.getId())).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lineup not found for this team."));
    }

    @Transactional
    public Long save(Integer teamId, Long lineupId, Formation formation, Map<String, Long> starters, Set<Long> bench) {
        Team team = editableTeam(teamId);
        Lineup lineup = materialize(team, lineupId);
        Set<Long> roster = new HashSet<>(repository.findRosterIds(teamId));
        if (!roster.containsAll(starters.values()) || !roster.containsAll(bench)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The roster changed. Select players from the current roster.");
        }
        lineup.update(formation, starters, bench);
        return lineup.getId();
    }

    @Transactional
    public Long manage(Integer teamId, Long lineupId, String action, String name) {
        Team team = editableTeam(teamId);
        name = validateName(name);
        Lineup current = materialize(team, lineupId);
        if (action.equals("rename")) {
            current.rename(name);
            return current.getId();
        }
        if (action.equals("duplicate")) {
            return add(team, new Lineup(team, name, current.formation(), current.starters(), current.bench())).getId();
        }
        return add(team, new Lineup(team, name, Formation.FOUR_THREE_THREE, Map.of(), Set.of())).getId();
    }

    private Team editableTeam(Integer id) {
        Team team = teams.lockForLineupChanges(id);
        teams.requireEditable(team);
        return team;
    }

    private Lineup materialize(Team team, Long lineupId) {
        Lineup lineup = find(team, lineupId);
        return lineup.getId() == null ? add(team, lineup) : lineup;
    }

    private Lineup add(Team team, Lineup lineup) {
        team.lineups().add(lineup);
        entityManager.persist(lineup);
        return lineup;
    }

    private String validateName(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a lineup name of 1 to 80 characters.");
        }
        return name.strip();
    }
}
