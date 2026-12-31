# Dynamic

rules/dynamic.md: counters, a value driving a follower and its label, trails, continuous motion.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `Dynamic.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.ScalarAnimation;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.mathobjects.shapes.FunctionGraph;
import com.jmathanim.mathobjects.shapes.ParametricCurve;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.LatexMathObject;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.mathobjects.updateableobjects.Trail;
import com.jmathanim.mathobjects.updaters.AlwaysUpdater;
import com.jmathanim.utils.Scalar;
import starter.StarterScene;

/** rules/dynamic.md: counters, a value driving a follower and its label, trails, continuous motion. */
public class Dynamic extends StarterScene {

    @Override
    public void setupSketch() {
        java.util.Locale.setDefault(java.util.Locale.GERMANY);   // as on a machine set to German: decimal comma
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        // dynamic.md: configure() fixes the number format, so "0.0" prints a point on any machine.
        TextMathObject share = TextMathObject.make("{#0} kg", BODY).setFont(FONT).setArgumentFormat(0, "0.0");
        share.getArg(0).setValue(2.4);
        String shown = share.getArgumentFormat(0).format(share.getArg(0).getValue());
        System.out.printf("CHECK %s decimal point under a German default locale: \"%s\"%n",
                shown.equals("2.4") ? "ok" : "FAIL", shown);

        // Counters: plain text with two numbers, and LaTeX.
        TextMathObject co2 = TextMathObject.make("CO2: {#0} ppm in {#1}", TITLE).setFont(FONT)
                .setArgumentFormat(0, "0").setArgumentFormat(1, "0");
        co2.moveTo(Vec.to(0, 0.5));
        LatexMathObject temp = LatexMathObject.make("$\\Delta T = {#0}$").scale(0.6);
        temp.moveTo(Vec.to(0, -0.2));
        add(co2, temp);
        play.scalar(STANDARD, 315, 420, co2.getArg(0));
        play.scalar(QUICK, 1958, 2023, co2.getArg(1));
        play.scalar(STANDARD, 0, 1.2, temp.getArg(0));
        System.out.printf("CHECK %s text counter ended at %.0f / %.0f%n",
                co2.getArg(0).getValue() == 420 && co2.getArg(1).getValue() == 2023 ? "ok" : "FAIL",
                co2.getArg(0).getValue(), co2.getArg(1).getValue());
        System.out.printf("CHECK %s LaTeX counter ended at %.2f, getArgumentFormat(0) is %s%n",
                Math.abs(temp.getArg(0).getValue() - 1.2) < 1e-9 ? "ok" : "FAIL", temp.getArg(0).getValue(), temp.getArgumentFormat(0));
        waitSeconds(0.5);
        remove(co2, temp);

        // Two counters over different ranges at the same time: one ScalarAnimation each, in one play.run.
        TextMathObject slots = TextMathObject.make("A: {#0}   B: {#1}", TITLE).setFont(FONT)
                .setArgumentFormat(0, "0").setArgumentFormat(1, "0");
        slots.center();
        add(slots);
        int before = getFrameCount();
        play.run(ScalarAnimation.make(STANDARD, 7, 5, slots.getArg(0)),
                 ScalarAnimation.make(STANDARD, 4, 2, slots.getArg(1)));
        double took = (getFrameCount() - before) / (double) fps;
        System.out.printf("CHECK %s two counters ended at %.0f and %.0f in %.2fs (want 5 and 2 in 2s, together)%n",
                slots.getArg(0).getValue() == 5 && slots.getArg(1).getValue() == 2 && Math.abs(took - STANDARD) < 0.1 ? "ok" : "FAIL",
                slots.getArg(0).getValue(), slots.getArg(1).getValue(), took);
        remove(slots);

        // A value driving a dot along a curve, a label riding above it, and a trail behind it.
        FunctionGraph g = FunctionGraph.make(t -> 0.5 * Math.sin(Math.PI * t), -1.5, 1.5).setDrawColor("#BBBBBB");
        Scalar x = Scalar.make(-1.5);
        Shape dot = Shape.circle().scale(0.04).setColor("#C62828");
        dot.registerUpdater(AlwaysUpdater.make(m -> {
            m.moveTo(Vec.to(x.getValue(), g.getFunctionValue(x.getValue())));
            return true;
        }).dependingOn(x));
        TextMathObject y = TextMathObject.make("{#0}", BODY).setFont(FONT).setArgumentFormat(0, "0.00");
        y.registerUpdater(AlwaysUpdater.make(m -> {
            y.getArg(0).setValue(g.getFunctionValue(x.getValue()));
            y.performMathObjectUpdateActions();   // redraw now: on its own the text lags a frame (known-bugs.md)
            m.stack().withGaps(0.03).withDestinyAnchor(AnchorType.UPPER).toObject(dot);
            return true;
        }).dependingOn(x));
        dot.moveTo(Vec.to(-1.5, g.getFunctionValue(-1.5)));
        Trail trail = Trail.make(dot);
        trail.setDrawColor("#E07B39").setThickness(6);
        add(g, trail, dot, y);
        play.scalar(LONG, -1.5, 1.5, x);
        Vec first = trail.getPath().get(0).getV();
        String want = y.getArgumentFormat(0).format(g.getFunctionValue(x.getValue()));
        System.out.printf("CHECK %s dot ended at (%.2f, %.2f), label above it shows %s (want %s), trail starts at (%.2f, %.2f)%n",
                Math.abs(dot.getCenter().getX() - 1.5) < 0.01 && y.getBoundingBox().ymin > dot.getBoundingBox().ymax
                        && y.getText().equals(want) && Math.abs(first.getX() + 1.5) < 0.01 ? "ok" : "FAIL",
                dot.getCenter().getX(), dot.getCenter().getY(), y.getText(), want, first.getX(), first.getY());
        remove(g, trail, dot, y);

        // Continuous motion: half a turn a second, through a plain wait.
        Shape fan = Shape.regularInscribedPolygon(3).scale(0.4).setColor("#1F6FB2");
        Vec tip0 = fan.getPath().get(0).getV().copy();
        fan.registerUpdater(AlwaysUpdater.make(m -> { m.rotate(Math.PI * getDt()); return true; }));
        add(fan);
        waitSeconds(1);
        Vec tip = fan.getPath().get(0).getV();
        double cos = (tip.getX() * tip0.getX() + tip.getY() * tip0.getY()) / (tip.norm() * tip0.norm());
        System.out.printf("CHECK %s getDt() updater turned the fan half a turn in 1 s (cos of the angle %.2f, expect -1)%n",
                cos < -0.95 ? "ok" : "FAIL", cos);
        waitSeconds(1);
        remove(fan);

        // Shapes that change every frame: one Scalar drives an opening arc and the dot at its end.
        Scalar theta = Scalar.make(0);
        ParametricCurve arc = ParametricCurve.make(
                (s, w) -> 0.5 * Math.cos(s * w), (s, w) -> 0.5 * Math.sin(s * w), (s, w) -> 0.0, 0, 1, 80);
        arc.setDrawColor("#E07B39").setThickness(6);
        arc.registerUpdater(AlwaysUpdater.make(m -> { arc.setValue(Math.max(theta.getValue(), 1e-4)); return true; })
                .dependingOn(theta));
        Shape end = Shape.circle().scale(0.04).setColor("#1F6FB2");
        end.registerUpdater(AlwaysUpdater.make(m -> {
            m.moveTo(0.5 * Math.cos(theta.getValue()), 0.5 * Math.sin(theta.getValue()));
            return true;
        }).dependingOn(theta));
        add(arc, end);
        playAnimation(ScalarAnimation.make(LONG, 0, Math.PI, theta));
        com.jmathanim.basic.Rect b = arc.getBoundingBox();
        System.out.printf("CHECK %s arc opened to pi: x %.2f..%.2f, y %.2f..%.2f (want -0.50..0.50, 0.00..0.50); dot at (%.2f, %.2f)%n",
                Math.abs(b.xmin + 0.5) < 0.02 && Math.abs(b.xmax - 0.5) < 0.02 && Math.abs(b.ymax - 0.5) < 0.02
                        && Math.abs(end.getCenter().getX() + 0.5) < 0.01 ? "ok" : "FAIL",
                b.xmin, b.xmax, b.ymin, b.ymax, end.getCenter().getX(), end.getCenter().getY());
        waitSeconds(0.5);
    }

    public static void main(String[] args) {
        render(new Dynamic());
    }
}
```
