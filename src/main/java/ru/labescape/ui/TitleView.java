package ru.labescape.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Random;

/** Вид на станцию с крыши. Все координаты задаются в пикселях виртуального экрана. */
final class TitleView extends Canvas {
    private final GraphicsContext g = getGraphicsContext2D();

    TitleView(int skin) {
        super(702, 432);
        g.scale(3, 3);
        Random random = new Random(2077);
        Color night = Color.web("#101637"), dusk = Color.web("#9966bd");
        for (int y = 0; y < 144; y += 3) {
            g.setFill(night.interpolate(dusk, Math.min(1, y / 84.0)));
            g.fillRect(0, y, 234, 3);
        }
        for (int i = 0; i < 92; i++) {
            int x = random.nextInt(234), y = random.nextInt(64);
            box("#9b9ad4", x, y, 1, 1);
            if (i % 13 == 0) {
                box("#e4ecff", x-1, y, 3, 1);
                box("#e4ecff", x, y-1, 1, 3);
            }
        }
        // Диск луны за облаками.
        for (int y = -25; y <= 25; y++) {
            int radius = (int)Math.sqrt(625 - y*y);
            box(y < 5 ? "#ffecbc" : "#ffc794", 164-radius, 39+y, radius*2, 1);
        }
        for (int i = 0; i < 24; i++) {
            int x = random.nextInt(224), y = 38 + random.nextInt(36);
            box("#8366b6", x, y, 12+random.nextInt(32), 2);
            box("#ae7aca", x+4, y-1, 10, 1);
        }
        for (int i = 0; i < 2; i++) {
            for (int x = 0; x < 234;) {
                int roof = 56 + 15*i + random.nextInt(27);
                int w = 10 + random.nextInt(15);
                String color = i == 0 ? "#493f80" : "#252d5b";
                box(color, x, roof, w, 113-roof);
                box(color, x+2, roof-5, w/3, 6);
                for (int j = x+2; j < x+w-2; j += 4)
                    for (int k = roof+4; k < 110; k += 5)
                        if (random.nextBoolean()) box(i == 0 ? "#ab87d7" : "#42a7bf", j,k,2,2);
                x += w+1;
            }
        }
        tower(101, 46, 28);
        tower(195, 34, 34);
        tower(4, 57, 22);
        for (int x = 0; x < 234; x += 18) {
            box("#121b35", x, 99, 2, 17);
            box("#39486a", x, 99, 1, 16);
        }
        box("#101a32", 0, 99, 234, 2);
        box("#121b35", 0, 106, 234, 1);
        box("#10182c", 0, 115, 234, 29);
        box("#92accc", 0, 115, 234, 2);
        box("#344564", 0, 117, 234, 4);
        for (int x = 0; x < 234; x += 30) {
            box("#273656", x, 122, 28, 22);
            box("#455378", x+2, 124, 24, 1);
            box("#10213c", x+5, 128, 18, 6);
            box("#44a0b7", x+6, 129, 16, 4);
            box("#90f7f1", x+6, 129, 16, 2);
        }
        Sprite.PATROL.draw(g, 131, 70, 2);
        Sprite.HUNTER.draw(g, 181, 94, 3);
        Sprite.PLAYER.draw(g, 53, 83, 4, skin);
    }

    private void tower(int x, int y, int width) {
        box("#151e40", x, y, width, 115-y);
        box("#25335c", x+2, y+2, width-4, 113-y);
        box("#172344", x+4, y-7, width-8, 8);
        box("#26375e", x+8, y-21, 2, 17);
        box("#ff617a", x+8, y-22, 2, 2);
        box("#76dced", x+2, y+3, width-4, 2);
        for (int r = y+10; r < 108; r+=7) {
            box("#111c37", x+3, r, width-6, 4);
            for (int col = 5; col < width-6; col+=5)
                box((col+r)%3==0 ? "#84eae6" : "#376691", x+col, r+1, 3, 2);
        }
    }
    private void box(String color, int x, int y, int w, int h) {
        g.setFill(Color.web(color));
        g.fillRect(x,y,w,h);
    }
}
