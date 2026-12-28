package com.example.demo;

import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class SoccerTeamService {
    private static final String UNASSIGNED = "Unspecified";
    private final SoccerTeamRepository teams;
    private final SoccerPlayerRepository players;

    public SoccerTeamService(SoccerTeamRepository teams, SoccerPlayerRepository players) {
        this.teams = teams;
        this.players = players;
    }

    public List<Team> getAllTeams() {
        return teams.findAll();
    }

    public Team getTeamById(Integer id) {
        return teams.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found."));
    }

    public void insertTeam(Team team) {
        team.setName(validateName(team.getName()));
        teams.save(team);
    }

    @Transactional
    public void saveFormation(Integer teamId, Formation formation, Map<String, Long> assignments) {
        Team team = getTeamById(teamId);
        requireEditable(team);
        team.setLineup(formation, assignments);
    }

    @Transactional
    public void removeTeam(Integer id) {
        Team team = getTeamById(id);
        requireEditable(team);
        Team unassigned = getUnspecifiedTeam();
        players.findByTeamId(id).forEach(player -> player.setTeam(unassigned));
        teams.delete(team);
    }

    @Transactional
    public void updateTeam(Integer id, Team changes) {
        Team team = getTeamById(id);
        requireEditable(team);
        if (changes.getName() != null) {
            team.setName(validateName(changes.getName()));
        }
    }

    private String validateName(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a team name of 1 to 255 characters.");
        }
        if (UNASSIGNED.equalsIgnoreCase(name.strip())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That team name is reserved.");
        }
        return name.strip();
    }

    void requireEditable(Team team) {
        if (isUnassigned(team)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The unassigned roster is managed automatically.");
        }
    }

    boolean isUnassigned(Team team) {
        return UNASSIGNED.equals(team.getName());
    }

    public Team getUnspecifiedTeam() {
        return teams.findByName(UNASSIGNED)
                .orElseThrow(() -> new IllegalStateException("Unassigned roster not found."));
    }

    @PostConstruct
    public void ensureUnspecifiedTeamExists() {
        if (teams.findByName(UNASSIGNED).isEmpty()) {
            Team team = new Team();
            team.setName(UNASSIGNED);
            teams.save(team);
        }
    }
}
