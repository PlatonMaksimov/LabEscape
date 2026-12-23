package ru.labescape.game;

public record Position(int row, int col) {
    public int distanceTo(Position other) {
        return Math.abs(row - other.row) + Math.abs(col - other.col);
    }
}
