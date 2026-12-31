# MotionDesign

rules/motion-design.md: easing, focus by dimming, annotations, camera zoom, scene transitions.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `MotionDesign.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.Commands;
import com.jmathanim.animations.Concatenate;
import com.jmathanim.basic.Rect;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AlignType;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.OrientationType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.styling.JMColor;
import java.util.function.DoubleUnaryOperator;
import starter.StarterScene;

/** rules/motion-design.md: easing, focus by dimming, annotations, camera zoom, scene transitions. */
public class MotionDesign extends StarterScene {

    /** Fast start, gentle stop: for things arriving. */
    private static final DoubleUnaryOperator EASE_OUT = t -> 1 - Math.pow(1 - t, 3);

    private static final String INK = "#222222", DIM = "#BBBBBB", ACCENT = "#C62828", MARKER = "#FFE38A";

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        // ── Scene A: three steps; focus each one, annotate, zoom ─────────────
        TextMathObject title = text("Three steps", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);
        TextMathObject s1 = text("1. Encode the input", BODY), s2 = text("2. Predict the hidden state", BODY),
                s3 = text("3. Compare with the target", BODY);
        MathObjectGroup steps = MathObjectGroup.make(s1, s2, s3);
        steps.setLayout(LayoutType.LLOWER, 0.12);
        steps.stack().withGaps(0.25).withDestinyAnchor(AnchorType.LOWER).toObject(title);
        steps.align(getMathView(), AlignType.HCENTER);
        MathObjectGroup sceneA = MathObjectGroup.make(title, steps);

        // Ease-out entrance: slide up a little while fading in, arriving quickly and settling.
        steps.shift(0, -0.15);
        play.showCreation(LONG, title);
        add(steps);
        play.run(Commands.shift(STANDARD, 0, 0.15, steps).setLambda(EASE_OUT),
                Commands.fadeIn(STANDARD, steps).setUseObjectState(false));

        // Focus: dim everything except the step being discussed.
        playAnimation(Commands.setColor(QUICK, JMColor.parse(DIM), JMColor.parse(DIM), MathObjectGroup.make(s1, s3)));
        waitSeconds(1);

        // Annotations on step 2.
        Rect w = s2.getBoundingBox();
        Shape underline = Shape.segment(Vec.to(w.xmin, w.ymin - 0.015), Vec.to(w.xmax, w.ymin - 0.015))
                .setDrawColor(ACCENT).setThickness(4);
        play.showCreation(QUICK, underline);

        Shape marker = Shape.rectangle(w.addGap(0.02, 0.005)).setDrawColor(MARKER).setFillColor(MARKER).setThickness(0);
        marker.setLayer(-1);                                   // behind the text
        playAnimation(Commands.growIn(QUICK, 0, OrientationType.HORIZONTAL, marker));

        Shape ring = Shape.circle().scale(w.getWidth() * 0.62, w.getHeight() * 1.6)
                .setDrawColor(ACCENT).setFillAlpha(0).setThickness(4);
        ring.setCenter(s2.getCenter());
        play.showCreation(QUICK, ring);

        Shape box = Shape.rectangle(steps.getBoundingBox().addGap(0.08, 0.06)).setDrawColor(INK).setFillAlpha(0).setThickness(3);
        play.showCreation(QUICK, box);
        play.fadeOut(QUICK, MathObjectGroup.make(underline, ring, box));
        remove(underline, ring, box);

        // Camera: zoom onto the focused line, hold, come back.
        Rect home = getMathView().copy();
        play.zoomToRect(STANDARD, s2.getBoundingBox().addGap(0.4, 0.25));
        waitSeconds(1);
        play.zoomToRect(STANDARD, home);
        playAnimation(Commands.setColor(QUICK, JMColor.parse(INK), JMColor.parse(INK), MathObjectGroup.make(s1, s3)));
        sceneA.add(marker);

        // ── Transition 1: crossfade to scene B ──────────────────────────────
        TextMathObject b = text("Scene B arrives by crossfade", TITLE);
        b.center();
        play.run(Commands.fadeOut(STANDARD, sceneA), Commands.fadeIn(STANDARD, b));
        remove(sceneA);
        waitSeconds(1);

        // ── Transition 2: slide B out left while C slides in from the right ─
        TextMathObject c = text("Scene C slides in", TITLE);
        c.center().shift(4, 0);                                // start one screen width to the right
        play.run(Commands.shift(STANDARD, -4, 0, b), Commands.shift(STANDARD, -4, 0, c));
        remove(b);
        waitSeconds(1);

        // ── Swapping a heading in place: a crossfade shows both words on top of each other ─
        TextMathObject h1 = text("Step one", TITLE), h2 = text("Step two", TITLE);
        h1.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);
        h2.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);
        TextMathObject h3 = h1.copy();
        add(h1);
        watch = new TextMathObject[] {h1, h2};
        play.run(Commands.fadeOut(QUICK, h1), Commands.fadeIn(QUICK, h2));          // crossfade: overlaps
        int crossfade = bothVisible;
        watch = new TextMathObject[] {h2, h3};
        bothVisible = 0;
        int swapStart = getFrameCount();
        playAnimation(Concatenate.make(Commands.fadeOut(QUICK / 2, h2), Commands.fadeIn(QUICK / 2, h3)));  // out, then in: 1 s in all
        double swapSeconds = (getFrameCount() - swapStart) / (double) config.getFps();
        watch = null;
        System.out.printf("CHECK %s heading swap: both words visible for %d frames with a crossfade, %d with Concatenate; took %.2fs; new heading alpha %.2f%n",
                crossfade > 0 && bothVisible == 0 && Math.abs(swapSeconds - QUICK) < 0.1 && alpha(h3) > 0.99 ? "ok" : "FAIL", crossfade, bothVisible, swapSeconds, alpha(h3));
        waitSeconds(1);

        checkEasing();
    }

    private TextMathObject[] watch;
    private int bothVisible;

    /** While watching two headings, counts the frames where both are visible at once. */
    @Override
    public void advanceFrame() {
        super.advanceFrame();
        if (watch != null && getMathObjects().contains(watch[0]) && getMathObjects().contains(watch[1])
                && alpha(watch[0]) > 0.1 && alpha(watch[1]) > 0.1) bothVisible++;
    }

    private static double alpha(TextMathObject t) {
        return t.getMp().getDrawColor().getAlpha();
    }

    /** Defaults differ by animation: moves ease in and out (smooth), fades run linearly. */
    private static void checkEasing() {
        double move = Commands.shift(1, 1, 0, Shape.circle()).getLambda().applyAsDouble(0.25);
        double fade = Commands.fadeIn(1, Shape.circle()).getLambda().applyAsDouble(0.25);
        boolean ok = Math.abs(move - 0.184) < 0.01 && Math.abs(fade - 0.25) < 0.01;
        System.out.printf("CHECK %s at t=0.25: shift default %.3f (smooth), fadeIn default %.3f (linear), ease-out %.3f%n",
                ok ? "ok" : "changed", move, fade, EASE_OUT.applyAsDouble(0.25));
    }

    public static void main(String[] args) {
        render(new MotionDesign());
    }
}
```
