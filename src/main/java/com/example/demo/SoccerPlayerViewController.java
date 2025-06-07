package com.example.demo;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SoccerPlayerViewController {

    private final SoccerPlayerService soccerPlayerService;


    public SoccerPlayerViewController(SoccerPlayerService soccerPlayerService) {
        this.soccerPlayerService = soccerPlayerService;
    }

    @GetMapping("/data/view")
    public String viewPlayers(Model model) {
        model.addAttribute("players", soccerPlayerService.getAllSoccerPlayers());
        return "players";
    }

}
