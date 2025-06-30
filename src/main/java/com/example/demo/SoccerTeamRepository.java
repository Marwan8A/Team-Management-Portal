package com.example.demo;

import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;

public interface SoccerTeamRepository extends JpaRepository<Team, Integer> {
    Optional<Team> findByName(String name);

}
