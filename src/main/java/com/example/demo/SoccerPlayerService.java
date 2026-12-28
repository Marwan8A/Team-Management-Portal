package com.example.demo;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SoccerPlayerService {
    private final SoccerTeamService teams;
    private final SoccerPlayerRepository players;
    private final AvailabilityLinkRepository availabilityLinks;

    public SoccerPlayerService(SoccerPlayerRepository players, SoccerTeamService teams,
                               AvailabilityLinkRepository availabilityLinks) {
        this.players = players;
        this.teams = teams;
        this.availabilityLinks = availabilityLinks;
    }

    public List<SoccerPlayer> getAllSoccerPlayers() {
        return players.findAll();
    }

    public void insertSoccerPlayer(SoccerPlayer player) {
        validatePlayer(player);
        if (player.getTeam() == null) {
            player.setTeam(teams.getUnspecifiedTeam());
        }
        players.save(player);
    }

    @Transactional
    public void removeSoccerPlayer(Integer id) {
        deletePlayer(getSoccerPlayerById(id));
    }

    @Transactional
    public void deleteFromRoster(Integer playerId, Team team) {
        deletePlayer(getPlayerOnRoster(playerId, team));
    }

    private void deletePlayer(SoccerPlayer player) {
        clearPreviousPosition(player);
        players.delete(player);
    }

    public SoccerPlayer getSoccerPlayerById(Integer id) {
        return players.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Player not found."));
    }

    @Transactional
    public void updateSoccerPlayer(Integer id, SoccerPlayer changes) {
        SoccerPlayer player = getSoccerPlayerById(id);
        if (changes.getFirstName() != null) {
            player.setFirstName(changes.getFirstName());
        }
        if (changes.getLastName() != null) {
            player.setLastName(changes.getLastName());
        }
        if (changes.getTeam() != null) {
            Long teamId = changes.getTeam().getId();
            if (teamId == null || teamId < 1 || teamId > Integer.MAX_VALUE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid team.");
            }
            movePlayer(player, teams.getTeamById(teamId.intValue()));
        }
        if (changes.getPosition() != null) {
            player.setPosition(changes.getPosition());
        }
        if (changes.getAge() != null) {
            player.setAge(changes.getAge());
        }
        validatePlayer(player);
    }

    @Transactional
    public void updatePlayerFromForm(Integer id, SoccerPlayer changes) {
        validatePlayer(changes);
        if (changes.getTeam() == null) {
            changes.setTeam(teams.getUnspecifiedTeam());
        }
        updateSoccerPlayer(id, changes);
    }

    private void validatePlayer(SoccerPlayer player) {
        player.setFirstName(validateText(player.getFirstName(), "first name"));
        player.setLastName(validateText(player.getLastName(), "last name"));
        if (player.getPosition() != null) {
            player.setPosition(validateText(player.getPosition(), "position"));
        }
        if (player.getAge() != null && (player.getAge() < 0 || player.getAge() > 150)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Age must be between 0 and 150.");
        }
    }

    private String validateText(String value, String field) {
        if (value == null || value.isBlank() || value.strip().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a " + field + " of 1 to 255 characters.");
        }
        return value.strip();
    }

    public List<SoccerPlayer> getPlayersByTeamId(Integer teamId) {
        return players.findByTeamId(teamId);
    }

    public List<SoccerPlayer> getPlayersNotInTeam(Team team) {
        return getAllSoccerPlayers().stream().filter(player -> !team.equals(player.getTeam())).toList();
    }

    @Transactional
    public void assignToTeam(Integer playerId, Integer teamId) {
        Team team = teams.getTeamById(teamId);
        teams.requireEditable(team);
        movePlayer(getSoccerPlayerById(playerId), team);
    }

    @Transactional
    public void removeFromTeam(Integer playerId, Integer teamId) {
        Team team = teams.getTeamById(teamId);
        teams.requireEditable(team);
        movePlayer(getPlayerOnRoster(playerId, team), teams.getUnspecifiedTeam());
    }

    public SoccerPlayer getPlayerOnRoster(Integer playerId, Team team) {
        SoccerPlayer player = getSoccerPlayerById(playerId);
        if (!team.equals(player.getTeam())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That player is no longer on this roster.");
        }
        return player;
    }

    private void movePlayer(SoccerPlayer player, Team team) {
        if (!team.equals(player.getTeam())) {
            clearPreviousPosition(player);
            player.setTeam(team);
        }
    }

    private void clearPreviousPosition(SoccerPlayer player) {
        if (player.getTeam() != null) {
            Long teamId = player.getTeam().getId();
            teams.lockForLineupChanges(Math.toIntExact(teamId)).removeFromLineup(player.getId());
            availabilityLinks.deleteByFixtureTeamIdAndPlayerId(teamId, player.getId());
        }
    }
}
