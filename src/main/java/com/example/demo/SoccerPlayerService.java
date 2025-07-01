package com.example.demo;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
@Service
public class SoccerPlayerService {

    private final SoccerTeamService soccerTeamService;
    private SoccerPlayerRepository soccerPlayerRepository;


    public SoccerPlayerService(SoccerPlayerRepository soccerPlayerRepository, SoccerTeamService soccerTeamService) {
        this.soccerPlayerRepository = soccerPlayerRepository;
        this.soccerTeamService = soccerTeamService;
    }

    public List<SoccerPlayer> getAllSoccerPlayers() {
        return soccerPlayerRepository.findAll();
    }

    public void insertSoccerPlayer(SoccerPlayer soccerPlayer) {

        if(soccerPlayer.getTeam() == null){
            soccerPlayer.setTeam(soccerTeamService.getUnspecifiedTeam());
        }

        soccerPlayerRepository.save(soccerPlayer);
    }

    public void removeSoccerPlayer(Integer id) {
        if (!soccerPlayerRepository.existsById(id)) {
            throw new IllegalArgumentException("Soccer player with id " + id + " does not exist");
        }
        soccerPlayerRepository.deleteById(id);
    }


    public SoccerPlayer getSoccerPlayerById(Integer soccerPlayerId) {
        return soccerPlayerRepository.findById(soccerPlayerId).orElseThrow(() -> new IllegalArgumentException(soccerPlayerId + "not found"));
    }


    public void updateSoccerPlayer(Integer id, SoccerPlayer updatedSoccerPlayer) {

        SoccerPlayer existingSoccerPlayer = soccerPlayerRepository.findById(id).orElseThrow(() -> new IllegalArgumentException(updatedSoccerPlayer.getId() + "not found"));

        if (updatedSoccerPlayer.getFirstName() != null) {
            existingSoccerPlayer.setFirstName(updatedSoccerPlayer.getFirstName());
        }
        if (updatedSoccerPlayer.getLastName() != null) {
            existingSoccerPlayer.setLastName(updatedSoccerPlayer.getLastName());
        }
        if (updatedSoccerPlayer.getTeam() != null) {
            existingSoccerPlayer.setTeam(updatedSoccerPlayer.getTeam());
        }
        if (updatedSoccerPlayer.getPosition() != null) {
            existingSoccerPlayer.setPosition(updatedSoccerPlayer.getPosition());
        }
        if (updatedSoccerPlayer.getAge() != null) {
            existingSoccerPlayer.setAge(updatedSoccerPlayer.getAge());
        }

        soccerPlayerRepository.save(existingSoccerPlayer);
    }

    public List<SoccerPlayer> getPlayersByTeamId(Integer teamId) {
        return soccerPlayerRepository.findByTeamId(teamId);
    }

    public List<SoccerPlayer> getPlayersnotInTeam(Team team) {
        List<SoccerPlayer> allPlayers = getAllSoccerPlayers();
        List<SoccerPlayer> notInTeam = new ArrayList<>();

        for(SoccerPlayer player: allPlayers){
            if(!player.getTeam().equals(team)){
                notInTeam.add(player);
            }
        }
        return notInTeam;
    }
}