package com.example.demo;

import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/teams/view/{id}")
public class FormationController {
    private final SoccerTeamService teams;
    private final LineupService lineups;
    private final FixtureService fixtures;

    public FormationController(SoccerTeamService teams, LineupService lineups, FixtureService fixtures) {
        this.teams = teams;
        this.lineups = lineups;
        this.fixtures = fixtures;
    }

    @GetMapping
    public String viewTeam(@PathVariable Integer id, @RequestParam(required = false) Formation preset,
                           @RequestParam(required = false) Long lineup, @RequestParam(required = false) Long fixture,
                           Model model, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        Team team = teams.getTeamById(id);
        if (teams.isUnassigned(team)) {
            model.addAttribute("team", team);
            return "team";
        }
        Lineup current = lineups.find(team, fixtureLineup(team, fixture, lineup, model));
        Formation formation = preset == null ? current.formation() : preset;
        return show(team, current, formation, current.starters(), current.bench(), model);
    }

    @GetMapping("/formation")
    public String redirectToTeam(@PathVariable Integer id, @RequestParam(required = false) Formation preset,
                                 RedirectAttributes redirect) {
        teams.requireEditable(teams.getTeamById(id));
        if (preset != null) {
            redirect.addAttribute("preset", preset.name());
        }
        return teamLocation(id);
    }

    @PostMapping("/formation")
    public String save(@PathVariable Integer id, @RequestParam Formation preset, @RequestParam(required = false) Long lineup,
                       @RequestParam(required = false) Long fixture, @RequestParam Map<String, String> fields,
                       Model model, RedirectAttributes redirect) {
        Team team = teams.getTeamById(id);
        teams.requireEditable(team);
        lineup = fixtureLineup(team, fixture, lineup, model);
        Map<String, Long> roster = new LinkedHashMap<>();
        team.getPlayers().forEach(player -> roster.put(player.getId().toString(), player.getId()));
        Map<String, Long> assignments = new LinkedHashMap<>();
        Set<Long> bench = new LinkedHashSet<>();
        Set<Long> selected = new HashSet<>();
        boolean invalid = false;

        for (String position : preset.positions()) {
            String value = fields.getOrDefault(position, "");
            if (value.isBlank()) {
                continue;
            }
            Long player = roster.get(value);
            if (player == null || !selected.add(player)) {
                invalid = true;
            } else {
                assignments.put(position, player);
            }
        }

        String benchField = fields.getOrDefault("bench", "");
        if (!benchField.isBlank()) {
            for (String value : benchField.split(",")) {
                Long player = roster.get(value);
                if (player == null || !selected.add(player)) {
                    invalid = true;
                } else {
                    bench.add(player);
                }
            }
        }

        if (invalid) {
            model.addAttribute("error", "A roster player can appear only once across the starting XI and bench.");
            return show(team, lineups.find(team, lineup), preset, assignments, bench, model);
        }

        redirect.addAttribute("lineup", lineups.save(id, lineup, preset, assignments, bench));
        if (fixture != null) {
            redirect.addAttribute("fixture", fixture);
        }
        redirect.addFlashAttribute("saved", true);
        return teamLocation(id);
    }

    private Long fixtureLineup(Team team, Long fixtureId, Long lineupId, Model model) {
        if (fixtureId == null) {
            return lineupId;
        }
        Fixture fixture = fixtures.find(team, fixtureId);
        if (fixture.isCompleted() || fixture.getLineupId() == null ||
                (lineupId != null && !fixture.getLineupId().equals(lineupId))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Open an upcoming fixture with its attached lineup.");
        }
        Set<Long> unavailable = new HashSet<>();
        for (SoccerPlayer player : team.getPlayers()) {
            if (fixture.availabilityFor(player.getId()) == Availability.UNAVAILABLE) {
                unavailable.add(player.getId());
            }
        }
        model.addAttribute("lineupFixture", fixture);
        model.addAttribute("unavailablePlayers", unavailable);
        return fixture.getLineupId();
    }

    @PostMapping("/lineups/{action:create|duplicate|rename}")
    public String manage(@PathVariable Integer id, @PathVariable String action,
                         @RequestParam(required = false) Long lineup, @RequestParam String name,
                         RedirectAttributes redirect) {
        try {
            redirect.addAttribute("lineup", lineups.manage(id, lineup, action, name));
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.BAD_REQUEST) {
                throw exception;
            }
            if (lineup != null) {
                redirect.addAttribute("lineup", lineup);
            }
            redirect.addFlashAttribute("error", exception.getReason());
        }
        return teamLocation(id);
    }

    private String teamLocation(Integer id) {
        return "redirect:/teams/view/" + id + "#formation-builder";
    }

    private String show(Team team, Lineup lineup, Formation formation, Map<String, Long> assignments,
                        Set<Long> bench, Model model) {
        Map<String, List<SoccerPlayer>> playersByPosition = new LinkedHashMap<>();
        SoccerPlayer.POSITIONS.forEach(position -> playersByPosition.put(position, new ArrayList<>()));
        playersByPosition.put("Other", new ArrayList<>());
        for (SoccerPlayer player : team.getPlayers()) {
            playersByPosition.getOrDefault(player.getPosition(), playersByPosition.get("Other")).add(player);
        }
        model.addAttribute("team", team);
        model.addAttribute("lineups", lineups.list(team));
        model.addAttribute("selectedLineup", lineup);
        model.addAttribute("formation", formation);
        model.addAttribute("presets", Formation.values());
        model.addAttribute("assignments", assignments);
        model.addAttribute("bench", bench);
        model.addAttribute("playersByPosition", playersByPosition);
        return "team";
    }
}
