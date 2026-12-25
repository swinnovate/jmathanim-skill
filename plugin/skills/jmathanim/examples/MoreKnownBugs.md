# MoreKnownBugs

rules/known-bugs.md, rules/layout.md and rules/animation.md: probes for traps found while building a timeline short. Prints which anchors setToAnchor accepts, whether a flagged fade on a second object shows up, how tall a sliver gets while it morphs into a bar, and whether scaling about the left edge keeps that edge fixed.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `MoreKnownBugs.java` beside your scenes and change its `package` line.

**This scene reproduces library bugs on purpose. Read it to understand a bug, but never copy code from it.**

```java
package examples;

import com.jmathanim.animations.Animation;
import com.jmathanim.animations.Commands;
import com.jmathanim.animations.transform.Transform;
import com.jmathanim.basic.Rect;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.mathobjects.updaters.AlwaysUpdater;
import com.jmathanim.styling.JMColor;
import java.util.ArrayList;
import java.util.List;
import starter.StarterScene;

/**
 * rules/known-bugs.md, rules/layout.md and rules/animation.md: probes for traps found while
 * building a timeline short. Prints which anchors setToAnchor accepts, whether a flagged fade on
 * a second object shows up, how tall a sliver gets while it morphs into a bar, and whether
 * scaling about the left edge keeps that edge fixed. Also: whether a {#0} counter set from an
 * updater redraws, and whether Commands.setColor keeps an object's layer.
 */
public class MoreKnownBugs extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        // 1. setToAnchor: which anchors throw instead of placing the object
        List<String> broken = new ArrayList<>();
        for (AnchorType a : AnchorType.values()) {
            try {
                Shape.square().scale(0.2).setToAnchor(a, Vec.to(0, 0));
            } catch (RuntimeException e) {
                broken.add(a.name());
            }
        }
        System.out.printf("CHECK %s setToAnchor throws for %s%n",
                broken.containsAll(List.of("DIAG1", "DIAG2", "DIAG3", "DIAG4")) ? "ok" : "changed", broken);
        Shape box = Shape.square().scale(0.2);
        box.stack().withDestinyAnchor(AnchorType.DIAG3).toObject(Shape.square().scale(0.4));
        System.out.println("CHECK ok stack().withDestinyAnchor(DIAG3) places without throwing");

        // 2. setUseObjectState(false) on a fade of a *different* object than the one animated beside it
        TextMathObject flagged = fadeBesideGrow(-0.5, true);
        TextMathObject plain = fadeBesideGrow(0.2, false);
        double fa = flagged.getMp().getDrawColor().getAlpha(), pa = plain.getMp().getDrawColor().getAlpha();
        System.out.printf("CHECK %s fadeIn of a second object: with setUseObjectState(false) alpha=%.2f, without alpha=%.2f%n",
                fa < 0.5 && pa > 0.99 ? "ok" : "changed", fa, pa);
        waitSeconds(1);
        clear();

        // 3. Morphing a thin sliver into a wide bar: how tall it gets on the way
        Shape full = Shape.rectangle(Rect.make(-1.5, -0.1, 1.5, 0.1));
        Shape sliver = Shape.rectangle(Rect.make(-1.5, -0.1, -1.47, 0.1));
        sliver.setFillColor("#4C9BE8").setDrawColor("#4C9BE8");
        full.setFillColor("#4C9BE8").setDrawColor("#4C9BE8");
        add(sliver);
        tallest = 0;
        measuring = true;
        play.transform(STANDARD, sliver, full);   // the glitch only shows when played, not when stepped by hand
        measuring = false;
        System.out.printf("CHECK %s Transform sliver->bar (height 0.20): tallest on screen mid-morph %.2f%n",
                tallest > 0.4 ? "ok" : "changed", tallest);
        clear();

        // 4. Recipe: grow a bar from its left edge by scaling about that edge
        Shape bar = full.copy();
        Rect before = bar.getBoundingBox();
        Vec left = Vec.to(before.xmin, (before.ymin + before.ymax) / 2);   // middle of the left edge
        bar.scale(left, 0.01, 1);
        add(bar);
        play.run(Commands.scale(STANDARD, left, 100, 1, 1, bar));
        Rect r = bar.getBoundingBox();
        System.out.printf("CHECK %s grow from left edge: xmin=%.3f (want -1.500), width=%.3f (want 3.000)%n",
                Math.abs(r.xmin + 1.5) < 1e-6 && Math.abs(r.getWidth() - 3) < 1e-6 ? "ok" : "FAIL", r.xmin, r.getWidth());

        // 5. fadeOut: does the object leave the stage?
        play.fadeOut(QUICK, bar);
        System.out.printf("CHECK ok after fadeOut the object is %s%n", getMathObjects().contains(bar) ? "still on stage" : "removed");
        clear();

        // 6. Transform replaces its source; a later fadeOut that still lists the source puts it back on screen.
        Shape src = Shape.rectangle(Rect.make(-1.5, -0.2, -0.9, 0.2)).setFillColor("#4C9BE8").setDrawColor("#4C9BE8");
        Shape dst = Shape.rectangle(Rect.make(0.9, -0.2, 1.5, 0.2)).setFillColor("#4C9BE8").setDrawColor("#4C9BE8");
        add(src);
        play.run(Transform.make(STANDARD, src, dst));
        boolean srcGone = !getMathObjects().contains(src);
        watched = src;
        seen = false;
        play.run(Commands.fadeOut(QUICK, src, dst));                  // the section's fade-out list still names src
        boolean naive = seen;
        clear();
        add(src);
        play.run(Transform.make(STANDARD, src, dst));
        seen = false;
        MathObject<?>[] onStage = java.util.stream.Stream.of(src, dst).filter(getMathObjects()::contains).toArray(MathObject<?>[]::new);
        play.run(Commands.fadeOut(QUICK, onStage));                   // recipe: fade only what is on stage
        boolean filtered = seen;
        clear();
        add(src);
        remove(src);
        seen = false;
        play.run(Commands.fadeOut(QUICK, src));                        // the same after a plain remove()
        boolean afterRemove = seen;
        watched = null;
        System.out.printf("CHECK %s Transform removed its source (%s); fading it out later shows it again: %s; after remove(): %s; fading only what is on stage: %s%n",
                srcGone && naive && afterRemove && !filtered ? "ok" : "changed", srcGone ? "yes" : "no", naive ? "yes" : "no",
                afterRemove ? "yes" : "no", filtered ? "shows it" : "does not");
        clear();

        // 7. A {#0} counter whose value an updater sets each frame from another object
        Shape mover = Shape.circle().scale(0.03).moveTo(Vec.to(-1.5, -0.6));
        TextMathObject alone = counterFollowing(mover, 0.3, false, false);
        TextMathObject depending = counterFollowing(mover, 0, true, false);
        TextMathObject redrawn = counterFollowing(mover, -0.3, false, true);
        add(mover, alone, depending, redrawn);
        play.run(Commands.shift(STANDARD, 3, 0, mover));
        waitSeconds(0.5);
        String want = String.valueOf(Math.round(100 * mover.getCenter().getX()));
        System.out.printf("CHECK %s counter set in an updater, value %s: alone shows '%s', with dependingOn '%s' (a frame behind), with performMathObjectUpdateActions() '%s'%n",
                !alone.getText().equals(want) && !depending.getText().equals(want) && redrawn.getText().equals(want) ? "ok" : "changed",
                want, alone.getText(), depending.getText(), redrawn.getText());
        clear();

        // 8. Commands.setColor and the layer: a shape put under text with setLayer(-1)
        Shape under = Shape.square().scale(0.5).setFillColor("#CFE8D5").setLayer(-1);
        int layerBefore = under.getLayer();
        add(under);
        play.run(Commands.setColor(QUICK, JMColor.parse("#C62828"), JMColor.parse("#F6D3D3"), under));
        int layerAfter = under.getLayer();
        System.out.printf("CHECK %s Commands.setColor resets the layer: %d before, %d after%n",
                layerBefore == -1 && layerAfter == 0 ? "ok" : "changed", layerBefore, layerAfter);
    }

    /** "{#0}" showing 100 × mover's x, set from an updater: plain, with dependingOn(mover), or redrawn by hand. */
    private TextMathObject counterFollowing(Shape mover, double y, boolean depend, boolean redraw) {
        TextMathObject t = text("{#0}", BODY).setArgumentFormat(0, "0");
        t.moveTo(Vec.to(1, y));
        AlwaysUpdater u = AlwaysUpdater.make(m -> {
            t.getArg(0).setValue(100 * mover.getCenter().getX());
            if (redraw) t.performMathObjectUpdateActions();
            return true;
        });
        t.registerUpdater(depend ? u.dependingOn(mover) : u);
        return t;
    }

    private MathObject<?> watched;
    private boolean seen;

    /** A box grows while a label fades in beside it, in one play.run; the label's fade optionally flagged. */
    private TextMathObject fadeBesideGrow(double y, boolean flag) {
        Shape grows = Shape.rectangle(Rect.make(-1.5, y - 0.12, 0, y + 0.12)).setFillColor("#DCE9F5");
        TextMathObject label = text(flag ? "flagged fade" : "plain fade", BODY);
        label.stack().withGaps(0.1).withDestinyAnchor(AnchorType.RIGHT).toObject(grows);
        Vec left = Vec.to(-1.5, y);
        grows.scale(left, 0.01, 1);
        add(grows);
        Animation fade = Commands.fadeIn(STANDARD, label);
        if (flag) fade.setUseObjectState(false);
        play.run(Commands.scale(STANDARD, left, 100, 1, 1, grows), fade);
        return label;
    }

    private boolean measuring;
    private double tallest;

    /** While measuring, records the tallest object on stage at every rendered frame. */
    @Override
    public void advanceFrame() {
        super.advanceFrame();
        if (measuring)
            for (MathObject<?> m : getMathObjects()) tallest = Math.max(tallest, m.getBoundingBox().getHeight());
        if (watched != null && getMathObjects().contains(watched)) seen = true;
    }

    private void clear() {
        for (MathObject<?> m : getMathObjects().toArray(new MathObject<?>[0])) remove(m);
    }

    public static void main(String[] args) {
        render(new MoreKnownBugs());
    }
}
```
