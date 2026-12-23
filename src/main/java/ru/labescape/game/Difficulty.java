package ru.labescape.game;

public enum Difficulty {
    RECRUIT("Новобранец", "мягкие маршруты", 1, 100),
    OPERATIVE("Оперативник", "патрули и ловушки", 2, 160),
    NIGHTMARE("Ночной режим", "максимум охраны", 3, 240);

    private final String title;
    private final String subtitle;
    private final int level;
    private final int baseScore;

    Difficulty(String title, String subtitle, int level, int baseScore) {
        this.title = title;
        this.subtitle = subtitle;
        this.level = level;
        this.baseScore = baseScore;
    }

    public String title() { return title; }
    public String subtitle() { return subtitle; }
    public int level() { return level; }
    public int baseScore() { return baseScore; }
}
