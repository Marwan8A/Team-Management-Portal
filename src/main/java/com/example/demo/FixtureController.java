package com.example.demo;

import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/teams/view/{id}/fixtures")
public class FixtureController {
    private final SoccerTeamService teams;
    private final FixtureService fixtures;
    private final LineupService lineups;
    private final AvailabilityLinkService links;

    public FixtureController(SoccerTeamService teams, FixtureService fixtures, LineupService lineups,
                             AvailabilityLinkService links) {
        this.teams = teams;
        this.fixtures = fixtures;
        this.lineups = lineups;
        this.links = links;
    }

    @GetMapping
    public String list(@PathVariable Integer id, Model model) {
        Team team = team(id);
        var scheduled = fixtures.list(team);
        model.addAttribute("team", team);
        model.addAttribute("upcoming", scheduled.stream().filter(fixture -> !fixture.isCompleted()).toList());
        model.addAttribute("history", scheduled.reversed().stream().filter(Fixture::isCompleted).toList());
        model.addAttribute("lineups", lineups.list(team));
        return "fixtures";
    }

    @GetMapping("/{fixtureId}")
    public String detail(@PathVariable Integer id, @PathVariable Long fixtureId, Model model,
                         HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        Team team = team(id);
        Fixture fixture = fixtures.find(team, fixtureId);
        model.addAttribute("team", team);
        model.addAttribute("fixture", fixture);
        model.addAttribute("lineups", lineups.list(team));
        model.addAttribute("statuses", Availability.values());
        if (!fixture.isCompleted()) {
            Lineup lineup = fixtures.attachedLineup(team, fixture);
            Map<Long, Availability> availability = new LinkedHashMap<>();
            team.getPlayers().forEach(player -> availability.put(player.getId(), fixture.availabilityFor(player.getId())));
            model.addAttribute("availability", availability);
            Map<Long, AvailabilityLink> responseLinks = links.forFixture(fixtureId);
            model.addAttribute("responseLinks", responseLinks);
            model.addAttribute("replyCount", responseLinks.values().stream().filter(AvailabilityLink::isResponded).count());
            if (lineup != null) {
                model.addAttribute("unavailableStarters", team.getPlayers().stream()
                        .filter(player -> lineup.starters().containsValue(player.getId()))
                        .filter(player -> availability.get(player.getId()) == Availability.UNAVAILABLE)
                        .map(MatchLineup::playerName).toList());
            }
        }
        return "fixture";
    }

    @PostMapping("/{fixtureId}/availability-links")
    public String availabilityLinks(@PathVariable Integer id, @PathVariable Long fixtureId, RedirectAttributes redirect) {
        links.createForRoster(id, fixtureId);
        redirect.addFlashAttribute("notice", "Player availability links are ready to copy.");
        return location(id, fixtureId);
    }

    @PostMapping({"", "/{fixtureId}"})
    public String schedule(@PathVariable Integer id, @PathVariable(required = false) Long fixtureId,
                           @RequestParam String opponent, @RequestParam String venue,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                           LocalDateTime kickoff, @RequestParam(required = false) Long lineup,
                           RedirectAttributes redirect) {
        try {
            fixtureId = fixtures.schedule(id, fixtureId, opponent, kickoff, venue, lineup);
            redirect.addFlashAttribute("notice", "Fixture saved.");
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.BAD_REQUEST) {
                throw exception;
            }
            redirect.addFlashAttribute("error", exception.getReason());
        }
        return location(id, fixtureId);
    }

    @PostMapping("/{fixtureId}/availability")
    public String availability(@PathVariable Integer id, @PathVariable Long fixtureId,
                               @RequestParam Map<String, String> fields, RedirectAttributes redirect) {
        fixtures.recordAvailability(id, fixtureId, fields);
        redirect.addFlashAttribute("notice", "Availability saved.");
        return location(id, fixtureId);
    }

    @PostMapping("/{fixtureId}/result")
    public String result(@PathVariable Integer id, @PathVariable Long fixtureId,
                         @RequestParam Integer scored, @RequestParam Integer conceded, RedirectAttributes redirect) {
        try {
            fixtures.recordResult(id, fixtureId, scored, conceded);
            redirect.addFlashAttribute("notice", "Result saved.");
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.BAD_REQUEST) {
                throw exception;
            }
            redirect.addFlashAttribute("error", exception.getReason());
        }
        return location(id, fixtureId);
    }

    private Team team(Integer id) {
        Team team = teams.getTeamById(id);
        teams.requireEditable(team);
        return team;
    }

    private String location(Integer id, Long fixtureId) {
        return "redirect:/teams/view/" + id + "/fixtures" + (fixtureId == null ? "" : "/" + fixtureId);
    }
}
