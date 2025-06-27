package com.example.demo;

import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class SoccerPlayerService {

    private SoccerPlayerRepository soccerPlayerRepository;


    public SoccerPlayerService(SoccerPlayerRepository soccerPlayerRepository) {
        this.soccerPlayerRepository = soccerPlayerRepository;
    }

    public List<SoccerPlayer> getAllSoccerPlayers() {
        return soccerPlayerRepository.findAll();
    }

    public void insertSoccerPlayer(SoccerPlayer soccerPlayer) {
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
}