package com.example.demo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class MatchSheetController {
    private final SoccerTeamService teams;
    private final LineupService lineups;
    private final FixtureService fixtures;

    public MatchSheetController(SoccerTeamService teams, LineupService lineups, FixtureService fixtures) {
        this.teams = teams;
        this.lineups = lineups;
        this.fixtures = fixtures;
    }

    @GetMapping("/teams/view/{id}/match-sheet")
    public String show(@PathVariable Integer id, @RequestParam(required = false) Long lineup,
                       @RequestParam(defaultValue = "") String opponent, @RequestParam(defaultValue = "") String venue,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                       LocalDateTime kickoff, Locale locale, Model model) {
        Team team = teams.getTeamById(id);
        teams.requireEditable(team);
        Lineup saved = lineups.find(team, lineup);
        model.addAttribute("lineup", saved);
        model.addAttribute("teamName", team.getName());
        model.addAttribute("opponent", matchText(opponent, "Opponent"));
        model.addAttribute("venue", matchText(venue, "Venue"));
        return render(team, MatchLineup.from(team, saved), kickoff, locale, model);
    }

    @GetMapping("/teams/view/{id}/fixtures/{fixtureId}/match-sheet")
    public String fixtureSheet(@PathVariable Integer id, @PathVariable Long fixtureId, Locale locale, Model model) {
        Team team = teams.getTeamById(id);
        teams.requireEditable(team);
        Fixture fixture = fixtures.find(team, fixtureId);
        model.addAttribute("fixture", fixture);
        model.addAttribute("teamName", fixture.displayTeamName(team));
        model.addAttribute("opponent", fixture.getOpponent());
        model.addAttribute("venue", fixture.getVenue());
        return render(team, fixtures.matchLineup(team, fixture), fixture.getKickoff(), locale, model);
    }

    private String render(Team team, MatchLineup lineup, LocalDateTime kickoff, Locale locale, Model model) {
        model.addAttribute("team", team);
        model.addAttribute("lineupName", lineup.name());
        model.addAttribute("formation", lineup.formation());
        model.addAttribute("starters", lineup.starters());
        model.addAttribute("substitutes", lineup.substitutes());
        if (kickoff != null) {
            model.addAttribute("kickoff", kickoff.format(DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm")));
            model.addAttribute("kickoffLabel", kickoff.format(
                    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)));
        }
        return "match-sheet";
    }

    private String matchText(String value, String field) {
        String text = value.strip();
        if (text.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be 120 characters or fewer.");
        }
        return text;
    }
}
