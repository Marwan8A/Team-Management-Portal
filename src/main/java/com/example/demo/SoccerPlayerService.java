package com.example.demo;

import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class SoccerPlayerService {

    private SoccerPlayerRepository soccerPlayerRepository;


    public SoccerPlayerService(SoccerPlayerRepository soccerPlayerRepository) {
        this.soccerPlayerRepository = soccerPlayerRepository;
    }

    public List<SoccerPlayer> getAllSoccerPlayers() {return soccerPlayerRepository.findAll();}

    public void insertSoccerPlayer(SoccerPlayer soccerPlayer) {
        soccerPlayerRepository.save(soccerPlayer);
    }


    public SoccerPlayer getSoccerPlayerById(Integer soccerPlayerId) {
        return soccerPlayerRepository.findById(soccerPlayerId).orElseThrow(() -> new IllegalArgumentException(soccerPlayerId + "not found"));
    }

}
