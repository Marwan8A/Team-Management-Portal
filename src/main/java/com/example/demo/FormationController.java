package com.example.demo;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/teams/view/{id}/formation")
public class FormationController {
    private final SoccerTeamService teams;

    public FormationController(SoccerTeamService teams) {
        this.teams = teams;
    }

    @GetMapping
    public String edit(@PathVariable Integer id, @RequestParam(required = false) Formation preset, Model model) {
        Team team = teams.getTeamById(id);
        teams.requireEditable(team);
        Formation formation = preset == null ? team.savedFormation() : preset;
        return show(team, formation, team.savedAssignments(), model);
    }

    @PostMapping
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
        return "redirect:/teams/view/" + id + "/formation";
    }

    private String show(Team team, Formation formation, Map<String, Long> assignments, Model model) {
        model.addAttribute("team", team);
        model.addAttribute("formation", formation);
        model.addAttribute("presets", Formation.values());
        model.addAttribute("assignments", assignments);
        return "formation";
    }
}
