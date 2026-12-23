package ru.labescape.game;

import java.util.List;
import java.util.Random;

/** Пять заранее подготовленных карт, две общие жизни. Очки за маршрут выдаются на финише. */
public final class Expedition {
    public static final int LENGTH = 5;
    private final Profile profile;
    private final Difficulty difficulty;
    private final Generator.Sector[] sectors = new Generator.Sector[LENGTH];
    private int index, runScore, lastReward, extraTurns, hints;
    private int lives = 2;
    private GameState state;
    private TurnController controller;

    public Expedition(Profile profile, Difficulty difficulty, long seed) {
        this.profile = profile;
        this.difficulty = difficulty;
        var random = new Random(seed);
        for (int i = 0; i < LENGTH; i++) {
            sectors[i] = Generator.generate(random.nextLong(), difficulty.level(), i + 1);
            if (sectors[i].par() == 0) throw new IllegalStateException("Нет маршрута");
        }
        loadSector();
    }

    public Difficulty difficulty() { return difficulty; }
    public int sector() { return index + 1; }
    public int lives() { return lives; }
    public int runScore() { return runScore; }
    public int lastReward() { return lastReward; }
    public Level level() { return sectors[index].level(); }
    public GameState state() { return state; }
    public int par() { return sectors[index].par(); }
    public int turns() { return extraTurns + state.turns(); }
    public int hints() { return hints; }
    public boolean won() { return sector() == LENGTH && state.status() == GameState.Status.WON; }
    public boolean isOver() { return lives == 0 || won(); }

    public TurnController.Turn play(Action action) {
        if (state.status() != GameState.Status.PLAYING) return new TurnController.Turn(state, "");
        var turn = controller.play(state, action);
        if (turn.state() == state) return turn;
        if (turn.state().spentTraps().size() > state.spentTraps().size())
            profile.unlock(Achievement.TRAP_ENGINEER);
        state = turn.state();
        if (state.status() == GameState.Status.LOST) {
            lives--;
            return new TurnController.Turn(state, lives > 0
                    ? "Робот вас поймал. Осталась одна жизнь." : "Обе жизни потрачены.");
        }
        if (state.status() == GameState.Status.WON) {
            int precision = Math.max(0, 100 - (turns() - par()) * 5);
            int bonus = lives == 2 ? 25 * profile.garden() : 0;
            lastReward = (difficulty.baseScore() + precision + bonus) * (100 + 10 * profile.reactor()) / 100;
            runScore += lastReward;
            profile.unlock(Achievement.FIRST_STEP);
            if (turns() == par()) profile.unlock(Achievement.OPTIMAL);
            if (won()) {
                profile.complete(runScore);
                profile.unlock(Achievement.FIVE_SECTORS);
                if (lives == 2) profile.unlock(Achievement.NO_SCRATCH);
                if (difficulty == Difficulty.NIGHTMARE) profile.unlock(Achievement.NIGHT_RUNNER);
            }
        }
        return turn;
    }

    /** Возврат после поражения или добровольный перезапуск за одну жизнь. */
    public void retry() {
        if (isOver() || state.status() == GameState.Status.WON) return;
        if (state.status() == GameState.Status.PLAYING) {
            if (lives <= 1) return;
            lives--;
        }
        extraTurns += state.turns();
        state = GameState.start(level());
    }

    public void nextSector() {
        if (state.status() != GameState.Status.WON || isOver()) return;
        index++;
        loadSector();
    }

    public String hint() {
        if (state.status() != GameState.Status.PLAYING || hints == 0) return "Нет зарядов сканера.";
        List<Action> path = Generator.solve(level(), state);
        if (path.isEmpty()) return "Путь не найден. Заряд сохранён.";
        hints--;
        return "Сканер: " + switch (path.getFirst()) {
            case RIGHT -> "вправо";
            case LEFT -> "влево";
            case UP -> "вверх";
            case DOWN -> "вниз";
            case WAIT -> "подождите";
        } + ". Ходов до шлюза: " + path.size() + ".";
    }

    private void loadSector() {
        hints = profile.scanner();
        extraTurns = 0;
        lastReward = 0;
        state = GameState.start(level());
        controller = new TurnController(level());
    }
}
