package com.example.demo;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

import java.util.List;

@Controller
public class ViewController {
    private static final List<String> PLAYER_POSITIONS = List.of("GK", "DEF", "MID", "ATT");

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
    public String viewPlayers(Model model) { //Views all players
        model.addAttribute("players", soccerPlayerService.getAllSoccerPlayers());
        return "players"; //calls main->resources->templates->players.html
    }

    @GetMapping("/teams/view")
    public String viewTeams(Model model) { //Views all teams
        model.addAttribute("teams", soccerTeamService.getAllTeams());
        return "teams"; //calls main->resources->templates->teams.html
    }

    @GetMapping("/teams/view/{id}")
    public String viewTeam(@PathVariable int id, Model model) { //Views a specific team
        model.addAttribute("team", soccerTeamService.getTeamById(id));
        return "team"; // calls main->resources->templates->team.html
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


    @GetMapping("/teams/create")
    public String showCreateTeamForm(Model model) {
        model.addAttribute("newteam", new Team());
        return "create-team"; //separate template for the form.
    }

    @PostMapping("/teams/create")
    public String createTeam(@ModelAttribute("newteam") Team newteam, BindingResult binding) {
        if (binding.hasErrors()) {
            return "create-team";
        }
        try {
            soccerTeamService.insertTeam(newteam);
        } catch (ResponseStatusException exception) {
            binding.rejectValue("name", "invalid", exception.getReason());
            return "create-team";
        }
        return "redirect:/teams/view";
    }

    @GetMapping("/players/create")
    public String showCreatePlayerForm(Model model) {
        model.addAttribute("newplayer", new SoccerPlayer());
        return createPlayerForm(model);
    }

    @PostMapping("/players/create")
    public String createPlayer(@ModelAttribute("newplayer") SoccerPlayer newplayer, BindingResult binding, Model model) {
        String position = newplayer.getPosition();
        if (position == null || !PLAYER_POSITIONS.contains(position)) {
            binding.rejectValue("position", "invalid", "Choose GK, DEF, MID, or ATT.");
        }
        if (binding.hasErrors()) {
            return createPlayerForm(model);
        }
        try {
            soccerPlayerService.insertSoccerPlayer(newplayer);
        } catch (ResponseStatusException exception) {
            binding.reject("invalid", exception.getReason());
            return createPlayerForm(model);
        }
        return "redirect:/players/view";
    }

    private String createPlayerForm(Model model) {
        model.addAttribute("allTeams", soccerTeamService.getAllTeams());
        model.addAttribute("positions", PLAYER_POSITIONS);
        return "create-player";
    }


    @GetMapping("/teams/delete")
    public String showDeleteTeamsForm(Model model) {
        model.addAttribute("allTeams", soccerTeamService.getAllTeams());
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
