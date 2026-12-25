# AnimationBasics

rules/animation.md: reveal, move, recolour, highlight, morph, run together, stagger, exit.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `AnimationBasics.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.AnimationGroup;
import com.jmathanim.animations.Commands;
import com.jmathanim.animations.ContourHighlight;
import com.jmathanim.animations.showcreation.ShowCreation;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AlignType;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.styling.JMColor;
import starter.StarterScene;

/** rules/animation.md: reveal, move, recolour, highlight, morph, run together, stagger, exit. */
public class AnimationBasics extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject title = text("Animating objects", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        Shape dot = Shape.circle().scale(0.15).setDrawColor("#1F6FB2").setFillColor("#CFE3F5").setThickness(4);
        dot.moveTo(Vec.to(-1.2, 0.2));
        Shape square = Shape.square().scale(0.3).setDrawColor("#B26A00").setFillColor("#FBE3C0").setThickness(4);
        square.moveTo(Vec.to(1.2, 0.2));

        MathObjectGroup row = MathObjectGroup.make();
        for (int i = 0; i < 6; i++) {
            row.add(Shape.circle().scale(0.06).setDrawColor("#2E7D32").setFillColor("#CDE8CF").setThickness(3));
        }
        row.setLayout(LayoutType.RIGHT, 0.12);
        row.stack().withGaps(0.5).withDestinyAnchor(AnchorType.LOWER).toObject(dot);
        row.align(getMathView(), AlignType.HCENTER);

        // Reveal
        play.showCreation(LONG, title);
        play.showCreation(STANDARD, dot);

        // Move: moveTo states the destination, shift states the displacement
        play.moveTo(STANDARD, Vec.to(0, 0.2), dot);

        // Recolour the fill only (null keeps the stroke), then pulse it to draw the eye
        playAnimation(Commands.setColor(QUICK, null, JMColor.parse("#F2C94C"), dot));
        playAnimation(Commands.highlight(QUICK, dot));

        // Two animations at once: does play.run take the longest runtime, or the sum?
        Shape a = dot.copy(), b = dot.copy();
        int before = getFrameCount();
        play.run(Commands.shift(STANDARD, -0.6, 0, a), Commands.shift(STANDARD, 0.6, 0, b));
        double took = (getFrameCount() - before) / (double) fps;
        System.out.printf("CHECK %s play.run(a, b) with two %.1fs animations took %.2fs (parallel)%n",
                Math.abs(took - STANDARD) < 0.2 ? "ok" : "FAIL", STANDARD, took);
        play.fadeOut(QUICK, MathObjectGroup.make(a, b));

        // Morph: which object is on stage afterwards?
        play.transform(STANDARD, dot, square);
        boolean fromGone = !getMathObjects().contains(dot), toHere = getMathObjects().contains(square);
        System.out.printf("CHECK %s after transform(from, to): from on stage=%s, to on stage=%s%n",
                fromGone && toHere ? "ok" : "FAIL", !fromGone, toHere);

        // Staggered reveal: one animation, the members start one after another
        playAnimation(ShowCreation.make(STANDARD, row).addDelayEffect(0.6));
        // Several different animations together, as one
        play.run(AnimationGroup.make(
                Commands.shift(STANDARD, 0, -0.15, row),
                Commands.setColor(STANDARD, null, JMColor.parse("#99CCAA"), square)));
        waitSeconds(1);

        // Emphasis: a glow that runs round an outline, and a twist-and-grow pulse.
        TextMathObject label = text("the square", BODY);
        label.stack().withGaps(0.1).withDestinyAnchor(AnchorType.RIGHT).toObject(square);
        play.fadeIn(QUICK, label);
        playAnimation(Commands.contourHighlight(STANDARD, square).setColor("#E07B39").setThickness(6));
        // Plain text has no outline to trace, so trace a box around it instead.
        playAnimation(ContourHighlight.makeBBox(STANDARD, 0.04, label).setColor("#E07B39").setThickness(6));
        playAnimation(Commands.twistAndScale(STANDARD, label));
        waitSeconds(1);
    }

    public static void main(String[] args) {
        render(new AnimationBasics());
    }
}
```
