# MoreAnimation

rules/animation.md: one object, two animations; effects; slide in/out; uncreate; paths; sequences; re-layout; equations.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `MoreAnimation.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.AnimationGroup;
import com.jmathanim.animations.Commands;
import com.jmathanim.animations.Concatenate;
import com.jmathanim.animations.MoveAlongPath;
import com.jmathanim.animations.WaitAnimation;
import com.jmathanim.animations.mathtransform.TransformMathExpression;
import com.jmathanim.animations.showcreation.ShowCreation;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.RotationType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.LatexMathObject;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.mathobjects.updaters.AlwaysUpdater;
import com.jmathanim.utils.layouts.BoxLayout;
import java.util.function.DoubleUnaryOperator;
import starter.StarterScene;

/** rules/animation.md: one object, two animations; effects; slide in/out; uncreate; paths; sequences; re-layout; equations. */
public class MoreAnimation extends StarterScene {

    private static final DoubleUnaryOperator EASE_OUT = t -> 1 - Math.pow(1 - t, 3);

    // Spy: an invisible object whose updater records the watched shape every frame.
    private Shape watched;
    private double minAlpha, maxY, maxH;
    private boolean measuring;

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        Shape spy = Shape.circle().scale(0.01).setFillAlpha(0).setDrawAlpha(0);
        spy.registerUpdater(AlwaysUpdater.make(m -> {
            if (watched != null) {
                minAlpha = Math.min(minAlpha, watched.getFillColor().getAlpha());
                maxY = Math.max(maxY, watched.getCenter().getY());
            }
            if (measuring)   // everything on stage, in case a morph draws through a stand-in object
                for (com.jmathanim.mathobjects.MathObject<?> o : getMathObjects())
                    if (o != m) maxH = Math.max(maxH, o.getBoundingBox().getHeight());
            return true;
        }));
        add(spy);

        // 1. Two animations on one object: each restores the object's saved state every frame,
        //    so in one group only the last one shows. Put the mover first, mark the fade stateless.
        Shape card = roundedRectangle(1.2, 0.5, 0.06).setFillColor("#CFE3F5").setDrawColor("#1F6FB2");
        card.shift(0, -0.15);                                 // start lower, glide up
        watch(card);
        play.run(AnimationGroup.make(Commands.fadeIn(QUICK, card), Commands.shift(QUICK, 0, 0.15, card)));
        System.out.printf("CHECK %s fadeIn + shift in one group: fade lost (lowest alpha %.2f)%n", minAlpha > 0.9 ? "ok" : "changed", minAlpha);
        remove(card);
        card.shift(0, -0.15);
        watch(card);
        play.run(AnimationGroup.make(
                Commands.shift(QUICK, 0, 0.15, card).setLambda(EASE_OUT),
                Commands.fadeIn(QUICK, card).setUseObjectState(false)));
        System.out.printf("CHECK %s shift first + fadeIn.setUseObjectState(false): fades (lowest alpha %.2f) and lands at y=%.2f%n",
                minAlpha < 0.3 && Math.abs(card.getCenter().getY()) < 0.01 ? "ok" : "FAIL", minAlpha, card.getCenter().getY());

        // 2. Effects on a move: a hop and a spin, added before any setLambda.
        watch(card);
        playAnimation(Commands.shift(STANDARD, 1.2, 0, card).addJumpEffect(0.4).addRotationEffect(1));
        System.out.printf("CHECK %s addJumpEffect(0.4) peaked at y=%.2f, landed at y=%.2f%n",
                maxY > 0.3 && Math.abs(card.getCenter().getY()) < 0.01 ? "ok" : "FAIL", maxY, card.getCenter().getY());

        // 3. Slide out to an edge (removes it), slide in from one, un-draw.
        playAnimation(Commands.moveOut(QUICK, ScreenAnchor.RIGHT, card));
        System.out.printf("CHECK %s moveOut removes the object: on stage=%s%n", isInScene(card) ? "FAIL" : "ok", isInScene(card));
        TextMathObject hello = text("Slides in from the left", TITLE);
        hello.center();
        playAnimation(Commands.moveIn(QUICK, ScreenAnchor.LEFT, hello));
        playAnimation(ShowCreation.make(QUICK, hello).setReversed(true));
        Shape ring = Shape.circle().scale(0.4).setDrawColor("#1F6FB2").setThickness(6).setFillAlpha(0);
        play.showCreation(QUICK, ring);
        playAnimation(ShowCreation.make(QUICK, ring).setReversed(true));
        System.out.printf("CHECK %s ShowCreation.setReversed(true) un-draws and removes: on stage=%s%n", isInScene(ring) ? "FAIL" : "ok", isInScene(ring));

        // 4. Along a path, turning with it. The object should point along +x to start.
        Shape road = Shape.circle().scale(0.7).setDrawColor("#BBBBBB").setFillAlpha(0);
        Shape car = Shape.polygon(Vec.to(0, -0.06), Vec.to(0.16, 0), Vec.to(0, 0.06)).setColor("#E07B39");
        add(road, car);
        playAnimation(MoveAlongPath.make(LONG, road, car, AnchorType.CENTER, RotationType.SMART, true));
        System.out.printf("CHECK %s MoveAlongPath ended at (%.2f, %.2f), the path's start%n",
                Math.hypot(car.getCenter().getX() - 0.7, car.getCenter().getY()) < 0.02 ? "ok" : "FAIL", car.getCenter().getX(), car.getCenter().getY());
        remove(road, car);

        // 5. A sequence inside one animation: wait, then pop in. Runtime is the sum.
        Shape dot = Shape.circle().scale(0.1).setColor("#2E7D32");
        int before = getFrameCount();
        playAnimation(Concatenate.make(WaitAnimation.make(QUICK), Commands.growIn(QUICK, dot)));
        double took = (getFrameCount() - before) / (double) fps;
        System.out.printf("CHECK %s Concatenate(wait 1 s, growIn 1 s) took %.2fs%n", Math.abs(took - 2) < 0.15 ? "ok" : "FAIL", took);
        remove(dot);

        // 5b. fadeIn has no addDelayEffect: one fadeIn per object in a group, and stagger the group.
        Shape[] row = new Shape[4];
        AnimationGroup fades = AnimationGroup.make();
        for (int i = 0; i < 4; i++) {
            row[i] = Shape.square().scale(0.15).setColor("#1F6FB2").moveTo(-0.6 + 0.4 * i, -0.6);
            fades.add(Commands.fadeIn(QUICK, row[i]));
        }
        double[] lastWhenFirstDone = {-1};
        boolean[] started = {false};
        Shape spy2 = Shape.circle().scale(0.01).setFillAlpha(0).setDrawAlpha(0);
        spy2.registerUpdater(AlwaysUpdater.make(m -> {
            if (isInScene(row[0]) && row[0].getFillColor().getAlpha() < 0.5) started[0] = true;
            if (started[0] && lastWhenFirstDone[0] < 0 && row[0].getFillColor().getAlpha() > 0.99)
                lastWhenFirstDone[0] = isInScene(row[3]) ? row[3].getFillColor().getAlpha() : 0;
            return true;
        }));
        add(spy2);
        playAnimation(fades.addDelayEffect(0.6));
        System.out.printf("CHECK %s grouped fadeIns with addDelayEffect(0.6) stagger: last square at alpha %.2f when the first is done%n",
                lastWhenFirstDone[0] >= 0 && lastWhenFirstDone[0] < 0.5 ? "ok" : "FAIL", lastWhenFirstDone[0]);
        remove(spy2);
        remove(row);

        // 5c. The stage holds a group's members, not the group. Clear a section but keep a diagram.
        Shape n1 = Shape.circle().scale(0.12).moveTo(-0.5, -0.5), n2 = Shape.circle().scale(0.12).moveTo(0, -0.5);
        MathObjectGroup diagram = MathObjectGroup.make(n1, n2);
        Shape note = Shape.square().scale(0.12).moveTo(0.6, -0.5);
        play.showCreation(QUICK, diagram);
        add(note);
        boolean groupListed = getMathObjects().contains(diagram), membersListed = getMathObjects().contains(n1);
        java.util.Set<com.jmathanim.mathobjects.MathObject<?>> keep = new java.util.HashSet<>(diagram.getObjects());
        com.jmathanim.mathobjects.MathObject<?>[] gone = getMathObjects().stream().filter(m -> !keep.contains(m) && m != spy)
                .toArray(com.jmathanim.mathobjects.MathObject<?>[]::new);
        play.fadeOut(QUICK, gone);
        System.out.printf("CHECK %s group listed on stage=%s, members=%s; after clearing all but the diagram: diagram on stage=%s, note on stage=%s%n",
                !groupListed && membersListed && isInScene(n1) && isInScene(n2) && !isInScene(note) ? "ok" : "FAIL",
                groupListed, membersListed, isInScene(n1) && isInScene(n2), isInScene(note));
        remove(diagram);

        // 5d. Transform.make: a morph as an Animation, run beside another. Then turn about a chosen point.
        Shape morphFrom = Shape.square().scale(0.15).moveTo(-0.6, -0.5), morphTo = Shape.circle().scale(0.15).moveTo(0, -0.5);
        Shape turnedSq = Shape.square().scale(0.1).moveTo(0.6, -0.5);
        add(morphFrom, turnedSq);
        play.run(com.jmathanim.animations.transform.Transform.make(QUICK, morphFrom, morphTo), Commands.rotate(QUICK, Vec.to(0.6, -0.6), Math.PI, turnedSq));
        System.out.printf("CHECK %s Transform.make in play.run: square on stage=%s, circle on stage=%s; rotate about (0.6,-0.6) moved the square to (%.2f, %.2f)%n",
                !isInScene(morphFrom) && isInScene(morphTo) && Math.abs(turnedSq.getCenter().getY() + 0.7) < 0.01 ? "ok" : "FAIL",
                isInScene(morphFrom), isInScene(morphTo), turnedSq.getCenter().getX(), turnedSq.getCenter().getY());
        remove(morphTo, turnedSq);

        // 6. Re-arrange a group, landing centred: lay out a copy, then move each member to its twin.
        MathObjectGroup tiles = MathObjectGroup.make();
        for (int i = 0; i < 6; i++) tiles.add(Shape.square().scale(0.3).setColor(i % 2 == 0 ? "#1F6FB2" : "#E07B39"));
        tiles.setLayout(LayoutType.RIGHT, 0.1);
        tiles.center();
        add(tiles);
        MathObjectGroup goal = tiles.copy();
        goal.setLayout(BoxLayout.make(3, 0.1, 0.1));
        goal.center();
        AnimationGroup regroup = AnimationGroup.make();
        for (int i = 0; i < tiles.size(); i++) regroup.add(Commands.moveTo(STANDARD, goal.get(i).getCenter(), tiles.get(i)));
        playAnimation(regroup.addDelayEffect(0.3));
        System.out.printf("CHECK %s regrouped into 3 x 2, centre (%.2f, %.2f)%n",
                tiles.getCenter().norm() < 0.01 && Math.abs(tiles.getBoundingBox().getHeight() - 0.7) < 0.01 ? "ok" : "FAIL",
                tiles.getCenter().getX(), tiles.getCenter().getY());
        play.fadeOut(QUICK, tiles);

        // 7. Rearranging an equation: matching symbols glide, the rest fade.
        LatexMathObject from = LatexMathObject.make("$a+b=c$").scale(0.8), to = LatexMathObject.make("$a=c-b$").scale(0.8);
        from.center();
        to.center();
        add(from);
        TransformMathExpression tr = matchingTransform(LONG, from, to);
        playAnimation(tr);
        System.out.printf("CHECK %s matchingTransform: from on stage=%s, to on stage=%s%n",
                !isInScene(from) && isInScene(to) ? "ok" : "FAIL", isInScene(from), isInScene(to));
        waitSeconds(1);
        remove(to);

        // 8. fadeIn and growIn put an object on stage without add().
        Shape faded = Shape.square().scale(0.2), grown = Shape.square().scale(0.2).shift(0.5, 0);
        play.run(Commands.fadeIn(QUICK, faded), Commands.growIn(QUICK, grown));
        System.out.printf("CHECK %s fadeIn / growIn without add(): on stage %s / %s%n",
                isInScene(faded) && isInScene(grown) ? "ok" : "FAIL", isInScene(faded), isInScene(grown));
        remove(faded, grown);

        // 9. Move into a slot while shrinking to half. Two animations on the group vs one scale about a pivot.
        Vec slot = Vec.to(1.2, -0.6);
        MathObjectGroup naive = cells(), pivoted = cells();
        add(naive);
        play.run(Commands.moveTo(STANDARD, slot, naive), Commands.scale(STANDARD, 0.5, naive).setUseObjectState(false));
        Vec nEnd = naive.getCenter();
        double nW = naive.getBoundingBox().getWidth();
        remove(naive);
        add(pivoted);
        Vec c = pivoted.getCenter();
        double s = 0.5;
        Vec pivot = Vec.to((slot.getX() - s * c.getX()) / (1 - s), (slot.getY() - s * c.getY()) / (1 - s));   // the point that stays put
        play.run(Commands.scale(STANDARD, pivot, s, s, 1, pivoted));
        Vec pEnd = pivoted.getCenter();
        double pW = pivoted.getBoundingBox().getWidth(), want = cells().getBoundingBox().getWidth() * s;
        System.out.printf("CHECK %s slot (1.20, -0.60), width %.2f: pivot scale lands at (%.2f, %.2f) width %.2f; moveTo + scale lands at (%.2f, %.2f) width %.2f%n",
                pEnd.to(slot).norm() < 1e-6 && Math.abs(pW - want) < 1e-6 ? "ok" : "FAIL", want, pEnd.getX(), pEnd.getY(), pW, nEnd.getX(), nEnd.getY(), nW);
        remove(pivoted);

        // 10. Morphing a rectangle into a wider one bulges mid-morph, more the bigger the change (a sliver balloons).
        double at2 = morphBulge(2), at4 = morphBulge(4);
        System.out.printf("CHECK %s Transform rect -> rect, tallest mid-morph: 2x wider %.2fx its height, 4x wider %.2fx%n",
                at2 < 1.15 && at4 > 1.4 ? "ok" : "changed", at2, at4);

        // 11. A label that rides a growing bar: re-stack it from an updater every frame.
        Shape bar = Shape.rectangle(com.jmathanim.basic.Rect.make(-1.5, -0.1, 1.0, 0.1)).setFillColor("#E07B39");
        TextMathObject value = text("2.5 ms", BODY);
        Vec left = Vec.to(-1.5, 0);
        bar.scale(left, 0.01, 1);
        value.registerUpdater(AlwaysUpdater.make(m -> {
            m.stack().withGaps(0.05).withDestinyAnchor(AnchorType.RIGHT).toObject(bar);
            return true;
        }));
        add(bar, value);
        play.run(Commands.scale(STANDARD, left, 100, 1, 1, bar));
        double gap = value.getBoundingBox().xmin - bar.getBoundingBox().xmax;
        System.out.printf("CHECK %s label rode the bar: bar ends at %.2f, label starts %.3f after it%n",
                Math.abs(bar.getBoundingBox().xmax - 1.0) < 1e-6 && Math.abs(gap - 0.05) < 1e-6 ? "ok" : "FAIL", bar.getBoundingBox().xmax, gap);
        waitSeconds(0.5);
    }

    /** Morphs a 0.42-tall rectangle into one {@code ratio} times wider; returns the tallest height on stage as a multiple of 0.42. */
    private double morphBulge(double ratio) {
        Shape a = Shape.rectangle(com.jmathanim.basic.Rect.make(-1.5, -0.21, -1.5 + 2.0 / ratio, 0.21)).setFillColor("#1F6FB2");
        Shape b = Shape.rectangle(com.jmathanim.basic.Rect.make(-0.5, 0.3, 1.5, 0.72)).setFillColor("#1F6FB2");
        add(a);
        maxH = 0;
        measuring = true;
        play.transform(STANDARD, a, b);
        measuring = false;
        remove(b);
        return maxH / 0.42;
    }

    /** Three small cells in a row: something to move into a slot. */
    private static MathObjectGroup cells() {
        MathObjectGroup g = MathObjectGroup.make();
        for (int i = 0; i < 3; i++) g.add(Shape.square().scale(0.3).setColor("#1F6FB2"));
        g.setLayout(LayoutType.RIGHT, 0.05);
        g.moveTo(Vec.to(-1.2, 0.5));
        return g;
    }

    private void watch(Shape s) {
        watched = s;
        minAlpha = 1;
        maxY = -9;
    }

    public static void main(String[] args) {
        render(new MoreAnimation());
    }
}
```
