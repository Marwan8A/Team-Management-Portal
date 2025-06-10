package com.example.demo;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SoccerTeamRepository extends JpaRepository<Team, Integer> {
}
