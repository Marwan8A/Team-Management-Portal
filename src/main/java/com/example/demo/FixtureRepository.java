package com.example.demo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface FixtureRepository extends JpaRepository<Fixture, Long> {
    List<Fixture> findByTeamIdOrderByKickoffAscIdAsc(Long teamId);

    Optional<Fixture> findByIdAndTeamId(Long id, Long teamId);
}
