package ru.labescape.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;

/** Пиксельный логотип. В каждой строке глифа — пять бит. */
final class PixelTitle extends Canvas {
    PixelTitle() {
        String title = "ПОБЕГ ИЗ ЛАБОРАТОРИИ";
        int px = 4;
        setWidth((title.length() * 6 - 1) * px);
        setHeight(8 * px);
        setAccessibleText("Побег из лаборатории");
        var g = getGraphicsContext2D();
        for (int i = 0; i < title.length(); i++) {
            int[] glyph = switch (title.charAt(i)) {
                case 'П' -> new int[]{31,17,17,17,17,17,17};
                case 'О' -> new int[]{14,17,17,17,17,17,14};
                case 'Б' -> new int[]{31,16,16,30,17,17,30};
                case 'Е' -> new int[]{31,16,16,30,16,16,31};
                case 'Г' -> new int[]{31,16,16,16,16,16,16};
                case 'И' -> new int[]{17,17,19,21,25,17,17};
                case 'З' -> new int[]{30,1,1,14,1,1,30};
                case 'Л' -> new int[]{7,9,9,9,9,9,17};
                case 'А' -> new int[]{14,17,17,31,17,17,17};
                case 'Р' -> new int[]{30,17,17,30,16,16,16};
                case 'Т' -> new int[]{31,4,4,4,4,4,4};
                default -> new int[0];
            };
            for (int layer = 1; layer >= 0; layer--) {
                g.setFill(Color.web(layer == 1 ? "#2a425c" : i < 5 ? "#b1f570" : "#e9f2fe"));
                for (int y = 0; y < glyph.length; y++) {
                    for (int x = 0; x < 5; x++) {
                        if ((glyph[y] & (16 >> x)) != 0) {
                            g.fillRect((i * 6 + x) * px, (y + layer) * px, px, px);
                        }
                    }
                }
            }
        }
    }
}
