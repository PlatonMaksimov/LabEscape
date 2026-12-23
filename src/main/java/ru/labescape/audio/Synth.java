package ru.labescape.audio;

import java.util.Random;

final class Synth {
    static final int RATE = 44100;
    private static final int EIGHTH = 375; // 80 ударов в минуту, длительности в мс
    private static final int BAR = 8 * EIGHTH;

    // Бас и два верхних голоса. Высоты заданы номерами нот MIDI, 69 = ля 440 Гц.
    private static final int[][] HARMONY = {
            {38, 53, 60}, {34, 53, 62}, {41, 57, 60}, {36, 52, 55},
            {38, 53, 57}, {34, 50, 57}, {31, 50, 58}, {36, 52, 55}
    };
    private static final int[][] MELODY = {
            { 0, 69, 72,  0,  0, 76, 74,  0},
            { 0,  0, 69,  0, 65,  0,  0,  0},
            { 0, 65, 69,  0, 72,  0,  0, 69},
            {67,  0,  0, 64,  0,  0,  0,  0},
            { 0, 69, 72,  0,  0, 76, 77,  0},
            {74,  0,  0, 72,  0, 69,  0,  0},
            { 0, 67, 70,  0, 74,  0,  0, 72},
            { 0,  0, 67,  0, 64,  0,  0,  0}
    };

    static float[] music() {
        float[] out = new float[frames(BAR * MELODY.length)];
        for (int bar = 0; bar < MELODY.length; bar++) {
            int start = bar * BAR;
            int[] chord = HARMONY[bar];
            note(out, start, 1350, chord[0], .105);
            note(out, start + 4 * EIGHTH, 850, chord[0] + 7, .065);
            note(out, start + EIGHTH, 2450, chord[1], .032);
            note(out, start + 2 * EIGHTH, 2100, chord[2], .028);
            for (int beat = 0; beat < 8; beat++) {
                int time = start + beat * EIGHTH;
                int key = MELODY[bar][beat];
                if (key != 0) {
                    note(out, time, 700, key, .073);
                    note(out, time + 3 * EIGHTH / 2, 610, key, .019);
                }
                if (beat == 0 || beat == 4) sweep(out, time, 165, 116, 44, .075);
                if (beat == 2 || beat == 6) noise(out, time, 85, .025);
                if (beat % 2 == 1) noise(out, time, 33, .011);
            }
        }
        return out;
    }

    static float[] effect(Soundtrack.Cue cue) {
        return switch (cue) {
            case STEP -> {
                float[] out = new float[frames(70)];
                sweep(out, 0, 70, 205, 86, .17);
                noise(out, 0, 35, .06);
                yield out;
            }
            case WAIT -> phrase(100, 120, 67, 62);
            case BLOCKED -> phrase(65, 80, 43, 42);
            case KEY -> phrase(82, 280, 76, 81, 88);
            case TRAP -> {
                float[] out = new float[frames(340)];
                sweep(out, 0, 290, 980, 75, .16);
                noise(out, 45, 295, .105);
                yield out;
            }
            case LOST -> phrase(175, 380, 62, 58, 53, 49, 38);
            case WON -> phrase(115, 345, 62, 65, 69, 74);
            case FINISH -> phrase(130, 410, 62, 65, 69, 72, 74, 77, 81, 86);
            case RESTART -> phrase(75, 170, 72, 67, 60);
        };
    }

    private static float[] phrase(int spacing, int duration, int... keys) {
        float[] out = new float[frames(spacing * (keys.length - 1) + duration)];
        for (int i = 0; i < keys.length; i++) note(out, i * spacing, duration, keys[i], .19);
        return out;
    }

    private static void note(float[] out, int start, int length, int key, double volume) {
        double hz = 440 * Math.pow(2, (key - 69) / 12.0);
        sweep(out, start, length, hz, hz, volume);
    }

    // Мягкий прямоугольный тембр: основной тон и две нечётные гармоники.
    private static void sweep(float[] out, int start, int length, double from, double to, double volume) {
        int offset = frames(start);
        int count = frames(length);
        double phase = 0;
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double wave = Math.sin(phase) + .23 * Math.sin(3 * phase) + .09 * Math.sin(5 * phase);
            double envelope = Math.min(1, i / 220.0) * (1 - t) * (1 - t);
            // Хвост эха последнего такта продолжается в начале петли.
            out[(offset + i) % out.length] += (float) (volume * wave * envelope);
            phase += Math.TAU * (from + (to - from) * t) / RATE;
        }
    }

    private static void noise(float[] out, int start, int length, double volume) {
        var random = new Random(start);
        int offset = frames(start);
        int count = frames(length);
        for (int i = 0; i < count; i++) {
            double fade = 1 - (double) i / count;
            out[offset + i] += (float) (volume * random.nextDouble(-1, 1) * fade * fade);
        }
    }

    private static int frames(int ms) {
        return RATE * ms / 1000;
    }
}
