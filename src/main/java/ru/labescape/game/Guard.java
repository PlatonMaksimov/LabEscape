package ru.labescape.game;

public record Guard(Type type, Position position, Action facing) {
    public enum Type { PATROL, HUNTER }
}
