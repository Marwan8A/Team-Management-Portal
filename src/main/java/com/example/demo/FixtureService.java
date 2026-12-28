package com.example.demo;

import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FixtureService {
    private final FixtureRepository fixtures;
    private final SoccerTeamService teams;
    private final LineupService lineups;

    public FixtureService(FixtureRepository fixtures, SoccerTeamService teams, LineupService lineups) {
        this.fixtures = fixtures;
        this.teams = teams;
        this.lineups = lineups;
    }

    List<Fixture> list(Team team) {
        return fixtures.findByTeamIdOrderByKickoffAscIdAsc(team.getId());
    }

    Fixture find(Team team, Long id) {
        return fixtures.findByIdAndTeamId(id, team.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fixture not found for this team."));
    }

    Lineup attachedLineup(Team team, Fixture fixture) {
        return fixture.getLineupId() == null ? null : lineups.find(team, fixture.getLineupId());
    }

    MatchLineup matchLineup(Team team, Fixture fixture) {
        return fixture.isCompleted() ? fixture.archivedLineup() : MatchLineup.from(team, attachedLineup(team, fixture));
    }

    @Transactional
    public Long schedule(Integer teamId, Long fixtureId, String opponent, LocalDateTime kickoff,
                         String venue, Long lineupId) {
        Team team = editableTeam(teamId);
        if (lineupId != null) {
            lineups.find(team, lineupId);
        }
        if (kickoff == null) {
            throw badRequest("Enter a kickoff date and time.");
        }
        opponent = matchText(opponent, "Opponent", true);
        venue = matchText(venue, "Venue", false);
        if (fixtureId == null) {
            return fixtures.save(new Fixture(team, opponent, kickoff, venue, lineupId)).getId();
        }

        Fixture fixture = find(team, fixtureId);
        requireOpen(fixture);
        fixture.schedule(opponent, kickoff, venue, lineupId);
        return fixtureId;
    }

    @Transactional
    public void recordAvailability(Integer teamId, Long fixtureId, Map<String, String> fields) {
        Team team = editableTeam(teamId);
        Fixture fixture = find(team, fixtureId);
        requireOpen(fixture);

        for (SoccerPlayer player : team.getPlayers()) {
            String value = fields.get("player-" + player.getId());
            // An unchanged field may be older than a reply submitted while the coach had the page open.
            if (value != null && !value.equals(fields.get("original-" + player.getId()))) {
                Availability status;
                try {
                    status = Availability.valueOf(value);
                } catch (IllegalArgumentException exception) {
                    throw badRequest("Choose an availability status from the list.");
                }
                fixture.setPlayerAvailability(player.getId(), status);
            }
        }
    }

    @Transactional
    public void recordResult(Integer teamId, Long fixtureId, int scored, int conceded) {
        Team team = editableTeam(teamId);
        Fixture fixture = find(team, fixtureId);
        if (scored < 0 || conceded < 0 || scored > 99 || conceded > 99) {
            throw badRequest("Enter a score between 0 and 99 for each side.");
        }
        fixture.recordResult(scored, conceded, matchLineup(team, fixture));
    }

    private Team editableTeam(Integer id) {
        Team team = teams.lockForLineupChanges(id);
        teams.requireEditable(team);
        return team;
    }

    private void requireOpen(Fixture fixture) {
        if (fixture.isCompleted()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This fixture already has a recorded result.");
        }
    }

    private String matchText(String value, String field, boolean required) {
        String text = value.strip();
        if (text.length() > 120 || (required && text.isEmpty())) {
            throw badRequest(field + (required ? " must be 1 to 120 characters." : " must be 120 characters or fewer."));
        }
        return text;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
