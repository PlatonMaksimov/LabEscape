package ru.labescape.game;

import java.util.EnumSet;
import java.util.Set;
import java.util.Properties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

/** Постоянный прогресс. Состояние текущей экспедиции сюда не входит. */
public final class Profile {
    private static final int MAX_UPGRADE = 3;
    private final EnumSet<Achievement> achievements = EnumSet.noneOf(Achievement.class);
    private final EnumSet<Skin> skins = EnumSet.of(Skin.CLASSIC);
    private int score;
    private int scanner;
    private int reactor;
    private int garden;
    private int victories;
    private int record;
    private Skin selectedSkin = Skin.CLASSIC;

    public enum Skin {
        CLASSIC("Полевой", 0, 0),
        NEON("Неон", 400, 1),
        CORAL("Коралл", 650, 2),
        VOID("Пустота", 950, 3);

        private final String title;
        private final int cost;
        private final int palette;

        Skin(String title, int cost, int palette) {
            this.title = title;
            this.cost = cost;
            this.palette = palette;
        }

        public String title() { return title; }
        public int cost() { return cost; }
        public int palette() { return palette; }
    }

    public int score() { return score; }
    public int scanner() { return scanner; }
    public int reactor() { return reactor; }
    public int garden() { return garden; }
    public int victories() { return victories; }
    public int best() { return record; }
    public Skin selectedSkin() { return selectedSkin; }
    public Set<Skin> skins() { return Set.copyOf(skins); }
    public Set<Achievement> achievements() { return Set.copyOf(achievements); }
    public boolean has(Achievement achievement) { return achievements.contains(achievement); }
    public int achievementCount() { return achievements.size(); }

    public void addScore(int amount) { score += Math.max(0, amount); }

    void complete(int amount) {
        victories++;
        record = Math.max(record, amount);
        addScore(amount);
    }

    public int upgradeCost(String kind) {
        int level = switch (kind) {
            case "scanner" -> scanner;
            case "reactor" -> reactor;
            case "garden" -> garden;
            default -> throw new IllegalArgumentException("Неизвестный модуль: " + kind);
        };
        return level >= MAX_UPGRADE ? -1 : 180 + level * 140;
    }

    public boolean upgrade(String kind) {
        int cost = upgradeCost(kind);
        if (cost < 0 || score < cost) return false;
        score -= cost;
        switch (kind) {
            case "scanner" -> scanner++;
            case "reactor" -> reactor++;
            case "garden" -> garden++;
            default -> throw new IllegalArgumentException("Неизвестный модуль: " + kind);
        }
        if (scanner > 0 && reactor > 0 && garden > 0) unlock(Achievement.ENGINEER);
        return true;
    }

    public boolean buySkin(Skin skin) {
        if (skins.contains(skin)) {
            selectedSkin = skin;
            return true;
        }
        if (score < skin.cost()) return false;
        score -= skin.cost();
        skins.add(skin);
        selectedSkin = skin;
        if (skins.size() == Skin.values().length) unlock(Achievement.COLLECTOR);
        return true;
    }

    public int unlock(Achievement achievement) {
        if (!achievements.add(achievement)) return 0;
        score += achievement.reward();
        return achievement.reward();
    }

    public static Profile load(Path file) throws IOException {
        Profile p = new Profile();
        if (!Files.exists(file)) return p;
        Properties data = new Properties();
        try (var in = Files.newInputStream(file)) {
            data.load(in);
            p.score = number(data, "points", Integer.MAX_VALUE);
            p.record = number(data, "record", Integer.MAX_VALUE);
            p.victories = number(data, "wins", Integer.MAX_VALUE);
            p.scanner = number(data, "scanner", MAX_UPGRADE);
            p.reactor = number(data, "reactor", MAX_UPGRADE);
            p.garden = number(data, "garden", MAX_UPGRADE);
            for (Skin s : Skin.values())
                if ("1".equals(data.getProperty("skin." + s))) p.skins.add(s);
            for (Achievement a : Achievement.values())
                if ("1".equals(data.getProperty("achievement." + a))) p.achievements.add(a);
            Skin selected = Skin.valueOf(data.getProperty("selected", "CLASSIC"));
            if (p.skins.contains(selected)) p.selectedSkin = selected;
        } catch (IllegalArgumentException ex) {
            throw new IOException("Повреждён профиль", ex);
        }
        return p;
    }

    private static int number(Properties data, String name, int max) {
        return Math.clamp(Integer.parseInt(data.getProperty(name, "0")), 0, max);
    }

    public void save(Path file) throws IOException {
        Properties data = new Properties();
        data.setProperty("points", Integer.toString(score));
        data.setProperty("record", Integer.toString(record));
        data.setProperty("wins", Integer.toString(victories));
        data.setProperty("scanner", Integer.toString(scanner));
        data.setProperty("reactor", Integer.toString(reactor));
        data.setProperty("garden", Integer.toString(garden));
        data.setProperty("selected", selectedSkin.name());
        for (Skin s : skins) data.setProperty("skin." + s, "1");
        for (Achievement a : achievements) data.setProperty("achievement." + a, "1");
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (var out = Files.newOutputStream(temp)) {
            data.store(out, "Lab Escape 2");
        }
        try {
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
