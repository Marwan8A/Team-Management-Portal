package com.example.demo;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {

    private final SoccerPlayerService soccerPlayerService;
    private final SoccerTeamService soccerTeamService;

    public ViewController(SoccerPlayerService soccerPlayerService, SoccerTeamService soccerTeamService) {
        this.soccerPlayerService = soccerPlayerService;
        this.soccerTeamService = soccerTeamService;
    }

    @GetMapping("/players/view")
    public String viewPlayers(Model model) {
        model.addAttribute("players", soccerPlayerService.getAllSoccerPlayers());
        return "players"; //calls main->resources->templates->players.html
    }

    @GetMapping("/teams/view")
    public String viewTeams(Model model) {
        model.addAttribute("teams", soccerTeamService.getAllTeams());
        return "teams"; //calls main->resources->templates->teams.html
    }

}
