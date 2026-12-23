package ru.labescape.game;

public enum Action {
    UP(-1, 0), RIGHT(0, 1), DOWN(1, 0), LEFT(0, -1), WAIT(0, 0);

    private final int rowDelta;
    private final int colDelta;

    Action(int rowDelta, int colDelta) {
        this.rowDelta = rowDelta;
        this.colDelta = colDelta;
    }

    public Position from(Position position) {
        return new Position(position.row() + rowDelta, position.col() + colDelta);
    }
}
