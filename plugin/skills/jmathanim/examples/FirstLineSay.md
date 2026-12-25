# FirstLineSay

rules/timing-and-beats.md: say() as the very first line of a scene. Before the first frame the library's frame rate is still 0, so the starter must take it from the config: the first beat must last as long as its clip, and its caption must not be stamped 00:00 --> 00:00.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `FirstLineSay.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.mathobjects.text.TextMathObject;
import java.io.File;
import java.nio.file.Files;
import java.util.List;
import starter.StarterScene;

/**
 * rules/timing-and-beats.md: say() as the very first line of a scene. Before the first frame the
 * library's frame rate is still 0, so the starter must take it from the config: the first beat must
 * last as long as its clip, and its caption must not be stamped 00:00 --> 00:00.
 */
public class FirstLineSay extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        double clip = say("The very first line of the scene.", "The very first line of the scene.");
        TextMathObject t = text("first beat", BODY);
        play.fadeIn(QUICK, t);
        endBeat();
        double lasted = getFrameCount() / (double) config.getFps();
        System.out.printf("CHECK %s first say(): clip %.2fs, beat lasted %.2fs%n", clip > 0 && lasted >= clip ? "ok" : "FAIL", clip, lasted);

        File srt = new File("media", getClass().getSimpleName() + "_" + config.getMediaHeight() + ".srt");
        List<String> times = Files.readAllLines(srt.toPath()).stream().filter(l -> l.contains(" --> ")).toList();
        String last = times.isEmpty() ? "none" : times.get(times.size() - 1);
        System.out.printf("CHECK %s first caption cue ends after 0: %s%n", !times.isEmpty() && !last.endsWith("00:00:00,000") ? "ok" : "FAIL", last);

        // -Dtiming=true: one TIMING line per beat, clip against animations. A short beat and an overrun.
        System.setProperty("timing", "true");
        String fits = timingOf(1.5, QUICK), overruns = timingOf(0.5, 2.0);
        System.clearProperty("timing");
        System.out.printf("CHECK %s timing report: \"%s\" | \"%s\"%n",
                fits.contains("held") && overruns.contains("OVERRUN") ? "ok" : "FAIL", fits, overruns);
        waitSeconds(0.5);
    }

    /** One beat of {@code clip} seconds holding a fade of {@code anim} seconds; returns its TIMING line. */
    private String timingOf(double clip, double anim) {
        beat(clip);
        play.fadeIn(anim, text("beat", BODY));
        java.io.PrintStream out = System.out;
        java.io.ByteArrayOutputStream captured = new java.io.ByteArrayOutputStream();
        System.setOut(new java.io.PrintStream(captured, true));
        try {
            endBeat();
        } finally {
            System.setOut(out);
        }
        return captured.toString().lines().filter(l -> l.startsWith("TIMING")).findFirst().orElse("");
    }

    public static void main(String[] args) {
        render(new FirstLineSay());
    }
}
```
