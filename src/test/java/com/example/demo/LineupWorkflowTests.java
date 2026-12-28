package com.example.demo;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LineupWorkflowTests {
    @Autowired private MockMvc mvc;
    @Autowired private SoccerTeamService teams;
    @Autowired private SoccerPlayerService players;
    @Autowired private LineupService lineups;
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
        flushAndClear();

        teams.removeTeam(teamId);
        flushAndClear();

        assertThat(entityManager.find(Lineup.class, lineupId)).isNull();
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

    private String teamPath() {
        return "/teams/view/" + teamId;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
