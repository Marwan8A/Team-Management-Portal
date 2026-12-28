package com.example.demo;

import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.http.HttpHeaders;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/teams/view/{id}")
public class FormationController {
    private final SoccerTeamService teams;

    public FormationController(SoccerTeamService teams) {
        this.teams = teams;
    }

    @GetMapping
    public String viewTeam(@PathVariable Integer id, @RequestParam(required = false) Formation preset,
                           Model model, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        Team team = teams.getTeamById(id);
        model.addAttribute("team", team);
        if (teams.isUnassigned(team)) {
            return "team";
        }
        Formation formation = preset == null ? team.savedFormation() : preset;
        return show(team, formation, team.savedAssignments(), model);
    }

    @GetMapping("/formation")
    public String redirectToTeam(@PathVariable Integer id, @RequestParam(required = false) Formation preset,
                                 RedirectAttributes redirect) {
        teams.requireEditable(teams.getTeamById(id));
        if (preset != null) {
            redirect.addAttribute("preset", preset.name());
        }
        return "redirect:/teams/view/" + id + "#formation-builder";
    }

    @PostMapping("/formation")
    public String save(@PathVariable Integer id, @RequestParam Formation preset,
                       @RequestParam Map<String, String> fields, Model model, RedirectAttributes redirect) {
        Team team = teams.getTeamById(id);
        teams.requireEditable(team);
        Map<String, Long> roster = new LinkedHashMap<>();
        team.getPlayers().forEach(player -> roster.put(player.getId().toString(), player.getId()));
        Map<String, Long> assignments = new LinkedHashMap<>();
        Set<Long> assigned = new HashSet<>();
        boolean invalid = false;

        for (String position : preset.positions()) {
            String value = fields.getOrDefault(position, "");
            if (value.isBlank()) {
                continue;
            }
            Long playerId = roster.get(value);
            if (playerId == null || !assigned.add(playerId)) {
                invalid = true;
                continue;
            }
            assignments.put(position, playerId);
        }

        if (invalid) {
            model.addAttribute("error", "Choose a different roster player for each position.");
            return show(team, preset, assignments, model);
        }

        teams.saveFormation(id, preset, assignments);
        redirect.addFlashAttribute("saved", true);
        return "redirect:/teams/view/" + id + "#formation-builder";
    }

    private String show(Team team, Formation formation, Map<String, Long> assignments, Model model) {
        Map<String, List<SoccerPlayer>> playersByPosition = new LinkedHashMap<>();
        SoccerPlayer.POSITIONS.forEach(position -> playersByPosition.put(position, new ArrayList<>()));
        playersByPosition.put("Other", new ArrayList<>());
        for (SoccerPlayer player : team.getPlayers()) {
            playersByPosition.getOrDefault(player.getPosition(), playersByPosition.get("Other")).add(player);
        }
        model.addAttribute("team", team);
        model.addAttribute("formation", formation);
        model.addAttribute("presets", Formation.values());
        model.addAttribute("assignments", assignments);
        model.addAttribute("playersByPosition", playersByPosition);
        return "team";
    }
}
