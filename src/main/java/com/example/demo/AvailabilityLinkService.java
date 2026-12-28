package com.example.demo;

import jakarta.transaction.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AvailabilityLinkService {
    private final AvailabilityLinkRepository links;
    private final SoccerPlayerRepository players;
    private final SoccerTeamService teams;
    private final FixtureService fixtures;

    public AvailabilityLinkService(AvailabilityLinkRepository links, SoccerPlayerRepository players,
                                   SoccerTeamService teams, FixtureService fixtures) {
        this.links = links;
        this.players = players;
        this.teams = teams;
        this.fixtures = fixtures;
    }

    Map<Long, AvailabilityLink> forFixture(Long fixtureId) {
        return links.findByFixtureId(fixtureId).stream()
                .collect(Collectors.toMap(AvailabilityLink::getPlayerId, Function.identity()));
    }

    @Transactional
    public void createForRoster(Integer teamId, Long fixtureId) {
        Team team = teams.lockForLineupChanges(teamId);
        teams.requireEditable(team);
        Fixture fixture = fixtures.find(team, fixtureId);
        requireAcceptingReplies(fixture);

        var existing = new HashSet<>(forFixture(fixtureId).keySet());
        List<AvailabilityLink> missing = team.getPlayers().stream()
                .filter(player -> !existing.contains(player.getId()))
                .map(player -> new AvailabilityLink(fixture, player.getId()))
                .toList();
        links.saveAll(missing);
    }

    Reply details(UUID token) {
        AvailabilityLink link = find(token);
        return new Reply(link.fixture(), playerFor(link), link.fixture().availabilityFor(link.getPlayerId()));
    }

    @Transactional
    public void respond(UUID token, Availability availability) {
        Long teamId = links.findTeamIdByToken(token).orElseThrow(AvailabilityLinkService::notFound);
        teams.lockForLineupChanges(Math.toIntExact(teamId));
        AvailabilityLink link = find(token);
        requireAcceptingReplies(link.fixture());
        playerFor(link);
        link.fixture().setPlayerAvailability(link.getPlayerId(), availability);
        link.markResponded();
    }

    private AvailabilityLink find(UUID token) {
        return links.findById(token).orElseThrow(AvailabilityLinkService::notFound);
    }

    private SoccerPlayer playerFor(AvailabilityLink link) {
        return players.findByIdAndTeamId(link.getPlayerId(), link.fixture().team().getId())
                .orElseThrow(AvailabilityLinkService::notFound);
    }

    private void requireAcceptingReplies(Fixture fixture) {
        if (!fixture.isAcceptingReplies()) {
            throw new ResponseStatusException(HttpStatus.GONE, "Availability replies are closed for this fixture.");
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Availability link not found.");
    }

    record Reply(Fixture fixture, SoccerPlayer player, Availability availability) {}
}
