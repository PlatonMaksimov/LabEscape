package ru.labescape.game;

public enum Achievement {
    FIRST_STEP("Первый выход", "Пройти первый сектор", 25),
    FIVE_SECTORS("Пять из пяти", "Завершить экспедицию", 100),
    NO_SCRATCH("Чистая работа", "Завершить экспедицию без потери жизни", 150),
    TRAP_ENGINEER("Инженер ловушек", "Отключить робота ловушкой", 50),
    NIGHT_RUNNER("Ночной бегун", "Пройти пять секторов на высшей сложности", 200),
    ENGINEER("Главный инженер", "Установить все три модуля базы", 75),
    OPTIMAL("Точный расчёт", "Пройти сектор за минимум ходов", 60),
    COLLECTOR("Коллекционер", "Открыть все скины", 100);

    private final String title;
    private final String description;
    private final int reward;

    Achievement(String title, String description, int reward) {
        this.title = title;
        this.description = description;
        this.reward = reward;
    }

    public String title() { return title; }
    public String description() { return description; }
    public int reward() { return reward; }
}
