package ru.labescape.game;

import java.util.ArrayList;
import java.util.List;

public final class Level {
    private final String name;
    private final String tip;
    private final List<String> rows;
    private final Position start;
    private final Position key;
    private final Position exit;
    private final List<Guard> guards;

    public Level(String name, String tip, String... rows) {
        if (rows.length == 0 || rows[0].isEmpty()) {
            throw new IllegalArgumentException("Карта пуста");
        }
        this.name = name;
        this.tip = tip;
        this.rows = List.of(rows);
        Position playerStart = null, keyCell = null, exitCell = null;
        var initialGuards = new ArrayList<Guard>();
        for (int row = 0; row < height(); row++) {
            if (rows[row].length() != width()) {
                throw new IllegalArgumentException("Карта должна быть прямоугольной");
            }
            for (int col = 0; col < width(); col++) {
                Position cell = new Position(row, col);
                switch (tile(cell)) {
                    case 'S' -> playerStart = unique(playerStart, cell, 'S');
                    case 'K' -> keyCell = unique(keyCell, cell, 'K');
                    case 'E' -> exitCell = unique(exitCell, cell, 'E');
                    case 'P' -> initialGuards.add(new Guard(Guard.Type.PATROL, cell, Action.LEFT));
                    case 'H' -> initialGuards.add(new Guard(Guard.Type.HUNTER, cell, Action.LEFT));
                    case '#', '.', 'T' -> { }
                    default -> throw new IllegalArgumentException("Неизвестная клетка: " + tile(cell));
                }
            }
        }
        if (playerStart == null || keyCell == null || exitCell == null) {
            throw new IllegalArgumentException("На карте нужны S, K и E");
        }
        start = playerStart;
        key = keyCell;
        exit = exitCell;
        guards = List.copyOf(initialGuards);
    }

    private static Position unique(Position previous, Position next, char symbol) {
        if (previous != null) {
            throw new IllegalArgumentException("Повтор клетки: " + symbol);
        }
        return next;
    }

    public int width() { return rows.getFirst().length(); }
    public int height() { return rows.size(); }
    public String name() { return name; }
    public String tip() { return tip; }
    public Position start() { return start; }
    public Position key() { return key; }
    public Position exit() { return exit; }
    public List<Guard> guards() { return guards; }

    public char tile(Position cell) {
        if (cell.row() < 0 || cell.row() >= height() || cell.col() < 0 || cell.col() >= width()) {
            return '#';
        }
        return rows.get(cell.row()).charAt(cell.col());
    }
}
