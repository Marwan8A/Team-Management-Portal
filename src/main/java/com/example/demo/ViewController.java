package com.example.demo;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Controller
public class ViewController {
    private final SoccerPlayerService soccerPlayerService;
    private final SoccerTeamService soccerTeamService;

    public ViewController(SoccerPlayerService soccerPlayerService, SoccerTeamService soccerTeamService) {
        this.soccerPlayerService = soccerPlayerService;
        this.soccerTeamService = soccerTeamService;
    }

    @InitBinder("newteam")
    public void bindTeamForm(WebDataBinder binder) {
        binder.setAllowedFields("name");
    }

    @InitBinder("newplayer")
    public void bindPlayerForm(WebDataBinder binder) {
        binder.setAllowedFields("firstName", "lastName", "team", "position", "age");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ModelAndView showError(ResponseStatusException exception) {
        ModelAndView error = new ModelAndView("error");
        error.setStatus(exception.getStatusCode());
        error.addObject("status", exception.getStatusCode().value());
        error.addObject("message", exception.getReason());
        return error;
    }

    @GetMapping("/players/view")
    public String viewPlayers(@RequestParam(defaultValue = "") String q,
                              @RequestParam(defaultValue = "") String position,
                              @RequestParam(required = false) Long teamId, Model model) {
        String query = q.strip().toLowerCase(Locale.ROOT);
        List<SoccerPlayer> allPlayers = soccerPlayerService.getAllSoccerPlayers();
        Long unassignedId = soccerTeamService.getUnspecifiedTeam().getId();
        List<SoccerPlayer> players = allPlayers.stream()
                .filter(player -> (Objects.toString(player.getFirstName(), "") + " " + Objects.toString(player.getLastName(), ""))
                        .toLowerCase(Locale.ROOT).contains(query))
                .filter(player -> position.isEmpty() || position.equals(player.getPosition()))
                .filter(player -> teamId == null || teamId.equals(
                        player.getTeam() == null ? unassignedId : player.getTeam().getId()))
                .toList();
        var positions = new LinkedHashSet<>(SoccerPlayer.POSITIONS);
        allPlayers.stream().map(SoccerPlayer::getPosition).filter(Objects::nonNull)
                .filter(value -> !value.isBlank()).sorted().forEach(positions::add);
        model.addAttribute("players", players);
        model.addAttribute("q", q);
        model.addAttribute("position", position);
        model.addAttribute("teamId", teamId);
        model.addAttribute("positions", positions);
        model.addAttribute("allTeams", soccerTeamService.getAllTeams());
        model.addAttribute("filtered", !query.isEmpty() || !position.isEmpty() || teamId != null);
        return "players";
    }

    @GetMapping("/teams/view")
    public String viewTeams(Model model) { //Views all teams
        model.addAttribute("teams", soccerTeamService.getAllTeams());
        return "teams"; //calls main->resources->templates->teams.html
    }

    @GetMapping("/teams/view/{id}/players/{playerId}/{action:remove|delete}")
    public String confirmRosterAction(@PathVariable Integer id, @PathVariable Integer playerId,
                                      @PathVariable String action, Model model) {
        Team team = soccerTeamService.getTeamById(id);
        boolean permanent = action.equals("delete");
        if (!permanent) {
            soccerTeamService.requireEditable(team);
        }
        model.addAttribute("team", team);
        model.addAttribute("player", soccerPlayerService.getPlayerOnRoster(playerId, team));
        model.addAttribute("action", action);
        model.addAttribute("permanent", permanent);
        return "confirm-roster-action";
    }

    @PostMapping("/teams/view/{id}/players/{playerId}/{action:remove|delete}")
    public String applyRosterAction(@PathVariable Integer id, @PathVariable Integer playerId,
                                    @PathVariable String action) {
        if (action.equals("delete")) {
            soccerPlayerService.deleteFromRoster(playerId, soccerTeamService.getTeamById(id));
        } else {
            soccerPlayerService.removeFromTeam(playerId, id);
        }
        return "redirect:/teams/view/" + id;
    }

    @GetMapping("/players/view/{id}")
    public String viewPlayer(@PathVariable int id, Model model){ //Views a specific player
        SoccerPlayer player = soccerPlayerService.getSoccerPlayerById(id);
        model.addAttribute("player", player);
        return "player";

    }


    @GetMapping({"/teams/create", "/teams/view/{editId}/edit"})
    public String showTeamForm(@PathVariable(required = false) Integer editId, Model model) {
        Team team = editId == null ? new Team() : soccerTeamService.getTeamById(editId);
        if (editId != null) {
            soccerTeamService.requireEditable(team);
        }
        model.addAttribute("newteam", team);
        model.addAttribute("editId", editId);
        return "create-team";
    }

    @PostMapping({"/teams/create", "/teams/view/{editId}/edit"})
    public String saveTeam(@PathVariable(required = false) Integer editId,
                           @ModelAttribute("newteam") Team newteam, BindingResult binding, Model model) {
        if (editId != null) {
            soccerTeamService.requireEditable(soccerTeamService.getTeamById(editId));
        }
        model.addAttribute("editId", editId);
        if (newteam.getName() == null || newteam.getName().isBlank()) {
            binding.rejectValue("name", "required", "Enter a team name.");
        }
        if (binding.hasErrors()) {
            return "create-team";
        }
        try {
            if (editId == null) {
                soccerTeamService.insertTeam(newteam);
            } else {
                soccerTeamService.updateTeam(editId, newteam);
            }
        } catch (ResponseStatusException exception) {
            binding.rejectValue("name", "invalid", exception.getReason());
            return "create-team";
        }
        return "redirect:/teams/view";
    }

    @GetMapping({"/players/create", "/players/view/{editId}/edit"})
    public String showPlayerForm(@PathVariable(required = false) Integer editId, Model model) {
        SoccerPlayer player = editId == null ? new SoccerPlayer() : soccerPlayerService.getSoccerPlayerById(editId);
        model.addAttribute("newplayer", player);
        preparePlayerForm(model, editId, player.getPosition());
        return createPlayerForm(model);
    }

    @PostMapping({"/players/create", "/players/view/{editId}/edit"})
    public String savePlayer(@PathVariable(required = false) Integer editId,
                             @ModelAttribute("newplayer") SoccerPlayer newplayer, BindingResult binding,
                             @RequestParam(name = "team", required = false) String submittedTeam, Model model) {
        String currentPosition = editId == null ? null : soccerPlayerService.getSoccerPlayerById(editId).getPosition();
        preparePlayerForm(model, editId, currentPosition);
        String position = newplayer.getPosition();
        if (position == null || position.isBlank() ||
                (!SoccerPlayer.POSITIONS.contains(position) && !position.equals(currentPosition))) {
            binding.rejectValue("position", "invalid", "Choose GK, DEF, MID, or ATT.");
        }
        if (editId != null && newplayer.getAge() == null && !binding.hasFieldErrors("age")) {
            binding.rejectValue("age", "required", "Enter the player's age.");
        }
        if (submittedTeam != null && !submittedTeam.isBlank() && newplayer.getTeam() == null
                && !binding.hasFieldErrors("team")) {
            binding.rejectValue("team", "invalid", "Choose an existing team.");
        }
        if (binding.hasErrors()) {
            return createPlayerForm(model);
        }
        try {
            if (editId == null) {
                soccerPlayerService.insertSoccerPlayer(newplayer);
            } else {
                soccerPlayerService.updatePlayerFromForm(editId, newplayer);
            }
        } catch (ResponseStatusException exception) {
            binding.reject("invalid", exception.getReason());
            return createPlayerForm(model);
        }
        return "redirect:/players/view";
    }

    private void preparePlayerForm(Model model, Integer editId, String currentPosition) {
        model.addAttribute("editId", editId);
        if (currentPosition != null && !currentPosition.isBlank() && !SoccerPlayer.POSITIONS.contains(currentPosition)) {
            model.addAttribute("legacyPosition", currentPosition);
        }
    }

    private String createPlayerForm(Model model) {
        model.addAttribute("allTeams", soccerTeamService.getAllTeams());
        model.addAttribute("positions", SoccerPlayer.POSITIONS);
        return "create-player";
    }


    @GetMapping("/teams/delete")
    public String redirectToTeamDirectory() {
        return "redirect:/teams/view";
    }

    @GetMapping("/teams/view/{id}/delete")
    public String showDeleteTeamForm(@PathVariable Integer id, Model model) {
        Team team = soccerTeamService.getTeamById(id);
        soccerTeamService.requireEditable(team);
        model.addAttribute("team", team);
        return "delete-team";
    }

    @PostMapping("/teams/delete")
    public String deleteTeam(@RequestParam("teamId") Integer id) {
        soccerTeamService.removeTeam(id);
        return "redirect:/teams/view";
    }

    @GetMapping("/players/delete")
    public String redirectToPlayerDirectory() {
        return "redirect:/players/view";
    }

    @GetMapping("/players/view/{id}/delete")
    public String showDeletePlayerForm(@PathVariable Integer id, Model model) {
        model.addAttribute("player", soccerPlayerService.getSoccerPlayerById(id));
        return "delete-player";
    }

    @PostMapping("/players/delete")
    public String deletePlayer(@RequestParam("playerId") Integer id) {
        soccerPlayerService.removeSoccerPlayer(id);
        return "redirect:/players/view";
    }


    @GetMapping("team/delete/{id}")
    public String showDeleteFromTeamForm(@PathVariable Integer id, Model model) {
        Team team = soccerTeamService.getTeamById(id);
        soccerTeamService.requireEditable(team);
        model.addAttribute("players", soccerPlayerService.getPlayersByTeamId(id));
        model.addAttribute("team", team);
        return "delete-from-team";
    }

    @PostMapping("team/delete/{id}")
    public String deleteFromTeam(@PathVariable Integer id, @RequestParam("playerId") Integer playerId) {
        soccerPlayerService.removeFromTeam(playerId, id);
        return "redirect:/teams/view/" + id;
    }

    @GetMapping("team/add/{id}")
    public String showAddToTeamForm(@PathVariable Integer id, Model model) {
        Team team = soccerTeamService.getTeamById(id);
        soccerTeamService.requireEditable(team);
        List<SoccerPlayer> allPlayers = soccerPlayerService.getPlayersNotInTeam(team);

        model.addAttribute("team", team);
        model.addAttribute("allPlayers", allPlayers);
        return "add-player";
    }

    @PostMapping("team/add/{id}")
    public String addToTeam(@PathVariable Integer id, @RequestParam("playerId") Integer playerId) {
        soccerPlayerService.assignToTeam(playerId, id);
        return "redirect:/teams/view/" + id;
    }

}
