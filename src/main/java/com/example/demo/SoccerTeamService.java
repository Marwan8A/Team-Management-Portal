package com.example.demo;

import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SoccerTeamService {

    private SoccerTeamRepository soccerTeamRepository;

    public SoccerTeamService(SoccerTeamRepository soccerTeamRepository) {
        this.soccerTeamRepository = soccerTeamRepository;
    }

    public List<Team> getAllTeams() { return soccerTeamRepository.findAll(); }

    public Team getTeamById(Integer id) {
        return soccerTeamRepository.findById(id).orElseThrow(() -> new IllegalArgumentException(id + "not found"));
    }


    public void insertTeam(Team team) { soccerTeamRepository.save(team); }

    public void removeTeam(Integer id) {soccerTeamRepository.deleteById(id); }

    public void updateTeam(Integer id, Team updatedTeam) {
        Team existingTeam = soccerTeamRepository.findById(id).orElseThrow(() -> new IllegalArgumentException(updatedTeam.getId() + "not found"));

        if(updatedTeam.getName() != null) {
            existingTeam.setName(updatedTeam.getName());
        }
        soccerTeamRepository.save(existingTeam);
    }


    public Team getUnspecifiedTeam() {
        return soccerTeamRepository.findByName("Unspecified")
                .orElseThrow(() -> new IllegalStateException("Default 'Unspecified' team not found"));
    }

    @PostConstruct
    public void ensureUnspecifiedTeamExists() {
        if(soccerTeamRepository.findByName("Unspecified").isEmpty()) {
            Team team = new Team();
            team.setName("Unspecified");
            soccerTeamRepository.save(team);
        }
    }


}

