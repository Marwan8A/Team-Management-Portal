package com.example.demo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SoccerPlayerRepository extends JpaRepository<SoccerPlayer, Integer> {
    List<SoccerPlayer> findByTeamId(Integer teamId);
}
