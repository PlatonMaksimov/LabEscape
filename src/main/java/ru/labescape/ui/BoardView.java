package ru.labescape.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import ru.labescape.game.Action;
import ru.labescape.game.GameState;
import ru.labescape.game.Guard;
import ru.labescape.game.Level;
import ru.labescape.game.Position;

final class BoardView extends Canvas {
    // Клетка 18 × 18 логических пикселей. Масштаб целочисленный.
    private static final int SIZE = 18;
    private static final int MID = SIZE / 2;
    private final int scale;
    private final GraphicsContext g = getGraphicsContext2D();

    BoardView(int scale) {
        this.scale = scale;
        g.scale(scale, scale);
    }

    void render(Level level, GameState state, int skin) {
        setWidth(level.width() * SIZE * scale);
        setHeight(level.height() * SIZE * scale);
        for (int row = 0; row < level.height(); row++) {
            for (int col = 0; col < level.width(); col++) {
                Position cell = new Position(row, col);
                at(cell, () -> {
                    if (level.tile(cell) == '#') wall(level, cell);
                    else floor(level, cell, state);
                });
            }
        }
        for (Guard guard : state.guards()) {
            if (!guard.position().equals(state.player())) {
                at(guard.position(), () -> robot(guard));
            }
        }
        at(state.player(), () -> {
            boolean caught = state.status() == GameState.Status.LOST;
            corners(caught ? "#ff506e" : "#7cffe9");
            box("#2b405d", 2, 15, 14, 2);
            Sprite.PLAYER.draw(g, MID, MID, 1, skin);
            if (caught) {
                box("#ff3856", 6, 5, 6, 2);
                box("#ffb189", 7, 5, 3, 1);
            }
        });
    }

    private void at(Position cell, Runnable draw) {
        g.save();
        g.translate(cell.col() * SIZE, cell.row() * SIZE);
        draw.run();
        g.restore();
    }

    private void floor(Level level, Position cell, GameState state) {
        box("#425775", 0, 0, 18, 18);
        box("#91a9bd", 0, 0, 17, 17);
        box("#748da9", 1, 1, 16, 16);
        box("#647e9d", 15, 15, 1, 1);
        box("#647e9d", 2, 2, 1, 1);
        if (level.tile(Action.UP.from(cell)) == '#') {
            box("#435774", 0, 0, 18, 2);
            box("#5a7192", 0, 2, 17, 1);
        }
        if (level.tile(Action.LEFT.from(cell)) == '#') box("#536b8b", 0, 0, 2, 17);
        switch (level.tile(cell)) {
            case 'K' -> {
                if (!state.hasKey()) {
                    box("#56607b", 3, 13, 12, 2);
                    Sprite.CARD.draw(g, MID, 8, 1);
                    box("#fff7a6", 14, 1, 1, 3);
                    box("#fff7a6", 13, 2, 3, 1);
                }
            }
            case 'E' -> {
                Sprite.DOOR.draw(g, MID, MID, 1);
                box(state.hasKey() ? "#adff62" : "#ff506e", 5, 2, 8, 1);
                if (state.hasKey()) {
                    box("#123b3c", 5, 4, 8, 10);
                    for (int i = 0; i < 3; i++) box("#a1ff90", 8 - i, 6 + i, 2 + i * 2, 1);
                    box("#a1ff90", 8, 9, 2, 3);
                }
            }
            case 'T' -> {
                if (state.spentTraps().contains(cell)) {
                    for (int i = 0; i < 3; i++) box("#485b73", 5, 6 + 3 * i, 8, 1);
                } else {
                    Sprite.TRAP.draw(g, MID, MID, 1);
                    corners("#ffad43");
                }
            }
        }
    }

    private void wall(Level level, Position cell) {
        boolean edge = level.tile(Action.DOWN.from(cell)) != '#';
        int height = edge ? 11 : 17;
        int pattern = (cell.col() * 7 + cell.row() * 11) % 19;
        box("#0e172e", 0, 0, 18, 18);
        box("#314361", 0, 0, 17, height);
        box("#263654", 0, 1, 17, height - 1);
        box("#1e2b49", 0, height - 2, 17, 2);
        box("#1e2b49", 15, 1, 2, height - 2);
        box("#455b78", 2, 2, 1, 1);
        box("#15223c", 14, height - 3, 1, 1);
        if (edge) {
            box("#526482", 0, height - 1, 17, 1);
            box("#182442", 0, 12, 17, 5);
            box("#2f4464", 1, 12, 1, 5);
            box("#2f4464", 15, 12, 1, 5);
            if (cell.col() % 3 == 1) {
                box("#16768f", 3, 12, 11, 3);
                box("#71e8ed", 4, 13, 9, 1);
            }
        }
        if (pattern < 3) {
            // Вентиляционная решётка.
            for (int y = 3; y < height - 3; y += 3) {
                box("#131e39", 4, y, 9, 2);
                box("#405471", 4, y + 2, 9, 1);
            }
        } else if (!edge && pattern >= 15) {
            box("#101c35", 3, 3, 11, 10);
            box("#384967", 4, 4, 9, 6);
            box("#1b2a46", 5, 5, 7, 4);
            box("#69c7d2", 5, 11, 2, 1);
            box("#ec9870", 8, 11, 1, 1);
            box("#42617b", 6, 6, 3, 1);
        }
        // Кабель вдоль внешней границы лаборатории.
        if (cell.row() == 0 || cell.row() == level.height() - 1) {
            int y = cell.row() == 0 ? 2 : 10;
            box("#101a30", 0, y, 18, 5);
            box("#435471", 0, y + 1, 18, 1);
            box("#2c4261", 0, y + 2, 18, 2);
            box("#16243b", 7, y - 1, 4, 7);
            box("#5c718b", 8, y - 1, 2, 2);
            box("#384f70", 8, y + 1, 2, 4);
        }
    }

    private void robot(Guard guard) {
        box("#445372", 3, 15, 12, 2);
        if (guard.type() == Guard.Type.HUNTER) {
            Sprite.HUNTER.draw(g, MID, MID, 1);
        } else {
            boolean left = guard.facing() == Action.LEFT;
            Sprite.PATROL.draw(g, left ? 10 : 8, MID, 1);
            for (int i = 0; i < 4; i++) {
                int x = left ? i : 17 - i;
                box("#311e58", x, 8 - i, 1, 2 * i + 2);
                box("#ffe2ff", x, 8 - i, 1, 2);
                box("#ffe2ff", x, 8 + i, 1, 2);
            }
        }
    }

    private void corners(String color) {
        for (int x : new int[]{0, 17}) {
            for (int y : new int[]{0, 17}) {
                box(color, x == 0 ? 0 : 14, y, 4, 1);
                box(color, x, y == 0 ? 0 : 14, 1, 4);
            }
        }
    }

    private void box(String color, int x, int y, int w, int h) {
        g.setFill(Color.web(color));
        g.fillRect(x, y, w, h);
    }
}
