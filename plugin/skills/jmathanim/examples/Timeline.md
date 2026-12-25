# Timeline

rules/charts.md "Timelines": rows of bars on a time axis. Time maps to x through one function; row names, ticks and bar labels are placed relative to it. Bars grow from their left edge. Checks that every bar ends exactly where its start and end times map to.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `Timeline.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.Animation;
import com.jmathanim.animations.Commands;
import com.jmathanim.basic.Rect;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import starter.StarterScene;

/**
 * rules/charts.md "Timelines": rows of bars on a time axis. Time maps to x through one function;
 * row names, ticks and bar labels are placed relative to it. Bars grow from their left edge.
 * Checks that every bar ends exactly where its start and end times map to.
 */
public class Timeline extends StarterScene {

    private static final double SPAN = 10;      // the time the axis shows (seconds, ms, days...)
    private static final double BAR_H = 0.22;   // bar height; rows are BAR_H + 0.28 apart
    private double x0, x1;                       // where time 0 and time SPAN fall

    /** Time to x. The one place typed coordinates are right: x *is* the data. */
    private double tx(double t) {
        return x0 + (x1 - x0) * t / SPAN;
    }

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject title = text("Two tasks, one timeline", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        // Row names take the left of the safe area; the axis takes the rest.
        String[] rows = {"Task A", "Task B"};
        TextMathObject[] names = new TextMathObject[rows.length];
        double nameWidth = 0;
        for (int i = 0; i < rows.length; i++) {
            names[i] = text(rows[i], BODY);
            nameWidth = Math.max(nameWidth, names[i].getWidth());
        }
        Rect safe = safeArea();
        x0 = safe.xmin + nameWidth + 0.12;
        x1 = safe.xmax - 0.1;   // room for the last tick label, which is centred on its tick
        double[] rowY = new double[rows.length];
        for (int i = 0; i < rows.length; i++) {
            rowY[i] = 0.35 - i * (BAR_H + 0.28);
            names[i].setToAnchor(AnchorType.RIGHT, Vec.to(x0 - 0.12, rowY[i]));
        }

        // Axis under the last row, a tick every 2, tick labels under the ticks.
        double axisY = rowY[rows.length - 1] - BAR_H / 2 - 0.2;
        Shape axis = Shape.segment(Vec.to(x0, axisY), Vec.to(x1, axisY)).setDrawColor("#888888");
        MathObjectGroup ticks = MathObjectGroup.make();
        for (int t = 0; t <= SPAN; t += 2) {
            Shape tick = Shape.segment(Vec.to(tx(t), axisY), Vec.to(tx(t), axisY - 0.04)).setDrawColor("#888888");
            TextMathObject label = text(t + " s", SMALL);
            label.stack().withGaps(0.03).withDestinyAnchor(AnchorType.LOWER).toObject(tick);
            ticks.add(tick, label);
        }

        beat(2);
        play.showCreation(STANDARD, title);
        play.run(Commands.fadeIn(QUICK, MathObjectGroup.make(names)), Commands.fadeIn(QUICK, axis, ticks));
        endBeat();

        // Bars: start and end times, row, colour, label. Each grows from its left edge.
        Shape a = bar(0, 6, rowY[0], "#2F6FB2");
        Shape b1 = bar(1, 3, rowY[1], "#B5651D");
        Shape b2 = bar(3, 9, rowY[1], "#2F6FB2");
        boolean exact = true;
        for (Object[] spec : new Object[][] {{a, 0.0, 6.0, "Frame A"}, {b1, 1.0, 3.0, "Wait"}, {b2, 3.0, 9.0, "Frame B"}}) {
            Shape bar = (Shape) spec[0];
            TextMathObject label = text((String) spec[3], BODY).setColor("#FFFFFF");
            label.stack().withDestinyAnchor(AnchorType.CENTER).toObject(bar);   // placed on the full-size bar
            beat(1.5);
            play.run(growFromLeft(STANDARD, bar));
            play.fadeIn(QUICK, label);                                          // added after the bar: drawn on top
            endBeat();
            Rect r = bar.getBoundingBox();
            exact &= Math.abs(r.xmin - tx((double) spec[1])) < 1e-6 && Math.abs(r.xmax - tx((double) spec[2])) < 1e-6;
        }
        System.out.printf("CHECK %s bars end exactly at their mapped times (x0 %.3f, x1 %.3f)%n", exact ? "ok" : "FAIL", x0, x1);
        waitSeconds(1);
    }

    /** A bar from time a to time b on the row at y. Built full size, so labels can be placed on it. */
    private Shape bar(double a, double b, double y, String fill) {
        return Shape.rectangle(Rect.make(tx(a), y - BAR_H / 2, tx(b), y + BAR_H / 2))
                .setFillColor(fill).setDrawColor(fill);
    }

    /** Squashes the bar onto its left edge, adds it, and returns the animation that grows it back (animation.md). */
    private Animation growFromLeft(double runTime, Shape bar) {
        Rect r = bar.getBoundingBox();
        Vec left = Vec.to(r.xmin, (r.ymin + r.ymax) / 2);
        bar.scale(left, 0.01, 1);
        add(bar);
        return Commands.scale(runTime, left, 100, 1, 1, bar);
    }

    public static void main(String[] args) {
        render(new Timeline());
    }
}
```
