package com.example.demo;

import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
public class DemoData implements ApplicationRunner {
    private static final String HOME = "FC Barcelona";
    private static final String AWAY = "Real Madrid";
    private static final String VENUE = "Spotify Camp Nou";
    private static final List<PlayerSeed> SQUAD = List.of(
            new PlayerSeed("Raphinha", "Belloli", "ATT"), new PlayerSeed("Gabriel", "Jesus", "ATT"),
            new PlayerSeed("Lamine", "Yamal", "ATT"), new PlayerSeed("Pedro", "González (Pedri)", "MID"),
            new PlayerSeed("Frenkie", "de Jong", "MID"), new PlayerSeed("Dani", "Olmo", "MID"),
            new PlayerSeed("Alejandro", "Balde", "DEF"), new PlayerSeed("Pau", "Cubarsí", "DEF"),
            new PlayerSeed("Eric", "García", "DEF"), new PlayerSeed("Jules", "Koundé", "DEF"),
            new PlayerSeed("Joan", "García", "GK"), new PlayerSeed("Wojciech", "Szczęsny", "GK"),
            new PlayerSeed("Gerard", "Martín", "DEF"), new PlayerSeed("Fermín", "López", "MID"));
    private static final List<PlayerSeed> OPPONENT_SQUAD = List.of(
            new PlayerSeed("Thibaut", "Courtois", "GK"), new PlayerSeed("Antonio", "Rüdiger", "DEF"),
            new PlayerSeed("Jude", "Bellingham", "MID"), new PlayerSeed("Federico", "Valverde", "MID"),
            new PlayerSeed("Kylian", "Mbappé", "ATT"));

    private final SoccerTeamRepository repository;
    private final SoccerTeamService teams;
    private final SoccerPlayerService players;
    private final LineupService lineups;
    private final FixtureService fixtures;
    private final AvailabilityLinkService availabilityLinks;

    public DemoData(SoccerTeamRepository repository, SoccerTeamService teams, SoccerPlayerService players,
                    LineupService lineups, FixtureService fixtures, AvailabilityLinkService availabilityLinks) {
        this.repository = repository;
        this.teams = teams;
        this.players = players;
        this.lineups = lineups;
        this.fixtures = fixtures;
        this.availabilityLinks = availabilityLinks;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (repository.findByName(HOME).isPresent()) {
            return;
        }
        Team home = new Team(null, HOME);
        teams.insertTeam(home);
        Team away = repository.findByName(AWAY).orElseGet(() -> {
            Team team = new Team(null, AWAY);
            teams.insertTeam(team);
            OPPONENT_SQUAD.forEach(seed -> addPlayer(team, seed));
            return team;
        });
        List<Long> playerIds = new ArrayList<>();
        for (PlayerSeed seed : SQUAD) {
            playerIds.add(addPlayer(home, seed).getId());
        }

        var formation = Formation.FOUR_THREE_THREE;
        Map<String, Long> starters = new LinkedHashMap<>();
        var positions = formation.positions();
        for (int index = 0; index < positions.size(); index++) {
            starters.put(positions.get(index), playerIds.get(index));
        }
        int teamId = Math.toIntExact(home.getId());
        Long lineupId = lineups.save(teamId, null, formation, starters, Set.copyOf(playerIds.subList(11, 14)));
        lineups.manage(teamId, lineupId, "rename", "Clásico lineup");
        var today = LocalDate.now();
        Long nextMatch = fixtures.schedule(teamId, null, away.getName(), today.plusDays(5).atTime(14, 30), VENUE, lineupId);
        availabilityLinks.createForRoster(teamId, nextMatch);
        Map<Long, AvailabilityLink> links = availabilityLinks.forFixture(nextMatch);
        for (int index : List.of(0, 2, 4, 10)) {
            Availability reply = index == 4 ? Availability.UNAVAILABLE : Availability.AVAILABLE;
            availabilityLinks.respond(links.get(playerIds.get(index)).getToken(), reply);
        }
        Long previousMatch = fixtures.schedule(teamId, null, away.getName(), today.minusDays(7).atTime(14, 30), VENUE, lineupId);
        fixtures.recordResult(teamId, previousMatch, 2, 1);
    }

    private SoccerPlayer addPlayer(Team team, PlayerSeed seed) {
        SoccerPlayer player = new SoccerPlayer(null, seed.firstName(), seed.lastName(), team, seed.position(), null);
        players.insertSoccerPlayer(player);
        team.getPlayers().add(player);
        return player;
    }

    private record PlayerSeed(String firstName, String lastName, String position) {}
}
