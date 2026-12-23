package ru.labescape.game;

import java.util.List;
import java.util.Set;

public record GameState(Position player, boolean hasKey, List<Guard> guards,
                        Set<Position> spentTraps, int turns, Status status) {
    public enum Status { PLAYING, WON, LOST }

    public GameState {
        guards = List.copyOf(guards);
        spentTraps = Set.copyOf(spentTraps);
    }

    public static GameState start(Level level) {
        return new GameState(level.start(), false, level.guards(), Set.of(), 0, Status.PLAYING);
    }
}
