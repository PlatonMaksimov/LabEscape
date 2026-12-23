package ru.labescape.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static ru.labescape.game.Action.*;
import static ru.labescape.game.GameState.Status.*;

public final class TurnController {
    private static final List<Action> STEPS = List.of(UP, RIGHT, DOWN, LEFT);
    private final Level level;

    public TurnController(Level level) {
        this.level = level;
    }

    public record Turn(GameState state, String message) { }

    public Turn play(GameState before, Action action) {
        if (before.status() != PLAYING) {
            return new Turn(before, "");
        }
        Position player = action.from(before.player());
        if (level.tile(player) == '#') {
            return new Turn(before, "Стена. Ход не потрачен.");
        }
        if (player.equals(level.exit()) && !before.hasKey()) {
            return new Turn(before, "Шлюз закрыт: нужен пропуск. Ход не потрачен.");
        }

        int turns = before.turns() + 1;
        boolean hasKey = before.hasKey() || player.equals(level.key());
        var guards = new ArrayList<>(before.guards());
        var spent = new HashSet<>(before.spentTraps());

        if (occupied(guards, player)) {
            return new Turn(new GameState(player, hasKey, guards, spent, turns, LOST),
                    "Вы вошли в клетку робота.");
        }
        if (player.equals(level.exit())) {
            return new Turn(new GameState(player, true, guards, spent, turns, WON),
                    "Шлюз открыт. Сектор пройден!");
        }

        // Сторожевые роботы ходят в порядке, заданном картой (сверху вниз, слева направо).
        boolean trapFired = false;
        boolean caught = false;
        for (int i = 0; i < guards.size();) {
            Guard guard = guards.get(i);
            Guard next = guard.type() == Guard.Type.PATROL
                    ? patrol(guards, guard)
                    : hunt(guards, guard, player);
            if (level.tile(next.position()) == 'T' && spent.add(next.position())) {
                guards.remove(i);
                trapFired = true;
            } else {
                guards.set(i++, next);
                if (next.position().equals(player)) {
                    caught = true;
                    break;
                }
            }
        }
        String message = caught ? "Робот вас поймал."
                : trapFired && hasKey && !before.hasKey() ? "Робот отключён. Пропуск у вас!"
                : trapFired ? "Ловушка отключила робота."
                : hasKey && !before.hasKey() ? "Пропуск получен. Теперь к шлюзу."
                : action == WAIT ? "Вы пропустили ход. Охрана переместилась."
                : "Ваш ход.";
        return new Turn(new GameState(player, hasKey, guards, spent, turns, caught ? LOST : PLAYING),
                message);
    }

    private Guard patrol(List<Guard> guards, Guard guard) {
        var facing = guard.facing();
        Position target = facing.from(guard.position());
        if (blocked(guards, target)) {
            facing = facing == LEFT ? RIGHT : LEFT;
            target = facing.from(guard.position());
        }
        return new Guard(guard.type(), blocked(guards, target) ? guard.position() : target, facing);
    }

    private Guard hunt(List<Guard> guards, Guard guard, Position player) {
        var best = guard;
        int bestDistance = guard.position().distanceTo(player);
        for (Action direction : STEPS) {
            Position target = direction.from(guard.position());
            int distance = target.distanceTo(player);
            if (distance < bestDistance && !blocked(guards, target)) {
                best = new Guard(guard.type(), target, direction);
                bestDistance = distance;
            }
        }
        return best;
    }

    private boolean blocked(List<Guard> guards, Position cell) {
        return level.tile(cell) == '#' || occupied(guards, cell);
    }

    private static boolean occupied(List<Guard> guards, Position cell) {
        return guards.stream().anyMatch(guard -> guard.position().equals(cell));
    }
}
