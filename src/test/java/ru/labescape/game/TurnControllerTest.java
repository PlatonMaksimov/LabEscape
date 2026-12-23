package ru.labescape.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static ru.labescape.game.Action.*;
import static ru.labescape.game.GameState.Status.*;

class TurnControllerTest {
    @Test
    void wallAndLockedExitDoNotSpendATurn() {
        var level = level("#ESK.P#");
        var controller = new TurnController(level);
        var start = GameState.start(level);
        assertSame(start, controller.play(start, UP).state());
        assertSame(start, controller.play(start, LEFT).state());
    }

    @Test
    void patrolMovesOnWaitAndReversesAtWall() {
        var level = level("#PS.K.E#");
        var moved = step(level, GameState.start(level), RIGHT);
        assertEquals(1, moved.turns());
        assertEquals(List.of(new Guard(Guard.Type.PATROL, new Position(1, 2), RIGHT)), moved.guards());

        var waited = step(level, moved, WAIT);
        assertEquals(moved.player(), waited.player());
        assertEquals(2, waited.turns());
        assertEquals(LOST, waited.status());
    }

    @Test
    void hunterPrefersUpWhenTwoMovesGetEquallyClose() {
        var level = new Level("Тест", "", "#######", "#S.K.E#", "#..H..#", "#######");
        var state = step(level, GameState.start(level), WAIT);
        assertEquals(new Position(1, 3), state.guards().getFirst().position());
    }

    @Test
    void enteringGuardCellLosesBeforeGuardCanMove() {
        var level = level("#SP..KE#");
        var lost = step(level, GameState.start(level), RIGHT);
        assertEquals(LOST, lost.status());
        assertEquals(1, lost.turns());
        assertEquals(lost.player(), lost.guards().getFirst().position());
        assertSame(lost, step(level, lost, WAIT));
    }

    @Test
    void trapIsSafeForPlayerAndDisablesGuardEnteringSameCell() {
        var level = level("#STH.KE#");
        var start = GameState.start(level);
        var moved = step(level, start, RIGHT);
        assertEquals(PLAYING, moved.status());
        assertTrue(moved.guards().isEmpty());
        assertTrue(moved.spentTraps().contains(new Position(1, 2)));
        assertEquals(1, start.guards().size());
        assertTrue(start.spentTraps().isEmpty());
    }

    @Test
    void secondRobotSurvivesOnSpentTrap() {
        var level = level("#STHHKE#");
        var moved = step(level, GameState.start(level), RIGHT);
        var caught = step(level, moved, WAIT);
        assertEquals(LOST, caught.status());
        assertEquals(1, caught.spentTraps().size());
        assertEquals(1, caught.guards().size());
    }

    @Test
    void gettingKeyAndReachingExitWinsBeforeRobotsMove() {
        var level = new Level("Тест", "", "#######", "#SKE#.#", "###.H.#", "#######");
        var keyed = step(level, GameState.start(level), RIGHT);
        assertTrue(keyed.hasKey());
        assertEquals(new Position(2, 3), keyed.guards().getFirst().position());
        var won = step(level, keyed, RIGHT);
        assertEquals(WON, won.status());
        assertEquals(keyed.guards(), won.guards());
        assertSame(won, step(level, won, LEFT));
    }

    @ParameterizedTest
    @CsvSource({
            "0, RRD....DRRRRU..DRRDDDRR, 23, 0",
            "1, RRDDLLRRRRRRUURRRR, 18, 1",
            "2, RRDDLLRRRRRRDDRRD..URRUUUU, 26, 1"
    })
    void campaignLevelsHaveWorkingRoutes(int index, String route, int turns, int traps) {
        var level = Levels.ALL.get(index);
        var state = GameState.start(level);
        for (char move : route.toCharArray()) {
            state = step(level, state, Action.values()["URDL.".indexOf(move)]);
        }
        assertEquals(WON, state.status());
        assertTrue(state.hasKey());
        assertEquals(turns, state.turns());
        assertEquals(traps, state.spentTraps().size());
    }

    private static GameState step(Level level, GameState state, Action action) {
        return new TurnController(level).play(state, action).state();
    }

    private static Level level(String row) {
        String wall = "#".repeat(row.length());
        return new Level("Тест", "", wall, row, wall);
    }
}
