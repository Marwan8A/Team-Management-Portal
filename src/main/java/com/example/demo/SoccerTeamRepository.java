package com.example.demo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface SoccerTeamRepository extends JpaRepository<Team, Integer> {
    Optional<Team> findByName(String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Team t where t.id = :id")
    Optional<Team> findForLineupUpdate(Integer id);

    @Query("select p.id from SoccerPlayer p where p.team.id = :id")
    List<Long> findRosterIds(Integer id);

}
