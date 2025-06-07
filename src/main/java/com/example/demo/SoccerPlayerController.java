package com.example.demo;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/data")
public class SoccerPlayerController {

    private final SoccerPlayerService soccerPlayerService;

    public SoccerPlayerController(SoccerPlayerService soccerPlayerService) {
        this.soccerPlayerService = soccerPlayerService;
    }


    @GetMapping
    public List<SoccerPlayer> getSoccerPlayers() {
        return soccerPlayerService.getAllSoccerPlayers();
    }

    @GetMapping("/{id}")
    public SoccerPlayer getSoccerPlayerById(@PathVariable Integer id) {
        return soccerPlayerService.getSoccerPlayerById(id);
    }

    @PostMapping
    public void addSoccerPlayer(@RequestBody SoccerPlayer soccerPlayer) {
        soccerPlayerService.insertSoccerPlayer(soccerPlayer);
    }

    @DeleteMapping("{id}")
    public void deleteSoccerPlayer(@PathVariable Integer id) {
        soccerPlayerService.removeSoccerPlayer(id);
    }

    @PatchMapping("{id}")
    public void updateSoccerPlayer(@PathVariable Integer id, @RequestBody SoccerPlayer soccerPlayer){
        soccerPlayerService.updateSoccerPlayer(id, soccerPlayer);

    }

}
