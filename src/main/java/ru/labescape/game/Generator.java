package ru.labescape.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Генерирует небольшие связные карты и сразу отбрасывает непроходимые варианты. */
public final class Generator {
    private static final int WIDTH = 13;
    private static final int HEIGHT = 8;
    private Generator() { }

    /** Сохраняем результат проверки, чтобы не искать тот же путь перед первым ходом. */
    public record Sector(Level level, int par) { }

    public static Sector generate(long seed, int difficulty, int sector) {
        if (difficulty < 1 || difficulty > 3) throw new IllegalArgumentException("difficulty 1..3");
        Random random = new Random(seed);
        if (sector < 1 || sector > 5) throw new IllegalArgumentException("sector 1..5");
        for (int attempt = 0; attempt < 22; attempt++) {
            char[][] map = base();
            carve(map, random, difficulty);
            List<Position> open = openCells(map);
            Position start = open.get(random.nextInt(open.size()));
            Position key = farthest(open, start, random);
            List<Position> exits = open.stream().filter(p -> p.distanceTo(start) >= 4).toList();
            Position exit = farthest(exits, key, random);
            if (start.equals(key) || start.equals(exit) || key.equals(exit)) continue;
            map[start.row()][start.col()] = 'S';
            map[key.row()][key.col()] = 'K';
            map[exit.row()][exit.col()] = 'E';
            placeTraps(map, open, start, key, exit, difficulty, random);
            placeGuards(map, open, start, key, exit, difficulty, sector, random);
            Level level = new Level("Случайный сектор %02d".formatted(sector), "", rows(map));
            int length = solve(level, GameState.start(level)).size();
            if (length >= 10 + difficulty * 2 + sector) return new Sector(level, length);
        }
        // Если попытки исчерпаны, берём проверенную учебную карту.
        Level fallback = Levels.ALL.get(difficulty - 1);
        return new Sector(fallback, solve(fallback, GameState.start(fallback)).size());
    }

    private static char[][] base() {
        char[][] map = new char[HEIGHT][WIDTH];
        for (int row = 0; row < HEIGHT; row++) {
            for (int col = 0; col < WIDTH; col++) map[row][col] = '#';
        }
        return map;
    }

    private static void carve(char[][] map, Random random, int difficulty) {
        ArrayDeque<Position> stack = new ArrayDeque<>();
        Position current = new Position(1, 1);
        map[current.row()][current.col()] = '.';
        stack.push(current);
        while (!stack.isEmpty()) {
            current = stack.peek();
            List<Position> choices = new ArrayList<>();
            for (int[] d : new int[][]{{0, 2}, {2, 0}, {0, -2}, {-2, 0}}) {
                Position next = new Position(current.row() + d[0], current.col() + d[1]);
                if (inside(next) && map[next.row()][next.col()] == '#') choices.add(next);
            }
            if (choices.isEmpty()) {
                stack.pop();
            } else {
                Position next = choices.get(random.nextInt(choices.size()));
                map[(current.row() + next.row()) / 2][(current.col() + next.col()) / 2] = '.';
                map[next.row()][next.col()] = '.';
                stack.push(next);
            }
        }
        // Открываем перемычки только рядом с уже доступными проходами.
        int loops = 12 + difficulty * 3;
        for (int i = 0; i < loops; i++) {
            int row = 1 + random.nextInt(HEIGHT - 2);
            int col = 1 + random.nextInt(WIDTH - 2);
            if (map[row][col] == '#' && (map[row-1][col] == '.' || map[row+1][col] == '.'
                    || map[row][col-1] == '.' || map[row][col+1] == '.')) map[row][col] = '.';
        }
    }

    private static void placeTraps(char[][] map, List<Position> cells, Position start,
                                   Position key, Position exit, int difficulty, Random random) {
        int count = difficulty == 1 ? 1 : difficulty;
        Collections.shuffle(cells, random);
        int placed = 0;
        for (Position cell : cells) {
            if (placed >= count) return;
            if (map[cell.row()][cell.col()] == '.' && cell.distanceTo(start) > 3
                    && cell.distanceTo(key) > 1 && cell.distanceTo(exit) > 1) {
                map[cell.row()][cell.col()] = 'T';
                placed++;
            }
        }
    }

    private static void placeGuards(char[][] map, List<Position> cells, Position start,
                                    Position key, Position exit, int difficulty, int sector, Random random) {
        int count = Math.min(4, difficulty + (sector >= 4 ? 1 : 0));
        Collections.shuffle(cells, random);
        int placed = 0;
        for (Position cell : cells) {
            if (placed >= count) return;
            if (map[cell.row()][cell.col()] == '.' && cell.distanceTo(start) > 5
                    && cell.distanceTo(key) > 2 && cell.distanceTo(exit) > 2) {
                boolean horizontal = map[cell.row()][cell.col()-1] != '#' || map[cell.row()][cell.col()+1] != '#';
                if (placed % 2 == 0 && !horizontal) continue;
                map[cell.row()][cell.col()] = placed++ % 2 == 0 ? 'P' : 'H';
            }
        }
    }

    private static Position farthest(List<Position> cells, Position origin, Random random) {
        int max = cells.stream().mapToInt(origin::distanceTo).max().orElse(2);
        List<Position> options = cells.stream().filter(cell -> origin.distanceTo(cell) >= max - 2).toList();
        return options.get(random.nextInt(options.size()));
    }

    private static List<Position> openCells(char[][] map) {
        List<Position> result = new ArrayList<>();
        for (int row = 1; row < HEIGHT - 1; row++) {
            for (int col = 1; col < WIDTH - 1; col++) {
                if (map[row][col] == '.') result.add(new Position(row, col));
            }
        }
        return result;
    }

    private static boolean inside(Position cell) {
        return cell.row() > 0 && cell.row() < HEIGHT - 1 && cell.col() > 0 && cell.col() < WIDTH - 1;
    }

    private static String[] rows(char[][] map) {
        String[] rows = new String[HEIGHT];
        for (int row = 0; row < HEIGHT; row++) rows[row] = new String(map[row]);
        return rows;
    }

    /** BFS с ограничением состояния; используется для валидации и для тестов генератора. */
    public static List<Action> solve(Level level, GameState start) {
        record Node(GameState state, Node previous, Action action) { }
        record Key(Position player, boolean key, List<Guard> guards, Set<Position> traps) { }
        ArrayDeque<Node> queue = new ArrayDeque<>();
        Set<Key> seen = new HashSet<>();
        TurnController controller = new TurnController(level);
        queue.add(new Node(start, null, null));
        seen.add(new Key(start.player(), start.hasKey(), start.guards(), start.spentTraps()));
        while (!queue.isEmpty() && seen.size() < 6500) {
            Node node = queue.remove();
            GameState state = node.state();
            if (state.status() == GameState.Status.WON) {
                List<Action> path = new ArrayList<>();
                for (Node n = node; n.previous() != null; n = n.previous()) path.add(n.action());
                Collections.reverse(path);
                return path;
            }
            for (Action action : Action.values()) {
                GameState next = controller.play(state, action).state();
                if (next == state || next.status() == GameState.Status.LOST) continue;
                Key key = new Key(next.player(), next.hasKey(), next.guards(), next.spentTraps());
                if (seen.add(key)) {
                    queue.add(new Node(next, node, action));
                }
            }
        }
        return List.of();
    }
}
