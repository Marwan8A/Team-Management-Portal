package com.example.demo;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LineupWorkflowTests {
    @Autowired private MockMvc mvc;
    @Autowired private SoccerTeamService teams;
    @Autowired private SoccerPlayerService players;
    @Autowired private LineupService lineups;
    @Autowired private FixtureService fixtures;
    @Autowired private AvailabilityLinkService availabilityLinks;
    @Autowired private EntityManager entityManager;

    private Integer teamId;
    private SoccerPlayer keeper;
    private SoccerPlayer defender;

    @BeforeEach
    void createRoster() {
        Team team = new Team(null, "Workflow test " + UUID.randomUUID());
        teams.insertTeam(team);
        teamId = Math.toIntExact(team.getId());
        keeper = new SoccerPlayer(null, "Avery", "Keeper", team, "GK", 25);
        defender = new SoccerPlayer(null, "Morgan", "Defender", team, "DEF", 24);
        players.insertSoccerPlayer(keeper);
        players.insertSoccerPlayer(defender);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesChangedPresetAndBenchAndReloadsFromDatabase() throws Exception {
        mvc.perform(post(teamPath() + "/formation")
                        .param("preset", "THREE_FIVE_TWO").param("GK", keeper.getId().toString())
                        .param("bench", defender.getId().toString()))
                .andExpect(status().is3xxRedirection());
        flushAndClear();

        Lineup lineup = lineups.find(teams.getTeamById(teamId), null);
        assertThat(lineup.formation()).isEqualTo(Formation.THREE_FIVE_TWO);
        assertThat(lineup.starters()).containsExactlyEntriesOf(Map.of("GK", keeper.getId()));
        assertThat(lineup.bench()).containsExactly(defender.getId());
        mvc.perform(get(teamPath()).param("lineup", lineup.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formation", Formation.THREE_FIVE_TWO));
    }

    @Test
    void rejectsDuplicateAndOutOfRosterAssignments() throws Exception {
        mvc.perform(post(teamPath() + "/formation").param("preset", "FOUR_THREE_THREE")
                        .param("GK", keeper.getId().toString()).param("CF", keeper.getId().toString()))
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
        mvc.perform(post(teamPath() + "/formation").param("preset", "FOUR_THREE_THREE")
                        .param("GK", keeper.getId().toString()).param("bench", keeper.getId().toString()))
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
        mvc.perform(post(teamPath() + "/formation").param("preset", "FOUR_THREE_THREE")
                        .param("GK", Long.toString(Long.MAX_VALUE)))
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
        assertThat(lineups.find(teams.getTeamById(teamId), null).starters()).isEmpty();
    }

    @Test
    void preservesLegacyLineupAndDuplicatesIndependently() {
        Team team = teams.getTeamById(teamId);
        team.setLineup(Formation.FOUR_FOUR_TWO, Map.of("GK", keeper.getId()));
        flushAndClear();

        Long copyId = lineups.manage(teamId, null, "duplicate", "Saturday");
        Long blankId = lineups.manage(teamId, copyId, "create", "Training");
        lineups.manage(teamId, copyId, "rename", "Sunday");
        flushAndClear();

        team = teams.getTeamById(teamId);
        Lineup original = lineups.find(team, null);
        Lineup copy = lineups.find(team, copyId);
        assertThat(original.getName()).isEqualTo("Starting XI");
        assertThat(copy.getName()).isEqualTo("Sunday");
        assertThat(copy.formation()).isEqualTo(Formation.FOUR_FOUR_TWO);
        assertThat(copy.starters()).containsEntry("GK", keeper.getId());
        assertThat(lineups.find(team, blankId).starters()).isEmpty();

        lineups.save(teamId, copyId, Formation.THREE_FIVE_TWO, Map.of(), Set.of(defender.getId()));
        flushAndClear();
        assertThat(lineups.find(teams.getTeamById(teamId), original.getId()).starters()).containsEntry("GK", keeper.getId());
    }

    @Test
    void removingFromTeamKeepsPlayerAndClearsAllLineups() throws Exception {
        Long original = lineups.save(teamId, null, Formation.FOUR_THREE_THREE,
                Map.of("GK", keeper.getId()), Set.of(defender.getId()));
        Long copy = lineups.manage(teamId, original, "duplicate", "Saturday");
        flushAndClear();

        mvc.perform(post(teamPath() + "/players/" + keeper.getId() + "/remove"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(teamPath() + "/players/" + defender.getId() + "/remove"))
                .andExpect(status().is3xxRedirection());
        flushAndClear();

        assertThat(players.getSoccerPlayerById(Math.toIntExact(keeper.getId())).getTeam().getName()).isEqualTo("Unspecified");
        Team team = teams.getTeamById(teamId);
        assertThat(lineups.find(team, original).starters()).isEmpty();
        assertThat(lineups.find(team, copy).starters()).isEmpty();
        assertThat(lineups.find(team, copy).bench()).isEmpty();
    }

    @Test
    void deletingTeamDiscardsItsLineupsAndKeepsPlayers() {
        Long lineupId = lineups.save(teamId, null, Formation.FOUR_THREE_THREE,
                Map.of("GK", keeper.getId()), Set.of(defender.getId()));
        Long fixtureId = fixtures.schedule(teamId, null, "Rovers", LocalDateTime.now().plusDays(2),
                "North Field", lineupId);
        availabilityLinks.createForRoster(teamId, fixtureId);
        var responseToken = availabilityLinks.forFixture(fixtureId).get(keeper.getId()).getToken();
        fixtures.recordResult(teamId, fixtureId, 1, 0);
        flushAndClear();

        teams.removeTeam(teamId);
        flushAndClear();

        assertThat(entityManager.find(Lineup.class, lineupId)).isNull();
        assertThat(entityManager.find(Fixture.class, fixtureId)).isNull();
        assertThat(entityManager.find(AvailabilityLink.class, responseToken)).isNull();
        assertThat(players.getSoccerPlayerById(Math.toIntExact(keeper.getId())).getTeam().getName()).isEqualTo("Unspecified");
        assertThat(players.getSoccerPlayerById(Math.toIntExact(defender.getId())).getTeam().getName()).isEqualTo("Unspecified");
    }

    @Test
    void combinesNamePositionAndTeamFilters() throws Exception {
        mvc.perform(get("/players/view").param("q", "aVeRy").param("position", "GK")
                        .param("teamId", teamId.toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("players", org.hamcrest.Matchers.hasSize(1)));
    }

    @Test
    void matchSheetUsesSelectedSavedLineupAndPrintsFixtureDetails() throws Exception {
        Long original = lineups.save(teamId, null, Formation.FOUR_THREE_THREE, Map.of("GK", keeper.getId()), Set.of());
        Long saturday = lineups.manage(teamId, original, "duplicate", "Saturday lineup");
        lineups.save(teamId, saturday, Formation.THREE_FIVE_TWO,
                Map.of("GK", keeper.getId()), Set.of(defender.getId()));
        flushAndClear();

        mvc.perform(get(teamPath() + "/match-sheet").param("lineup", saturday.toString())
                        .param("opponent", "City & Rovers").param("kickoff", "2027-02-06T14:30")
                        .param("venue", "North Field"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formation", Formation.THREE_FIVE_TWO))
                .andExpect(model().attribute("kickoff", "2027-02-06T14:30"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("City &amp; Rovers")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("North Field")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Saturday lineup")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Avery Keeper")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Morgan Defender")));
    }

    @Test
    void matchSheetDoesNotExposeAnotherTeamsLineup() throws Exception {
        Long lineup = lineups.save(teamId, null, Formation.FOUR_THREE_THREE, Map.of(), Set.of());
        Team other = new Team(null, "Other match sheet team");
        teams.insertTeam(other);
        mvc.perform(get("/teams/view/" + other.getId() + "/match-sheet").param("lineup", lineup.toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void fixtureFlagsUnavailableStartersAndFreezesMatchSheetWhenResultIsRecorded() throws Exception {
        Long lineup = lineups.save(teamId, null, Formation.FOUR_FOUR_TWO,
                Map.of("GK", keeper.getId()), Set.of(defender.getId()));
        Long fixture = fixtures.schedule(teamId, null, "Harbour FC", LocalDateTime.of(2027, 3, 6, 14, 30),
                "North Field", lineup);
        flushAndClear();
        String path = teamPath() + "/fixtures/" + fixture;

        mvc.perform(post(path + "/availability").param("player-" + keeper.getId(), "UNAVAILABLE"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Unavailable starters")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Avery Keeper")));
        mvc.perform(get(teamPath()).param("fixture", fixture.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-unavailable=\"true\"")));
        mvc.perform(get(path + "/match-sheet"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("North Field")));

        mvc.perform(post(path + "/result").param("scored", "2").param("conceded", "1"))
                .andExpect(status().is3xxRedirection());
        lineups.save(teamId, lineup, Formation.THREE_FIVE_TWO, Map.of(), Set.of());
        players.removeSoccerPlayer(Math.toIntExact(keeper.getId()));
        mvc.perform(post(path + "/result").param("scored", "3").param("conceded", "1"))
                .andExpect(status().is3xxRedirection());
        flushAndClear();

        mvc.perform(get(path + "/match-sheet"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formation", Formation.FOUR_FOUR_TWO))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Avery Keeper")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Morgan Defender")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("3–1")));
        mvc.perform(get(teamPath() + "/fixtures"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("history", org.hamcrest.Matchers.hasSize(1)));
    }

    @Test
    void playerLinkOnlyUpdatesItsOwnPlayerAndStaleCoachFormPreservesReply() throws Exception {
        Long fixtureId = fixtures.schedule(teamId, null, "Rovers", LocalDateTime.now().plusDays(2), "North Field", null);
        String coachPath = teamPath() + "/fixtures/" + fixtureId;
        mvc.perform(post(coachPath + "/availability-links")).andExpect(status().is3xxRedirection());
        var links = availabilityLinks.forFixture(fixtureId);
        mvc.perform(post(coachPath + "/availability-links")).andExpect(status().is3xxRedirection());
        assertThat(availabilityLinks.forFixture(fixtureId).get(keeper.getId()).getToken())
                .isEqualTo(links.get(keeper.getId()).getToken());
        String playerPath = "/availability/" + links.get(keeper.getId()).getToken();

        mvc.perform(get(playerPath))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Cache-Control", "no-store"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Avery Keeper")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Morgan Defender"))));
        mvc.perform(post(playerPath).param("availability", "UNAVAILABLE").param("playerId", defender.getId().toString()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(coachPath + "/availability")
                        .param("original-" + keeper.getId(), "UNDECIDED").param("player-" + keeper.getId(), "UNDECIDED")
                        .param("original-" + defender.getId(), "UNDECIDED").param("player-" + defender.getId(), "AVAILABLE"))
                .andExpect(status().is3xxRedirection());
        flushAndClear();

        Fixture fixture = fixtures.find(teams.getTeamById(teamId), fixtureId);
        assertThat(fixture.availabilityFor(keeper.getId())).isEqualTo(Availability.UNAVAILABLE);
        assertThat(fixture.availabilityFor(defender.getId())).isEqualTo(Availability.AVAILABLE);
        assertThat(availabilityLinks.forFixture(fixtureId).get(keeper.getId()).isResponded()).isTrue();
        assertThat(availabilityLinks.forFixture(fixtureId).get(defender.getId()).isResponded()).isFalse();
        mvc.perform(get(coachPath)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 of 2 players replied.")));
    }

    @Test
    void playerLinksCloseAfterResultOrKickoffAndAreRevokedOnRosterRemoval() throws Exception {
        LocalDateTime futureKickoff = LocalDateTime.now().plusDays(2);
        Long fixtureId = fixtures.schedule(teamId, null, "Rovers", futureKickoff, "", null);
        availabilityLinks.createForRoster(teamId, fixtureId);
        var links = availabilityLinks.forFixture(fixtureId);
        String keeperLink = "/availability/" + links.get(keeper.getId()).getToken();
        String defenderLink = "/availability/" + links.get(defender.getId()).getToken();

        fixtures.schedule(teamId, fixtureId, "Rovers", LocalDateTime.now().minusHours(1), "", null);
        mvc.perform(post(keeperLink).param("availability", "AVAILABLE")).andExpect(status().isGone());
        fixtures.schedule(teamId, fixtureId, "Rovers", futureKickoff, "", null);
        players.removeFromTeam(Math.toIntExact(keeper.getId()), teamId);
        players.assignToTeam(Math.toIntExact(keeper.getId()), teamId);
        mvc.perform(get(keeperLink)).andExpect(status().isNotFound());
        fixtures.recordResult(teamId, fixtureId, 1, 0);
        mvc.perform(post(defenderLink).param("availability", "AVAILABLE")).andExpect(status().isGone());
    }

    private String teamPath() {
        return "/teams/view/" + teamId;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
