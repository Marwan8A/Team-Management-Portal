package com.example.demo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface AvailabilityLinkRepository extends JpaRepository<AvailabilityLink, UUID> {
    List<AvailabilityLink> findByFixtureId(Long fixtureId);

    @Query("select link.fixture.team.id from AvailabilityLink link where link.token = :token")
    Optional<Long> findTeamIdByToken(UUID token);

    void deleteByFixtureTeamIdAndPlayerId(Long teamId, Long playerId);
}
