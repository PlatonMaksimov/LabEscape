package ru.labescape.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import ru.labescape.game.Position;

/** Пиксельная карта главного хаба. Координаты сцены кратны трём пикселям. */
public final class BaseView extends Canvas {
    private static final int TILE = 54;
    private static final int PIXEL = 3;
    private static final int MAP_W = 13;
    private static final int MAP_H = 8;
    private static final Color NAVY = Color.web("#071323");
    private static final Color FLOOR_A = Color.web("#14283a");
    private static final Color FLOOR_B = Color.web("#172d40");
    private static final Color CYAN = Color.web("#39e5df");
    private static final Color LIME = Color.web("#b9f35b");
    private static final Color PURPLE = Color.web("#bd69ff");

    public BaseView() {
        super(702, 432);
    }

    public void render(Position player, int skin, boolean scanner, boolean reactor, boolean garden, int frame) {
        GraphicsContext g = getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.setFill(NAVY);
        g.fillRect(0, 0, getWidth(), getHeight());

        // Объёмная оболочка зала и тёмный парапет.
        g.setFill(Color.web("#030a14"));
        g.fillRect(18, 18, 666, 396);
        g.setFill(Color.web("#263b50"));
        g.fillRect(27, 27, 648, 378);
        g.setFill(Color.web("#0a1726"));
        g.fillRect(36, 36, 630, 360);
        g.setFill(Color.web("#20384b"));
        g.fillRect(36, 36, 630, 9);
        g.setFill(Color.web("#101f31"));
        g.fillRect(36, 45, 9, 342);
        g.setFill(Color.web("#34495c"));
        g.fillRect(45, 45, 621, 3);
        g.fillRect(45, 45, 3, 342);

        // Непрерывный клетчатый пол с тонкими швами и редкими световыми вставками.
        for (int row = 1; row < MAP_H - 1; row++) {
            for (int col = 1; col < MAP_W - 1; col++) {
                int x = col * TILE, y = row * TILE;
                g.setFill(((row + col) & 1) == 0 ? FLOOR_A : FLOOR_B);
                g.fillRect(x, y, TILE, TILE);
                g.setFill(Color.web("#20384a"));
                g.fillRect(x, y + TILE - 3, TILE, 3);
                g.fillRect(x + TILE - 3, y, 3, TILE);
                if ((row * 7 + col * 3) % 11 == 0) {
                    g.setFill(Color.web("#2f6671", 0.65));
                    g.fillRect(x + 9, y + 9, 6, 3);
                }
            }
        }

        // Световые полосы периметра.
        g.setFill(Color.web("#174653"));
        g.fillRect(54, 54, 594, 3);
        g.fillRect(54, 378, 594, 3);
        for (int x = 63; x < 645; x += 36) {
            g.setFill(((x / 36) & 1) == 0 ? CYAN : Color.web("#31596a"));
            g.fillRect(x, 54, 9, 3);
        }

        g.save();
        g.translate(9, 24);
        drawPortal(g, frame);
        g.restore();
        g.save();
        g.translate(-15, -39);
        drawUpgradeTerminal(g, scanner, reactor);
        if (scanner) drawAntenna(g, frame);
        g.restore();
        g.save();
        g.translate(12, -39);
        drawSkinTerminal(g, frame);
        g.restore();
        g.save();
        g.translate(12, 6);
        drawAchievementTerminal(g, frame);
        g.restore();
        if (garden) drawGarden(g, frame);

        // Навигационные дорожки ведут от входа к терминалам.
        g.setFill(Color.web("#36bbc1", 0.22));
        g.fillRect(342, 153, 18, 144);
        g.fillRect(99, 207, 108, 12);
        g.fillRect(477, 207, 126, 12);
        for (int y = 165; y < 297; y += 18) {
            g.setFill(Color.web("#63dfe1", 0.55));
            g.fillRect(348, y, 6, 6);
        }

        // Аватар — последний в игровом слое: терминальная клетка не перекрывает игрока.
        if (player != null && player.row() >= 0 && player.row() < MAP_H && player.col() >= 0 && player.col() < MAP_W) {
            g.save();
            g.scale(PIXEL, PIXEL);
            Sprite.PLAYER.draw(g, player.col() * 18 + 9, player.row() * 18 + 9, 1, skin);
            g.restore();
        }

        // Текст выводится в физических координатах, вне проходов и центра терминалов.
        label(g, "Портал", 327, 81, PURPLE);
        label(g, "Мастерская", 57, 109, LIME);
        label(g, "Скины", 586, 109, CYAN);
        label(g, "Награды", 584, 395, Color.web("#ffca66"));
        drawCornerDetails(g, frame);
    }

    private void drawPortal(GraphicsContext g, int frame) {
        int pulse = Math.floorMod(frame, 8);
        g.setFill(Color.web("#552e89", 0.20 + pulse * 0.025));
        g.fillOval(264, 66, 156, 90);
        g.setFill(Color.web("#8c4bd0", 0.48));
        g.fillOval(279, 72, 126, 72);
        g.setFill(Color.web("#261b4c"));
        g.fillOval(291, 78, 102, 60);
        g.setFill(Color.web("#5b35a0"));
        g.fillOval(300, 81, 84, 54);
        g.setFill(Color.web("#151d3e"));
        g.fillOval(306, 84, 72, 48);
        g.setFill(Color.web("#c581ff", 0.22 + pulse * 0.035));
        g.fillOval(315, 87, 54, 42);
        g.setFill(Color.web("#e6bcff", 0.42));
        g.fillRect(336, 87, 18, 3);
        g.setFill(Color.web("#573578"));
        g.fillRect(285, 141, 114, 6);
        for (int x = 294; x <= 390; x += 24) {
            g.setFill((x / 24 + pulse) % 3 == 0 ? Color.web("#f2ceff") : PURPLE);
            g.fillRect(x, 141, 12, 3);
        }
        g.setFill(Color.web("#c17dff", 0.7));
        g.fillRect(342, 105 + (pulse % 2) * 3, 3, 6);
    }

    private void drawUpgradeTerminal(GraphicsContext g, boolean scanner, boolean reactor) {
        terminalBase(g, 72, 201, LIME);
        g.setFill(Color.web("#12263a")); g.fillRect(78, 207, 42, 39);
        g.setFill(Color.web("#385266")); g.fillRect(81, 210, 36, 3);
        g.setFill(scanner ? LIME : CYAN); g.fillRect(84, 216, 30, 15);
        g.setFill(Color.web("#071421")); g.fillRect(87, 219, 24, 9);
        g.setFill(scanner ? LIME : Color.web("#3b7c89")); g.fillRect(90, 222, 18, 3);
        g.setFill(Color.web("#41596c")); g.fillRect(90, 246, 18, 6);
        g.setFill(Color.web("#263d51")); g.fillRect(84, 252, 30, 3);
        g.setFill(reactor ? LIME : Color.web("#567381")); g.fillRect(90, 237, 18, 3);
        // Отдельный модуль питания.
        g.setFill(Color.web("#21384c")); g.fillRect(120, 216, 18, 30);
        g.setFill(reactor ? Color.web("#d5ff75") : Color.web("#36606b"));
        g.fillRect(126, 222, 6, 15);
        g.setFill(reactor ? Color.web("#b9f35b", 0.45) : Color.TRANSPARENT);
        if (reactor) g.fillOval(117, 213, 24, 24);
        g.setFill(Color.web("#40576a")); g.fillRect(126, 249, 6, 6);
    }

    private void drawSkinTerminal(GraphicsContext g, int frame) {
        terminalBase(g, 585, 201, CYAN);
        g.setFill(Color.web("#11283b")); g.fillRect(591, 207, 42, 39);
        g.setFill(Color.web("#335168")); g.fillRect(594, 210, 36, 3);
        g.setFill(Color.web("#1b3b4d")); g.fillRect(597, 216, 30, 24);
        g.setFill(Color.web("#52eee2")); g.fillRect(600, 222, 6, 6);
        g.setFill(PURPLE); g.fillRect(609, 219, 6, 9);
        g.setFill(LIME); g.fillRect(618, 222, 6, 6);
        g.setFill(Color.web("#d8ffff", 0.8)); g.fillRect(606 + Math.floorMod(frame, 5) * 3, 234, 9, 3);
        g.setFill(Color.web("#425c70")); g.fillRect(603, 246, 18, 6);
        g.setFill(Color.web("#263d51")); g.fillRect(597, 252, 30, 3);
    }

    private void drawAchievementTerminal(GraphicsContext g, int frame) {
        terminalBase(g, 585, 309, Color.web("#ffca66"));
        g.setFill(Color.web("#19283a")); g.fillRect(591, 315, 42, 39);
        g.setFill(Color.web("#465367")); g.fillRect(594, 318, 36, 3);
        g.setFill(Color.web("#29394a")); g.fillRect(597, 324, 30, 21);
        g.setFill(Color.web("#ffcf6c")); g.fillRect(606, 327, 12, 12);
        g.setFill(Color.web("#fff0a3")); g.fillRect(609, 324, 6, 18);
        g.setFill(Color.web("#fff0a3")); g.fillRect(603, 330, 18, 6);
        g.setFill(Color.web("#ffca66")); g.fillRect(603, 345, 18, 3);
        g.setFill(Color.web("#42566a")); g.fillRect(603, 354, 18, 6);
        g.setFill(Color.web("#263d51")); g.fillRect(597, 360, 30, 3);
        g.setFill(Color.web("#ffe399", 0.6)); g.fillRect(594 + Math.floorMod(frame, 4) * 3, 321, 3, 3);
    }

    private void terminalBase(GraphicsContext g, int x, int y, Color accent) {
        g.setFill(Color.web("#050d18", 0.8)); g.fillRect(x - 6, y + 6, 54, 60);
        g.setFill(Color.web("#273d51")); g.fillRect(x, y, 42, 54);
        g.setFill(Color.web("#17283a")); g.fillRect(x + 3, y + 3, 36, 48);
        g.setFill(accent); g.fillRect(x + 3, y + 3, 36, 3);
        g.setFill(Color.web("#435a6c")); g.fillRect(x + 6, y + 54, 30, 6);
        g.setFill(accent); g.fillRect(x + 9, y + 60, 24, 3);
        g.setFill(Color.web("#52687a")); g.fillRect(x + 12, y + 63, 18, 3);
        g.setFill(accent); g.fillRect(x - 3, y + 18, 3, 18); g.fillRect(x + 42, y + 18, 3, 18);
    }

    private void drawAntenna(GraphicsContext g, int frame) {
        g.setFill(Color.web("#2a4356")); g.fillRect(96, 198, 18, 6);
        g.setStroke(Color.web("#90f2c2")); g.setLineWidth(3);
        g.strokeLine(105, 198, 105, 180);
        g.strokeLine(105, 183, 93, 171);
        g.strokeLine(105, 183, 117, 171);
        g.setFill(LIME); g.fillRect(102, 177, 6, 6);
        g.setFill(Color.web("#6fffc3", 0.5));
        int w = Math.floorMod(frame, 4) * 3 + 6;
        g.fillOval(105 - w / 2.0, 174 - w / 2.0, w, w);
    }

    private void drawGarden(GraphicsContext g, int frame) {
        // Небольшие клумбы только у стен; игровая область остаётся свободной.
        plant(g, 66, 327, frame); plant(g, 102, 327, frame + 1);
        plant(g, 522, 327, frame + 2); plant(g, 558, 327, frame + 3);
        plant(g, 630, 87, frame + 1); plant(g, 66, 87, frame + 2);
        g.setFill(Color.web("#263b43"));
        g.fillRect(60, 342, 54, 12); g.fillRect(516, 342, 54, 12);
    }

    private void plant(GraphicsContext g, int x, int y, int phase) {
        g.setFill(Color.web("#324236")); g.fillRect(x, y, 18, 9);
        g.setFill(Color.web("#5b7444")); g.fillRect(x + 3, y + 3, 12, 3);
        g.setFill(Color.web("#74b84f")); g.fillRect(x + 6, y - 3, 6, 6);
        g.setFill((phase & 1) == 0 ? LIME : Color.web("#55dba0"));
        g.fillRect(x + 3, y - 6, 6, 3); g.fillRect(x + 12, y - 3, 3, 6);
    }

    private void drawCornerDetails(GraphicsContext g, int frame) {
        for (int i = 0; i < 4; i++) {
            int x = 66 + i * 12;
            g.setFill((i + frame / 3) % 4 == 0 ? LIME : Color.web("#35556a"));
            g.fillRect(x, 387, 6, 3);
        }
        g.setFill(Color.web("#1a2a3d")); g.fillRect(609, 63, 36, 18);
        g.setFill(Color.web("#2f7180")); g.fillRect(615, 69, 24, 3);
        g.setFill(Math.floorMod(frame, 4) == 0 ? LIME : CYAN); g.fillRect(636, 66, 3, 9);
        g.setFill(Color.web("#61788b"));
        g.fillRect(54, 300, 3, 18); g.fillRect(645, 270, 3, 18);
    }

    private void label(GraphicsContext g, String text, double x, double y, Color color) {
        g.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        g.setFill(Color.web("#050c17", 0.94));
        g.fillText(text, x + 2, y + 2);
        g.setFill(color);
        g.fillText(text, x, y);
    }
}
