package ru.labescape.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Один символ — один пиксель. Карта и легенда используют одни и те же спрайты. */
enum Sprite {
    PLAYER("""
            .....######.....
            ...##wwwwww##...
            ..#wwwgggggww#..
            ..#wg######gw#..
            .#wg#btccccb#s#.
            .#ws#bcttbbb#s#.
            .#gs#bbbbbbb#s#.
            ..#gs######ss#..
            .###gggwwggg##..
            #s#t#cccccc#t#..
            #s#wgtw##wtgwg#.
            #s#ss#cccc#ss#..
            .####ggssgg##...
            ....#tc##ct#....
            ...#sss##sss#...
            ...####..####...
            """),
    PATROL("""
            .......pp.......
            .......##.......
            ....###vv###....
            ...#pppppppp#...
            ..#ppvvvvvvvm#..
            .#pv########vm#.
            .#pm#bbbbbb#mm#.
            .#vm#byyyyb#mm#.
            .#vm#bbbbbb#mm#.
            #vmvm######mvmv#
            #mm#vvvvvvvm#mm#
            .##.#mmmmmm#.##.
            .....######.....
            ......cttc......
            .......cc.......
            """),
    HUNTER("""
            .##..........##.
            .#r#........#r#.
            .#or########ro#.
            ..#orooooooro#..
            ..#orrhhhhrrh#..
            .#rh########hr#.
            .#rh#yy##yy#hr#.
            ..#h#rrbbrr#h#..
            .#rr########rr#.
            #or#hhr..rhh#ro#
            #rh#.#rrrr#.#hr#
            #h#.#rh##hr#.#h#
            #h#.#h#..#h#.#h#
            .#..##....##..#.
            """),
    CARD("""
            ..##########..
            .#yyyyyyyyyy#.
            #ywwwwwwwwwya#
            #y##########a#
            #y##########a#
            #yyyyyyyyyyya#
            #yyaaayyyyyya#
            #yyaaayaaaaya#
            #yyyyyyyyyyya#
            .#aaaaaaaaaa#.
            ..##########..
            """),
    DOOR("""
            ..############..
            .#gggggggggggg#.
            .#sb########bs#.
            .#s#ssssssss#s#.
            .#g#gggsbssb#g#.
            .#g#gggsbssb#g#.
            .#y#gggsbssb#y#.
            .#b#gggsbssb#b#.
            .#y#gggsbssb#y#.
            .#b#gggsbssb#b#.
            .#s#gggsbssb#s#.
            .#s#gggsbssb#s#.
            .#s#sssbbsbb#s#.
            .#g##########g#.
            .#s#ssssssss#s#.
            .##############.
            """),
    TRAP("""
            .......aa.......
            ......ay#a......
            .....ay##ya.....
            ....ay#yy#ya....
            ...ay#yy###ya...
            ..ay##yy####ya..
            .ay##yyyyyy##ya.
            .ay#####yy###ya.
            ..ay###yy###ya..
            ...ay##y###ya...
            ....ay####ya....
            .....ay##ya.....
            ......ayya......
            .......aa.......
            """),
    FLASK("""
            ....wwwwwwww....
            .....gw..wg.....
            .....gw..wg..l..
            .....gw..wg.....
            ..l..gw..wg.....
            .....gw..wg.....
            ....gw....wg....
            ...gw...l..wg...
            ..gwtlllllltwg..
            .gwtlllltdlltwg.
            .gwllwlldllldwg.
            gwlllldllltlldwg
            gwldlllllldlldwg
            gwddddddddddddwg
            .gwwwwwwwwwwwwg.
            """),
    MUSIC("""
            .......wwwwww.
            ....wwwwwwwww.
            ....wwww...ww.
            ....ww.....ww.
            ....ww.....ww.
            ....ww.....ww.
            ....ww...wwww.
            ..wwww..wwwww.
            .wwwww..wwww..
            .wwww.........
            """),
    SOUND("""
            ......w..w....
            .....ww...w...
            ....www.w..w..
            .wwwwww..w..w.
            .wwwwww..w..w.
            .wwwwww..w..w.
            .wwwwww..w..w.
            ....www.w..w..
            .....ww...w...
            ......w..w....
            """);

    private final String[] rows;
    private final int width;

    Sprite(String art) {
        rows = art.lines().toArray(String[]::new);
        width = rows[0].length();
    }

    private static final String SYMBOLS = "#bwgsctpvmorhyald";
    private static final Color[] PALETTE = java.util.stream.Stream.of(
            "#091020", "#173053", "#f4f9ef", "#b1cadd", "#5a769a", "#20c2d1",
            "#85fff1", "#f1caff", "#c278fb", "#7344b3", "#ffae81", "#ff546f",
            "#af275b", "#ffe277", "#eb8732", "#abf764", "#50c584"
    ).map(Color::web).toArray(Color[]::new);

    void draw(GraphicsContext g, int cx, int cy, int scale) {
        draw(g, cx, cy, scale, 0);
    }

    void draw(GraphicsContext g, int cx, int cy, int scale, int skin) {
        int x = cx - width * scale / 2;
        int y = cy - rows.length * scale / 2;
        for (int i = 0; i < rows.length; i++) {
            for (int j = 0; j < rows[i].length(); j++) {
                char pixel = rows[i].charAt(j);
                if (pixel == '.') continue;
                int palette = SYMBOLS.indexOf(pixel);
                if (skin == 1 && pixel != '#' && pixel != 'b') {
                    palette = switch (pixel) {
                        case 'c', 't', 's' -> 15;
                        case 'w', 'g' -> 6;
                        default -> palette;
                    };
                } else if (skin == 2 && pixel != '#' && pixel != 'b') {
                    palette = switch (pixel) {
                        case 'c', 't' -> 14;
                        case 'w', 'g' -> 10;
                        default -> palette;
                    };
                } else if (skin == 3 && pixel != '#' && pixel != 'b') {
                    palette = switch (pixel) {
                        case 'w' -> 8;
                        case 'g', 's' -> 9;
                        case 'c', 't' -> 7;
                        default -> palette;
                    };
                }
                g.setFill(PALETTE[palette]);
                g.fillRect(x + j * scale, y + i * scale, scale, scale);
            }
        }
    }

    Canvas icon(int scale) {
        Canvas canvas = new Canvas(16 * scale, 16 * scale);
        draw(canvas.getGraphicsContext2D(), 8 * scale, 8 * scale, scale);
        return canvas;
    }
}
