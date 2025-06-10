package com.example.demo;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/teams")
public class SoccerTeamController {

    private SoccerTeamService soccerTeamService;

    public SoccerTeamController(SoccerTeamService soccerTeamService) {
        this.soccerTeamService = soccerTeamService;
    }

    @GetMapping
    public List<Team> getTeams() {
        return soccerTeamService.getAllTeams();
    }


    @GetMapping("/{id}")
    public Team getTeamById(@PathVariable Integer id) {
        return soccerTeamService.getTeamById(id);
    }

    @PostMapping
    public void addTeam(@RequestBody Team team) {
        soccerTeamService.insertTeam(team);
    }

    @DeleteMapping("{id}")
    public void deleteTeam(@PathVariable Integer id) {
        soccerTeamService.removeTeam(id);
    }

    @PatchMapping({"{id}"})
    public void updateTeam(@PathVariable Integer id, @RequestBody Team team) {
        soccerTeamService.updateTeam(id, team);
    }


}
