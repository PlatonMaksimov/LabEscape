package ru.labescape.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.transform.Scale;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;
import ru.labescape.audio.Soundtrack;
import ru.labescape.audio.Soundtrack.Cue;
import ru.labescape.game.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

import static ru.labescape.game.GameState.Status.*;

public final class Main extends Application {
    private enum Page { MENU, BASE, PORTAL, SHOP, SKINS, AWARDS, HELP, LOADING, PLAY, PAUSE, RETRY, EXIT, PRACTICE }
    private static final int WIDTH = 1080, HEIGHT = 708;
    private final Soundtrack audio = new Soundtrack();
    private final BaseView base = new BaseView();
    private final BoardView board = new BoardView(3);
    private final VBox screen = new VBox(14);
    private final StackPane body = new StackPane();
    private final Label status = label("", "status");
    private final Label wallet = label("", "counter");
    private final ToggleButton music = new ToggleButton("Музыка", Sprite.MUSIC.icon(1));
    private final ToggleButton sounds = new ToggleButton("Звуки", Sprite.SOUND.icon(1));
    private final Button full = button("На весь экран  F11", this::fullscreen);
    private final Path saveFile = Path.of(System.getProperty("labescape.save",
            Path.of(System.getProperty("user.home"), ".labescape", "profile.properties").toString()));
    private final Timeline clock = new Timeline(new KeyFrame(Duration.millis(200), e -> animate()));
    private Stage stage;
    private Page page;
    private Profile profile;
    private Expedition run;
    private Position player = new Position(5, 6);
    private int frame, request, training;
    private Level lesson;
    private GameState practice;
    private boolean saveBlocked;
    private String warning = "";
    private final Label hud = label("", "mission");
    private final Label objective = label("", "key");
    private final Label stats = label("", "tip");
    private final Button hint = button("Сканер  H", this::scan);
    private final Button advance = primary("Продолжить", this::advance);
    private final Button waitButton = button("Ждать  [Пробел]", () -> step(Action.WAIT));

    @Override public void start(Stage stage) {
        this.stage = stage;
        try {
            profile = Profile.load(saveFile);
        } catch (IOException ex) {
            profile = new Profile();
            saveBlocked = true;
            warning = "Не удалось прочитать профиль. Изменения не сохранятся.";
        }
        screen.getStyleClass().add("shell");
        screen.setMinSize(WIDTH, HEIGHT);
        screen.setPrefSize(WIDTH, HEIGHT);
        screen.setMaxSize(WIDTH, HEIGHT);
        music.setSelected(true);
        sounds.setSelected(true);
        music.setOnAction(e -> audio.setMusic(music.isSelected()));
        sounds.setOnAction(e -> { audio.setEffects(sounds.isSelected()); audio.play(Cue.STEP); });
        var title = row(12, Sprite.FLASK.icon(3), new PixelTitle(), spacer(), music, sounds, full);
        status.setMaxWidth(Double.MAX_VALUE);
        status.setId("status");
        VBox.setVgrow(body, Priority.ALWAYS);
        screen.getChildren().setAll(title, body, status);
        var bounds = Screen.getPrimary().getVisualBounds();
        double size = Math.min(1, Math.min((bounds.getWidth()-32)/WIDTH, (bounds.getHeight()-60)/HEIGHT));
        var scale = new Scale();
        screen.getTransforms().add(scale);
        var root = new StackPane(new Group(screen));
        root.setStyle("-fx-background-color:#080d19;");
        var scene = new Scene(root, WIDTH*size, HEIGHT*size);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("theme.css")).toExternalForm());
        var zoom = javafx.beans.binding.Bindings.min(scene.widthProperty().divide(WIDTH),
                scene.heightProperty().divide(HEIGHT));
        scale.xProperty().bind(zoom);
        scale.yProperty().bind(zoom);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::key);
        stage.setTitle("Побег из лаборатории");
        stage.setScene(scene);
        stage.setMinWidth(720);
        stage.setMinHeight(500);
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        stage.setFullScreenExitHint("");
        stage.fullScreenProperty().addListener((o, old, active) ->
                full.setText(active ? "В окно  F11" : "На весь экран  F11"));
        stage.getIcons().add(Sprite.FLASK.icon(4).snapshot(null, null));
        stage.setOnCloseRequest(event -> {
            if (run != null && !run.isOver()) {
                event.consume();
                confirmExit();
            }
        });
        base.setOnMouseClicked(e -> {
            if (page != Page.BASE) return;
            int x = (int) e.getX(), y = (int) e.getY();
            if (x > 272 && x < 430 && y < 180) portal();
            else if (x < 155 && y > 86 && y < 247) shop();
            else if (x > 557 && y > 86 && y < 247) skins();
            else if (x > 557 && y > 285) awards();
        });
        menu();
        stage.show();
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
        audio.start();
    }

    private void fullscreen() { stage.setFullScreen(!stage.isFullScreen()); }
    private void animate() {
        if (page == Page.BASE) {
            base.render(player, profile.selectedSkin().palette(), profile.scanner() > 0,
                    profile.reactor() > 0, profile.garden() > 0, frame++);
        }
    }

    private void show(Page page, Node content, String message) {
        this.page = page;
        status.getStyleClass().setAll("label", "status");
        body.getChildren().setAll(content);
        wallet.setText(profile.score() + " ОЧК.");
        notifyPlayer(message);
        animate();
        body.requestFocus();
    }

    private void notifyPlayer(String message) {
        status.setText(">  " + (warning.isEmpty() ? message : warning));
    }

    private void save() {
        if (saveBlocked) return;
        try {
            profile.save(saveFile);
            warning = "";
        } catch (IOException ex) {
            warning = "Не удалось сохранить профиль. Проверьте доступ к папке .labescape.";
        }
    }

    private void menu() {
        var actions = panel(label("ГЛАВНОЕ МЕНЮ", "tag"), primary("На базу    [Enter]", this::hub),
                button("Обучение", () -> train(0)), button("Как играть", this::help),
                button("Выйти", stage::close), spacer(), label("ЛУЧШИЙ ЗАБЕГ", "tag"),
                label(profile.best() + " очк.", "counter"));
        show(Page.MENU, split("СТАНЦИЯ  /  01", "Лаборатория", new TitleView(profile.selectedSkin().palette()), actions),
                "Начните с обучения или отправляйтесь на базу. Полный экран — F11.");
    }

    private void hub() {
        request++;
        run = null;
        player = new Position(5, 6);
        var actions = panel(label("ТЕРМИНАЛЫ БАЗЫ", "tag"),
                primary("Войти в портал", this::portal), button("Мастерская", this::shop),
                button("Скины", this::skins), button("Достижения", this::awards),
                label("Экспедиций пройдено: " + profile.victories(), "tip"),
                spacer(), button("Главное меню", this::menu));
        show(Page.BASE, split("БАЗА", "Станция «Контур»", base, actions),
                "Идите к порталу или терминалу стрелками / WASD. Можно также нажать на него мышью.");
    }

    private void moveBase(Action action) {
        Position next = action.from(player);
        if (next.row() < 2 || next.row() > 6 || next.col() < 1 || next.col() > 11) return;
        player = next;
        audio.play(Cue.STEP);
        animate();
        if (player.equals(new Position(2, 6))) portal();
        else if (player.equals(new Position(3, 1))) shop();
        else if (player.equals(new Position(3, 11))) skins();
        else if (player.equals(new Position(6, 11))) awards();
    }

    private void portal() {
        audio.play(Cue.KEY);
        var list = pageBox("Портал", "Выберите сложность");
        for (Difficulty d : Difficulty.values()) {
            list.getChildren().add(line(label("0" + d.level(), "counter"),
                    col(5, label(d.title(), "mission"), label(d.subtitle(), "tip")),
                    spacer(), label("от " + d.baseScore() + " очк. за сектор", "tip"),
                    primary("Начать   [" + d.level() + "]", () -> launchRun(d))));
        }
        list.getChildren().add(button("Назад на базу", this::hub));
        show(Page.PORTAL, list, "5 случайных секторов • 2 жизни на весь маршрут • награда после пятого шлюза.");
    }

    private void launchRun(Difficulty difficulty) {
        int id = ++request;
        show(Page.LOADING, panel(label("Портал запускается…", "heading"),
                label("Проверяем, что все пять секторов проходимы.", "tip"), button("Отмена", this::hub)),
                "Генерация маршрута");
        CompletableFuture.supplyAsync(() -> new Expedition(profile, difficulty, new Random().nextLong()))
                .whenComplete((result, error) -> Platform.runLater(() -> {
                    if (request != id || page != Page.LOADING) return;
                    if (error != null) {
                        portal();
                        notifyPlayer("Не удалось построить маршрут. Выберите сложность ещё раз.");
                        return;
                    }
                    run = result;
                    playPage("Найдите пропуск и доберитесь до шлюза.");
                }));
    }

    private void shop() {
        var list = pageBox("Мастерская", "Постоянные улучшения");
        list.getChildren().addAll(upgrade("scanner", "Сканер", "Ещё одна подсказка на сектор — клавиша H.", profile.scanner()),
                upgrade("reactor", "Реактор", "+10% к награде за каждый сектор.", profile.reactor()),
                upgrade("garden", "Биосад", "+25 очков за сектор, пока обе жизни целы.", profile.garden()),
                button("Назад на базу", this::hub));
        show(Page.SHOP, list, "Каждый модуль можно улучшить три раза. Установленные модули видны на базе.");
    }

    private HBox upgrade(String id, String title, String info, int rank) {
        int price = profile.upgradeCost(id);
        Button buy = button(price < 0 ? "Максимум" : "Улучшить  ·  " + price, () -> {
            int old = profile.achievementCount();
            if (!profile.upgrade(id)) { notifyPlayer("Недостаточно очков."); return; }
            audio.play(Cue.KEY);
            save();
            shop();
            notifyPlayer(title + ": уровень " + (rank + 1) + "." + newRewards(old));
        });
        buy.setDisable(price < 0);
        return line(col(4, label(title + "    " + rank + " / 3", "mission"), label(info, "tip")), spacer(), buy);
    }

    private void skins() {
        var list = pageBox("Скины", "Костюмы исследователя");
        for (Profile.Skin skin : Profile.Skin.values()) {
            Canvas avatar = new Canvas(48,48);
            Sprite.PLAYER.draw(avatar.getGraphicsContext2D(),24,24,3,skin.palette());
            boolean active = profile.selectedSkin() == skin;
            boolean owned = profile.skins().contains(skin);
            var select = button(active ? "Надет" : owned ? "Надеть" : "Купить  ·  " + skin.cost(), () -> {
                int old = profile.achievementCount();
                if (!profile.buySkin(skin)) { notifyPlayer("Недостаточно очков."); return; }
                save();
                audio.play(Cue.KEY);
                skins();
                notifyPlayer("Выбран костюм «" + skin.title() + "»." + newRewards(old));
            });
            select.setDisable(active);
            list.getChildren().add(line(avatar, label(skin.title(), "mission"), spacer(), select));
        }
        list.getChildren().add(button("Назад на базу", this::hub));
        show(Page.SKINS, list, "Костюмы меняют внешний вид на базе, в обучении и в экспедициях.");
    }

    private String newRewards(int old) {
        return old == profile.achievementCount() ? "" : " Новое достижение! Бонус начислен.";
    }

    private void awards() {
        var list = pageBox("Достижения", profile.achievementCount() + " / " + Achievement.values().length);
        for (Achievement a : Achievement.values()) {
            boolean done = profile.has(a);
            var name = label(a.title(), done ? "earned" : "legend");
            name.setPrefWidth(215);
            list.getChildren().add(row(18, name, label(a.description(), "tip"), spacer(),
                    label(done ? "Получено" : "+" + a.reward() + " очк.", done ? "earned" : "key")));
        }
        list.getChildren().add(button("Назад на базу", this::hub));
        show(Page.AWARDS, list, "Награда за каждое достижение начисляется один раз, даже если экспедиция не удалась.");
    }

    private void help() {
        var list = pageBox("Как играть", "Пошаговая экспедиция");
        list.getChildren().addAll(
                label("На базе подойдите к порталу. Выберите сложность и пройдите пять карт с двумя жизнями.", "tip"),
                legend(Sprite.CARD,"Подберите пропуск и войдите в шлюз. Стены не расходуют ход."),
                legend(Sprite.PATROL,"Патруль идёт по горизонтали и разворачивается у стены. Пробел — ждать."),
                legend(Sprite.HUNTER,"Охотник сокращает расстояние до вас. Любой контакт с роботом стоит жизни."),
                legend(Sprite.TRAP,"Ловушка отключает одного робота. Для вас она безопасна."),
                label("Быстрее пройдёте сектор — получите больше очков. За лишний ход теряете 5 из 100 бонусных очков.", "tip"),
                label("Esc — пауза или назад. F11 — полный экран. M — музыка. F — эффекты.", "tip"),
                button("Главное меню", this::menu));
        show(Page.HELP, list, "Управление: стрелки или WASD. Обучение не расходует жизни и не даёт очков.");
    }

    private void train(int index) {
        training = index;
        lesson = Levels.ALL.get(index);
        practice = GameState.start(lesson);
        playPage(lesson.tip());
    }

    private Level level() { return run == null ? lesson : run.level(); }
    private GameState state() { return run == null ? practice : run.state(); }

    private void playPage(String message) {
        var actions = panel(hud, objective, stats, spacer(), hint, waitButton, advance,
                button(run == null ? "В меню  [Esc]" : "Пауза  [Esc]", this::pause));
        String title = run == null ? lesson.name() : run.difficulty().title();
        String number = run == null ? "ОБУЧЕНИЕ   " + (training + 1) + " / 3" : "СЕКТОР   " + run.sector() + " / 5";
        show(run == null ? Page.PRACTICE : Page.PLAY, split(number, title, board, actions), message);
        updateBoard();
    }

    private void updateBoard() {
        GameState s = state();
        board.render(level(), s, profile.selectedSkin().palette());
        boolean won = s.status() == WON, lost = s.status() == LOST;
        hud.setText(run == null ? "Учебный режим" : "Жизни: " + run.lives() + " / 2");
        objective.setText(won ? "Шлюз открыт" : lost ? "Вас поймали" :
                s.hasKey() ? "Идите к шлюзу" : "Найдите пропуск");
        stats.setWrapText(true);
        stats.setMaxWidth(240);
        stats.setText(run == null ? "Ходы: " + s.turns() + "\n\n" + lesson.tip() :
                "Ходы: " + run.turns() + "   /   минимум: " + run.par()
                        + "\n\nЗа маршрут: " + run.runScore() + " очк."
                        + (won ? "\nЗа сектор: +" + run.lastReward() : "")
                        + (run.isOver() ? (won ? "\nЗачислено на базу" : "\nМаршрут не завершён") : ""));
        visible(hint, run != null && profile.scanner() > 0 && !won && !lost);
        if (run != null) {
            hint.setText("Сканер  [H]   × " + run.hints());
            hint.setDisable(run.hints() == 0);
        }
        visible(waitButton, !won && !lost);
        visible(advance, won || lost);
        advance.setText(run != null && run.isOver() ? "На базу  [Enter]" : lost ? "Повторить  [Enter]" :
                run == null && training == 2 ? "В меню  [Enter]" : "Дальше  [Enter]");
        status.getStyleClass().setAll("label", "status", won ? "won" : lost ? "lost" : "active");
    }

    private void step(Action action) {
        if (state().status() != PLAYING) return;
        var before = state();
        var achievements = profile.achievements();
        var turn = run != null ? run.play(action) : new TurnController(lesson).play(practice, action);
        if (run == null) practice = turn.state();
        var after = turn.state();
        boolean reward = achievements.size() != profile.achievementCount();
        boolean finished = run != null && run.won();
        if (reward || finished) save();
        String text = turn.message();
        if (after == before) audio.play(Cue.BLOCKED);
        else if (after.status() == LOST) audio.play(Cue.LOST);
        else if (after.status() == WON) {
            audio.play(finished ? Cue.FINISH : Cue.WON);
            if (finished) text = "Все 5 секторов пройдены! +" + run.runScore() + " очк.";
        } else if (after.hasKey() && !before.hasKey()) audio.play(Cue.KEY);
        else if (after.spentTraps().size() > before.spentTraps().size()) audio.play(Cue.TRAP);
        else audio.play(action == Action.WAIT ? Cue.WAIT : Cue.STEP);
        if (reward) {
            var rewards = profile.achievements().stream().filter(a -> !achievements.contains(a)).toList();
            int bonus = rewards.stream().mapToInt(Achievement::reward).sum();
            text += rewards.size() == 1 ? "  «" + rewards.getFirst().title() + "»" : "  Достижений: " + rewards.size();
            text += "  +" + bonus + " очк.";
        }
        wallet.setText(profile.score() + " ОЧК.");
        updateBoard();
        notifyPlayer(text);
    }

    private void advance() {
        if (state().status() == PLAYING) return;
        if (run == null) {
            if (practice.status() == LOST) train(training);
            else if (training == 2) menu();
            else train(training + 1);
        } else if (run.isOver()) hub();
        else if (state().status() == LOST) {
            run.retry();
            playPage("Повтор того же сектора. Осталась одна жизнь.");
        } else {
            run.nextSector();
            playPage("Новый сектор. Найдите пропуск.");
        }
    }

    private void scan() {
        if (run != null && run.hints() > 0 && state().status() == PLAYING) {
            notifyPlayer(run.hint());
            updateBoard();
        }
    }

    private void pause() {
        if (run == null) { menu(); return; }
        if (run.isOver()) { hub(); return; }
        var restart = button("Перезапустить сектор  (−1 жизнь)", this::confirmRetry);
        restart.setDisable(state().status() != PLAYING || run.lives() < 2);
        show(Page.PAUSE, panel(label("Пауза", "heading"), primary("Продолжить  [Esc]", this::resume),
                restart, button("Прервать экспедицию", this::confirmExit)),
                "Прогресс текущей экспедиции хранится до выхода на базу.");
    }

    private void resume() { playPage("Экспедиция продолжается."); }
    private void confirmRetry() {
        if (state().status() != PLAYING || run.lives() < 2) {
            notifyPlayer("Для перезапуска нужна запасная жизнь.");
            return;
        }
        show(Page.RETRY, panel(label("Повторить сектор?", "heading"),
                label("Карта останется прежней. Будет потрачена одна жизнь.", "tip"),
                button("Да, повторить", () -> { run.retry(); audio.play(Cue.RESTART); resume(); }),
                primary("Отмена", this::resume)), "Потраченные ходы учитываются в награде.");
    }

    private void confirmExit() {
        show(Page.EXIT, panel(label("Завершить экспедицию?", "heading"),
                label("Накопленные за маршрут очки сгорят. Достижения останутся.", "tip"),
                button("Выйти на базу", this::hub), primary("Продолжить игру", this::resume)),
                "На базе можно начать новую экспедицию.");
    }

    private void key(KeyEvent e) {
        if (e.isAltDown() || e.isControlDown() || e.isMetaDown()) return;
        KeyCode code = e.getCode();
        if (code == KeyCode.F11) fullscreen();
        else if (code == KeyCode.M) music.fire();
        else if (code == KeyCode.F) sounds.fire();
        else if (code == KeyCode.ESCAPE) {
            switch (page) {
                case PLAY, PRACTICE -> pause();
                case PAUSE, EXIT, RETRY -> resume();
                case BASE, HELP -> menu();
                case MENU -> stage.setFullScreen(false);
                default -> hub();
            }
        } else if (code == KeyCode.ENTER && (page == Page.PLAY || page == Page.PRACTICE)
                && state().status() != PLAYING) {
            advance();
        } else if (code == KeyCode.ENTER && e.getTarget() instanceof Button b && b.isFocused()) {
            b.fire();
        } else if (page == Page.MENU && code == KeyCode.ENTER) hub();
        else if (page == Page.PORTAL && (code == KeyCode.DIGIT1 || code == KeyCode.DIGIT2 || code == KeyCode.DIGIT3))
            launchRun(Difficulty.values()[code.getCode() - KeyCode.DIGIT1.getCode()]);
        else if (page == Page.PLAY || page == Page.PRACTICE || page == Page.BASE) {
            Action action = switch (code) {
                case UP, W -> Action.UP;
                case RIGHT, D -> Action.RIGHT;
                case DOWN, S -> Action.DOWN;
                case LEFT, A -> Action.LEFT;
                case SPACE -> Action.WAIT;
                default -> null;
            };
            if (page == Page.BASE) {
                if (action != null && action != Action.WAIT) moveBase(action);
                else if (code == KeyCode.ENTER) portal();
                else return;
            } else if (action != null) step(action);
            else if (code == KeyCode.ENTER) advance();
            else if (code == KeyCode.H) scan();
            else if (code == KeyCode.R) {
                if (run == null) train(training);
                else if (state().status() == LOST) advance();
                else confirmRetry();
            } else return;
        } else return;
        e.consume();
    }

    private VBox split(String tag, String title, Canvas canvas, VBox controls) {
        var frame = new VBox(canvas);
        frame.getStyleClass().add("frame");
        frame.setMinSize(714,444);
        frame.setMaxSize(714,444);
        controls.setPrefSize(303,444);
        controls.setMaxHeight(444);
        var list = col(20, row(18,label(tag,"sector"), label(title,"mission"),spacer(),wallet),
                row(16,frame,controls));
        list.setAlignment(Pos.CENTER_LEFT);
        return list;
    }

    private VBox pageBox(String name, String title) {
        var list = col(18, row(18, label(name, "heading"), label(title, "tag"), spacer(), wallet));
        list.setAlignment(Pos.CENTER_LEFT);
        return list;
    }

    private static VBox panel(Node... nodes) {
        VBox box = col(15,nodes);
        box.getStyleClass().add("guide");
        box.setMaxSize(620, Region.USE_PREF_SIZE);
        box.setFillWidth(true);
        for (Node n : nodes) if (n instanceof Button b) b.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static HBox line(Node... nodes) {
        var line = row(22, nodes);
        line.getStyleClass().add("line");
        return line;
    }
    private static HBox legend(Sprite sprite, String text) { return row(15, sprite.icon(2), label(text, "tip")); }
    private static VBox col(int gap, Node... nodes) { return new VBox(gap,nodes); }
    private static HBox row(int gap, Node... nodes) {
        HBox row = new HBox(gap,nodes);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
    private static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }
    private static void visible(Node node, boolean value) {
        node.setManaged(value);
        node.setVisible(value);
    }
    private static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }
    private static Button button(String text, Runnable handler) {
        Button b = new Button(text);
        b.setOnAction(e -> handler.run());
        return b;
    }
    private static Button primary(String text, Runnable handler) {
        Button b = button(text, handler);
        b.getStyleClass().add("primary");
        return b;
    }
    @Override public void stop() {
        clock.stop();
        audio.close();
    }
    public static void main(String[] args) { launch(args); }
}
