package ru.labescape.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import java.util.EnumSet;

public final class Soundtrack implements AutoCloseable {
    public enum Cue { STEP, WAIT, BLOCKED, KEY, TRAP, LOST, WON, FINISH, RESTART }

    private final EnumSet<Cue> pending = EnumSet.noneOf(Cue.class);
    private volatile boolean music = true;
    private boolean effects = true;
    private boolean started;
    private volatile boolean closed;

    public synchronized void start() {
        if (started || closed) return;
        started = true;
        Thread.ofPlatform().daemon().name("LabEscape-audio").start(this::run);
    }

    public void setMusic(boolean enabled) {
        music = enabled;
    }

    public synchronized void setEffects(boolean enabled) {
        effects = enabled;
        if (!enabled) pending.clear();
    }

    public synchronized void play(Cue cue) {
        if (effects && !closed) pending.add(cue);
    }

    @Override
    public void close() {
        closed = true;
    }

    private void run() {
        var format = new AudioFormat(Synth.RATE, 16, 1, true, false);
        byte[] block = new byte[2 * Synth.RATE / 100]; // 10 мс, PCM little-endian
        try (var line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, 5 * block.length);
            var mixer = new Mixer();
            line.start();
            while (!closed) {
                mixer.render(block);
                if (line.write(block, 0, block.length) != block.length) break;
            }
        } catch (LineUnavailableException | IllegalArgumentException | IllegalStateException | SecurityException ignored) {
            // Аудиоустройство недоступно. Игра продолжает работать без звука.
        } finally {
            closed = true;
        }
    }

    // Синтез, сведение и работа с устройством выполняются только в звуковом потоке.
    private final class Mixer {
        private final float[] loop = Synth.music();
        private final float[][] sounds = new float[Cue.values().length][];
        private final int[] remaining = new int[sounds.length];
        private int position;
        private float gain;

        Mixer() {
            for (Cue cue : Cue.values()) sounds[cue.ordinal()] = Synth.effect(cue);
        }

        void render(byte[] block) {
            // Повторы в одном блоке объединяются, разные события звучат одновременно.
            synchronized (Soundtrack.this) {
                if (!effects) java.util.Arrays.fill(remaining, 0);
                for (Cue cue : pending) remaining[cue.ordinal()] = sounds[cue.ordinal()].length;
                pending.clear();
            }
            float target = music ? 1 : 0;
            float step = (target - gain) / (block.length / 2);
            for (int i = 0; i < block.length; i += 2) {
                gain += step;
                float sample = loop[position] * gain;
                if (++position == loop.length) position = 0;
                for (int j = 0; j < sounds.length; j++) {
                    if (remaining[j] > 0) {
                        sample += sounds[j][sounds[j].length - remaining[j]];
                        remaining[j]--;
                    }
                }
                int pcm = (int) (32767 * Math.clamp(sample, -1f, 1f));
                block[i] = (byte) pcm;
                block[i + 1] = (byte) (pcm >> 8);
            }
            gain = target;
        }
    }
}
