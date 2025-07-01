package com.example.demo;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class ViewController {

    private final SoccerPlayerService soccerPlayerService;
    private final SoccerTeamService soccerTeamService;

    public ViewController(SoccerPlayerService soccerPlayerService, SoccerTeamService soccerTeamService) {
        this.soccerPlayerService = soccerPlayerService;
        this.soccerTeamService = soccerTeamService;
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

    @GetMapping("/players/view/{id}")
    public String viewPlayer(@PathVariable int id, Model model){ //Views a specific player
        SoccerPlayer player = soccerPlayerService.getSoccerPlayerById(id);
        if (player == null) {
            throw new IllegalArgumentException("Player with id " + id + " not found");
        }
        model.addAttribute("player", player);
        return "player";

    }


    @GetMapping("/teams/create")
    public String showCreateTeamForm(Model model) {
        model.addAttribute("newteam", new Team());
        return "create-team"; //separate template for the form.
    }

    @PostMapping("/teams/create")
    public String createTeam(@ModelAttribute Team newteam) {
        soccerTeamService.insertTeam(newteam);
        return "redirect:/teams/view";
    }

    @GetMapping("/players/create")
    public String showCreatePlayerForm(Model model) {
        model.addAttribute("newPlayer", new SoccerPlayer());
        model.addAttribute("allTeams", soccerTeamService.getAllTeams());
        return "create-player"; //separate template for the form.
    }

    @PostMapping("/players/create")
    public String createPlayer(@ModelAttribute SoccerPlayer newplayer) {
        soccerPlayerService.insertSoccerPlayer(newplayer);
        return "redirect:/players/view";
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
    public String showDeletePlayerForm(Model model) {
        model.addAttribute("allPlayers", soccerPlayerService.getAllSoccerPlayers());
        return "delete-player";
    }

    @PostMapping("/players/delete")
    public String deletePlayer(@RequestParam("playerId") Integer id) {
        soccerPlayerService.removeSoccerPlayer(id);
        return "redirect:/players/view";
    }


    @GetMapping("team/delete/{id}")
    public String showDeleteFromTeamForm(@PathVariable Integer id, Model model) {
        model.addAttribute("players", soccerPlayerService.getPlayersByTeamId(id));
        model.addAttribute("team", soccerTeamService.getTeamById(id));
        return "delete-from-team";
    }

    @PostMapping("team/delete/{id}")
    public String deleteFromTeam(@PathVariable Integer id, @RequestParam("playerId") Integer playerId) {
        soccerPlayerService.removeSoccerPlayer(playerId);
        return "redirect:/teams/view/" + id;
    }

    @GetMapping("team/add/{id}")
    public String showAddToTeamForm(@PathVariable Integer id, Model model) {
        Team team = soccerTeamService.getTeamById(id);
        List<SoccerPlayer> allPlayers = soccerPlayerService.getPlayersnotInTeam(team);

        model.addAttribute("team", team);
        model.addAttribute("allPlayers", allPlayers);
        return "add-player";
    }

    @PostMapping("team/add/{id}")
    public String addToTeam(@PathVariable Integer id, @RequestParam("playerId") Integer playerId) {
        Team team = soccerTeamService.getTeamById(id);
        SoccerPlayer player = soccerPlayerService.getSoccerPlayerById(playerId);

        if(player != null && team != null) {
            player.setTeam(team);
            soccerPlayerService.insertSoccerPlayer(player);
        }
        return "redirect:/teams/view/" + id;
    }

}
