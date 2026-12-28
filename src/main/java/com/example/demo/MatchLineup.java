package com.example.demo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

record MatchLineup(String name, Formation formation, Map<String, String> starters, List<String> substitutes) {
    static MatchLineup from(Team team, Lineup lineup) {
        if (lineup == null) {
            return new MatchLineup("No lineup selected", Formation.FOUR_THREE_THREE, Map.of(), List.of());
        }
        Map<Long, SoccerPlayer> roster = new LinkedHashMap<>();
        team.getPlayers().forEach(player -> roster.put(player.getId(), player));
        Map<String, String> starters = new LinkedHashMap<>();
        for (String slot : lineup.formation().positions()) {
            SoccerPlayer player = roster.get(lineup.starters().get(slot));
            if (player != null) {
                starters.put(slot, playerName(player));
            }
        }
        List<String> substitutes = roster.values().stream()
                .filter(player -> lineup.bench().contains(player.getId()))
                .map(player -> playerName(player) + (player.getPosition() == null || player.getPosition().isBlank()
                        ? "" : " · " + player.getPosition())).toList();
        return new MatchLineup(lineup.getName(), lineup.formation(), starters, substitutes);
    }

    static String playerName(SoccerPlayer player) {
        return (Objects.toString(player.getFirstName(), "") + " " + Objects.toString(player.getLastName(), "")).strip();
    }
}
