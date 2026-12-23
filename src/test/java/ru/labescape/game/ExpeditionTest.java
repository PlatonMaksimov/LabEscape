package ru.labescape.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ExpeditionTest {
    @Test void voluntaryRetryCostsLifeAndExtraTurnsReduceScore() {
        var run = new Expedition(new Profile(), Difficulty.RECRUIT, 59);
        run.play(Action.WAIT);
        run.retry();
        assertEquals(1, run.lives());
        assertEquals(1, run.turns());
        run.retry();
        assertEquals(1, run.lives());
        solve(run);
        assertEquals(195, run.lastReward());
        run.nextSector();
        assertEquals(1, run.lives());
        assertEquals(0, run.turns());
    }

    @Test void generatedMapsAreVariedAndPlayable() {
        for (int difficulty = 1; difficulty <= 3; difficulty++) {
            Set<String> layouts = new HashSet<>();
            for (int i = 0; i < 20; i++) {
                var sector = Generator.generate(7811L + i, difficulty, i % 5 + 1);
                Level level = sector.level();
                GameState state = GameState.start(level);
                StringBuilder layout = new StringBuilder();
                for (int r = 0; r < level.height(); r++)
                    for (int c = 0; c < level.width(); c++) layout.append(level.tile(new Position(r,c)));
                layouts.add(layout.toString());
                var controller = new TurnController(level);
                for (Action action : Generator.solve(level, state)) state = controller.play(state,action).state();
                assertEquals(GameState.Status.WON, state.status());
                assertEquals(state.turns(), sector.par());
            }
            assertTrue(layouts.size() >= 18, "Слишком много повторов: " + layouts.size());
        }
    }

    @Test void fiveSectorsPayOnlyOnce() {
        var p = new Profile();
        var run = new Expedition(p, Difficulty.NIGHTMARE, 42);
        for (int i = 1; i <= 5; i++) {
            assertEquals(i,run.sector());
            solve(run);
            assertEquals(340,run.lastReward());
            int expected = p.achievements().stream().mapToInt(Achievement::reward).sum();
            assertEquals(expected + (i < 5 ? 0 : 1700), p.score());
            int balance = p.score();
            run.play(Action.WAIT);
            assertEquals(balance,p.score());
            run.nextSector();
        }
        assertTrue(run.won());
        assertTrue(p.has(Achievement.NO_SCRATCH));
        assertTrue(p.has(Achievement.NIGHT_RUNNER));
        assertEquals(1,p.victories());
    }

    @Test void secondDeathEndsRunWithoutPayout() {
        var p = new Profile();
        var run = new Expedition(p,Difficulty.OPERATIVE,19);
        solve(run);
        run.nextSector();
        var level = run.level();
        lose(run);
        assertEquals(1,run.lives());
        run.play(Action.WAIT);
        assertEquals(1,run.lives());
        run.retry();
        assertSame(level,run.level());
        lose(run);
        assertEquals(0,run.lives());
        assertTrue(run.isOver());
        run.retry();
        assertEquals(GameState.Status.LOST,run.state().status());
        assertEquals(p.achievements().stream().mapToInt(Achievement::reward).sum(),p.score());
    }

    private void lose(Expedition run) {
        record Step(GameState state, List<Action> path) {}
        var queue = new ArrayDeque<Step>();
        var controller = new TurnController(run.level());
        queue.add(new Step(run.state(),List.of()));
        Set<GameState> seen = new HashSet<>();
        while (!queue.isEmpty() && seen.size() < 10000) {
            var step = queue.remove();
            if (!seen.add(step.state())) continue;
            for (Action a : Action.values()) {
                var next = controller.play(step.state(),a).state();
                if (next == step.state()) continue;
                var path = new ArrayList<>(step.path());
                path.add(a);
                if (next.status() == GameState.Status.LOST) {
                    path.forEach(run::play);
                    return;
                }
                queue.add(new Step(next,path));
            }
        }
        fail("Не найден контакт с роботом");
    }

    @Test void purchasesAndBonusesPersist(@TempDir Path dir) throws Exception {
        var p = new Profile();
        assertFalse(p.upgrade("garden"));
        assertFalse(p.buySkin(Profile.Skin.NEON));
        p.addScore(4000);
        for (String module : List.of("garden","reactor","scanner")) assertTrue(p.upgrade(module));
        assertTrue(p.has(Achievement.ENGINEER));
        assertEquals(0,p.unlock(Achievement.ENGINEER));
        for (var s : Profile.Skin.values()) assertTrue(p.buySkin(s));
        int balance = p.score();
        assertTrue(p.buySkin(Profile.Skin.CORAL));
        assertEquals(balance,p.score());
        var file = dir.resolve("профиль.properties");
        p.save(file);
        p.save(file);
        var saved = Profile.load(file);
        assertEquals(balance,saved.score());
        assertEquals(Profile.Skin.CORAL,saved.selectedSkin());
        assertEquals(p.achievements(),saved.achievements());
        assertEquals(p.skins(),saved.skins());
        var run = new Expedition(saved,Difficulty.RECRUIT,1);
        assertEquals(1,run.hints());
        run.hint();
        assertEquals(0,run.hints());
        solve(run);
        assertEquals(247,run.lastReward());
    }

    private void solve(Expedition run) {
        Generator.solve(run.level(),run.state()).forEach(run::play);
        assertEquals(GameState.Status.WON,run.state().status());
    }
}
