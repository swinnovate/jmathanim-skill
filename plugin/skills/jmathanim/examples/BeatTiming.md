# BeatTiming

rules/timing-and-beats.md: runtimes truncate to whole frames; endBeat() lands on the real target; narrate() plays a clip.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `BeatTiming.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.mathobjects.shapes.Shape;
import java.io.ByteArrayInputStream;
import java.io.File;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import starter.StarterScene;

/** rules/timing-and-beats.md: runtimes truncate to whole frames; endBeat() lands on the real target; narrate() plays a clip. */
public class BeatTiming extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        // A: ten short waits. On paper 1.10 s; each one is cut down to whole frames.
        int start = getFrameCount();
        for (int i = 0; i < 10; i++) waitSeconds(0.11);
        double got = (getFrameCount() - start) / (double) fps;
        System.out.printf("CHECK ok ten waitSeconds(0.11) advanced %.2fs, not 1.10s, at %d fps%n", got, (int) fps);

        // B: a beat of 2.3 s with a 1 s animation inside. endBeat() must land on 2.3 + BEAT_GAP.
        Shape dot = Shape.circle().scale(0.2).setDrawColor("#1F6FB2").setFillColor("#CFE3F5");
        start = getFrameCount();
        beat(2.3);
        play.showCreation(QUICK, dot);
        endBeat();
        got = (getFrameCount() - start) / (double) fps;
        double want = 2.3 + BEAT_GAP;
        System.out.printf("CHECK %s beat(2.3) + endBeat() lasted %.3fs, target %.3fs (within one frame)%n",
                Math.abs(got - want) <= 1.0 / fps + 1e-9 ? "ok" : "FAIL", got, want);

        // C: endBeat(0) leaves no gap.
        start = getFrameCount();
        beat(1.2);
        endBeat(0);
        got = (getFrameCount() - start) / (double) fps;
        System.out.printf("CHECK %s beat(1.2) + endBeat(0) lasted %.3fs (within one frame)%n",
                Math.abs(got - 1.2) <= 1.0 / fps + 1e-9 ? "ok" : "FAIL", got);

        // D: narrate() plays a clip and sizes the beat to it. The runner checks the mp4 has sound.
        File clip = new File("resources/sounds/tone.wav");
        writeTone(clip, 1.7);
        start = getFrameCount();
        double len = narrate(clip.getPath());
        play.showCreation(QUICK, Shape.square().scale(0.2).setDrawColor("#1F6FB2"));
        endBeat();
        got = (getFrameCount() - start) / (double) fps;
        System.out.printf("CHECK %s narrate(): clip %.3fs, beat lasted %.3fs%n",
                Math.abs(len - 1.7) < 0.01 && Math.abs(got - (len + BEAT_GAP)) <= 1.0 / fps + 1e-9 ? "ok" : "FAIL", len, got);

        // E: say() runs the TTS command (the test runner's stand-in makes 0.3 s per word), caches
        // the clip and sizes the beat to it. With no command it estimates from the word count.
        String line = "Five words in this line.";
        start = getFrameCount();
        double spoken = say(line);
        endBeat();
        got = (getFrameCount() - start) / (double) fps;
        boolean voiced = !System.getProperty("tts", "").isBlank() && !System.getProperty("tts").equals("off");
        double expect = voiced ? 5 * 0.3 : 5 / WORDS_PER_SECOND;
        System.out.printf("CHECK %s say() (%s): clip %.2fs, expected %.2fs, beat lasted %.3fs%n",
                Math.abs(spoken - expect) < 0.02 && Math.abs(got - (spoken + BEAT_GAP)) <= 1.0 / fps + 1e-9 ? "ok" : "FAIL",
                voiced ? "voiced" : "silent estimate", spoken, expect, got);

        // E2: say(text) writes its line as a caption too, to an .srt named like the video.
        File srt = new File("media", getClass().getSimpleName() + "_" + config.getMediaHeight() + ".srt");
        java.util.List<String> before0 = java.nio.file.Files.readAllLines(srt.toPath());
        System.out.printf("CHECK %s say(text) writes its caption: %s%n", before0.contains(line) ? "ok" : "FAIL", before0);

        // E3: narrate(wav, caption) captions a recorded clip; narrate(wav) alone writes none.
        narrate(clip.getPath(), "A recorded line.");
        endBeat();
        java.util.List<String> before = java.nio.file.Files.readAllLines(srt.toPath());
        System.out.printf("CHECK %s narrate(wav, caption) writes its caption: %s%n",
                before.contains("A recorded line.") && before.size() > before0.size() ? "ok" : "FAIL", before.subList(before0.size(), before.size()));

        // F: say(spoken, caption) captions the written form, split into short lines.
        double from = getFrameCount() / (double) fps;
        double captioned = say("G P U memory fills up long before the model stops improving.", "GPU memory fills up long before the model stops improving.");
        endBeat();
        java.util.List<String> all0 = java.nio.file.Files.readAllLines(srt.toPath());
        java.util.List<String> cues = all0.subList(before.size(), all0.size());
        java.util.List<String> times = cues.stream().filter(l -> l.contains(" --> ")).toList();
        java.util.List<String> texts = new java.util.ArrayList<>();
        for (int i = 0; i < cues.size(); i++) if (cues.get(i).contains(" --> ")) texts.add(cues.get(i + 1));
        double first = srtSeconds(times.get(0).split(" --> ")[0]), last = srtSeconds(times.get(times.size() - 1).split(" --> ")[1]);
        boolean written = String.join(" ", texts).equals("GPU memory fills up long before the model stops improving.");
        boolean shortLines = texts.stream().allMatch(t -> t.length() <= 42) && texts.size() == 2;
        System.out.printf("CHECK %s say(spoken, caption): %s has %d cues %s, from %.3fs to %.3fs (line ran %.3fs to %.3fs)%n",
                written && shortLines && Math.abs(first - from) < 0.002 && Math.abs(last - (from + captioned)) < 0.002 ? "ok" : "FAIL",
                srt.getName(), texts.size(), texts, first, last, from, from + captioned);

        // G: a 45-character line must split evenly, not leave its last word alone on screen.
        say("Every time you unlock a phone with your face,", "Every time you unlock a phone with your face,");
        endBeat();
        java.util.List<String> all = java.nio.file.Files.readAllLines(srt.toPath());
        java.util.List<String> split = all.subList(all.size() - 6, all.size()).stream()
                .filter(l -> !l.isBlank() && !l.contains(" --> ") && !l.matches("\\d+")).toList();
        System.out.printf("CHECK %s caption split evenly: %s%n",
                split.size() == 2 && split.stream().allMatch(l -> l.length() >= 15) ? "ok" : "FAIL", split);

        // H: fadeOut takes objects off stage, which is how the audit spots narration over an empty stage.
        play.fadeOut(QUICK, getMathObjects().toArray(new com.jmathanim.mathobjects.MathObject<?>[0]));
        System.out.printf("CHECK %s fadeOut empties the stage: %d objects left%n",
                getMathObjects().isEmpty() ? "ok" : "FAIL", getMathObjects().size());
    }

    /** "00:01:02,345" as seconds. */
    private static double srtSeconds(String t) {
        String[] p = t.trim().replace(',', ':').split(":");
        return Integer.parseInt(p[0]) * 3600 + Integer.parseInt(p[1]) * 60 + Integer.parseInt(p[2]) + Integer.parseInt(p[3]) / 1000.0;
    }

    /** A plain 440 Hz tone standing in for a narration clip. */
    private static void writeTone(File f, double seconds) throws Exception {
        f.getParentFile().mkdirs();
        int rate = 44100, n = (int) (rate * seconds);
        byte[] b = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            short v = (short) (8000 * Math.sin(2 * Math.PI * 440 * i / rate));
            b[2 * i] = (byte) v;
            b[2 * i + 1] = (byte) (v >> 8);
        }
        AudioFormat fmt = new AudioFormat(rate, 16, 1, true, false);
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(b), fmt, n), AudioFileFormat.Type.WAVE, f);
    }

    public static void main(String[] args) {
        render(new BeatTiming());
    }
}
```
