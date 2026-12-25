# ManimEquivalents

rules/coming-from-manim.md: Indicate, Flash, Wiggle, a bar chart growing from its baseline, a network graph.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `ManimEquivalents.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.AnimationGroup;
import com.jmathanim.animations.Commands;
import com.jmathanim.animations.ContourHighlight;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.compound.MultiShapeObject;
import com.jmathanim.mathobjects.delimiters.Connector;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.styling.JMColor;
import com.jmathanim.utils.UsefulLambdas;
import com.jmathanim.utils.layouts.BoxLayout;
import com.jmathanim.utils.layouts.CircularLayout;
import starter.StarterScene;

/** rules/coming-from-manim.md: Indicate, Flash, Wiggle, a bar chart growing from its baseline, a network graph. */
public class ManimEquivalents extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject word = text("Indicate", TITLE);
        word.center();
        add(word);
        double h0 = word.getHeight();

        // Indicate: swell and tint, then back. The scale goes first; the tint is layered on it.
        JMColor yellow = JMColor.parse("#E0A800");
        playAnimation(AnimationGroup.make(
                Commands.scale(QUICK, 1.2, word).setLambda(UsefulLambdas.backAndForth()),
                Commands.setColor(QUICK, yellow, yellow, word).setUseObjectState(false).setLambda(UsefulLambdas.backAndForth())));
        System.out.printf("CHECK %s Indicate returns to its size (%.3f -> %.3f)%n", Math.abs(word.getHeight() - h0) < 1e-3 ? "ok" : "FAIL", h0, word.getHeight());

        // Flash: short rays round a point, traced once by ContourHighlight. The rays are never added.
        Vec c = word.getCenter();
        MultiShapeObject rays = MultiShapeObject.make();
        for (int k = 0; k < 10; k++) {
            double a = 2 * Math.PI * k / 10;
            rays.add(Shape.segment(Vec.to(c.getX() + 0.35 * Math.cos(a), c.getY() + 0.2 * Math.sin(a)),
                    Vec.to(c.getX() + 0.55 * Math.cos(a), c.getY() + 0.35 * Math.sin(a))));
        }
        playAnimation(ContourHighlight.make(QUICK, rays).setColor("#E0A800").setThickness(5));

        // Wiggle: a rotation that swings back and forth and ends where it started.
        Vec corner0 = word.getBoundingBox().getUpperLeft();
        playAnimation(Commands.rotate(STANDARD, 0.12, word).setLambda(t -> Math.sin(6 * Math.PI * t) * Math.sin(Math.PI * t)));
        System.out.printf("CHECK %s Wiggle ends where it started (corner moved %.4f)%n",
                word.getBoundingBox().getUpperLeft().to(corner0).norm() < 1e-3 ? "ok" : "FAIL", word.getBoundingBox().getUpperLeft().to(corner0).norm());
        play.fadeOut(QUICK, word);

        // Bar chart: each bar starts flattened onto the baseline and grows up from it.
        double[] data = {3, 5, 2, 4};
        double unit = 0.25, w = 0.35, base = -0.8;
        MathObjectGroup bars = MathObjectGroup.make();
        AnimationGroup grow = AnimationGroup.make();
        for (int i = 0; i < data.length; i++) {
            double x0 = -0.9 + i * (w + 0.15);
            Shape bar = Shape.rectangle(Vec.to(x0, base), Vec.to(x0 + w, base + data[i] * unit)).setColor("#1F6FB2");
            Vec foot = Vec.to(x0 + w / 2, base);
            bar.scale(foot, 1, 0.001);
            grow.add(Commands.scale(STANDARD, foot, 1, 1000, 1, bar));
            bars.add(bar);
        }
        add(bars);
        playAnimation(grow.addDelayEffect(0.3));
        boolean tall = true;
        for (int i = 0; i < data.length; i++) tall &= Math.abs(bars.get(i).getHeight() - data[i] * unit) < 1e-3;
        System.out.printf("CHECK %s bars grew from the baseline to their values (first bar %.3f tall, bottom at %.3f)%n",
                tall && Math.abs(bars.getBoundingBox().ymin - base) < 1e-3 ? "ok" : "FAIL", bars.get(0).getHeight(), bars.getBoundingBox().ymin);
        play.fadeOut(QUICK, bars);

        // Network graph: nodes in a circle, connectors that follow them into a grid.
        MathObjectGroup nodes = MathObjectGroup.make();
        for (String s : new String[]{"A", "B", "C", "D", "E", "F"}) {
            MathObjectGroup node = MathObjectGroup.make(Shape.circle().scale(0.1).setFillColor("white").setDrawColor("#222222"), text(s, BODY));
            node.setLayout(LayoutType.CENTER, 0);
            nodes.add(node);
        }
        nodes.setLayout(CircularLayout.make(Vec.to(0, 0), 0.7));
        MathObjectGroup edges = MathObjectGroup.make();
        for (int[] e : new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 0}, {0, 3}}) {
            Connector link = Connector.make(nodes.get(e[0]), nodes.get(e[1])).setDrawColor("#888888").setFillColor("#888888");
            link.setArrowThickness(5);
            edges.add(link);
        }
        add(edges, nodes);                                   // edges first, so nodes draw on top
        waitSeconds(1);
        MathObjectGroup goal = nodes.copy();
        goal.setLayout(BoxLayout.make(3, 0.4, 0.4));
        goal.center();
        AnimationGroup regroup = AnimationGroup.make();
        for (int i = 0; i < nodes.size(); i++) regroup.add(Commands.moveTo(STANDARD, goal.get(i).getCenter(), nodes.get(i)));
        playAnimation(regroup);
        MathObject<?> e0 = edges.get(0);
        System.out.printf("CHECK %s edge A-B followed its nodes (edge centre y %.2f, nodes y %.2f)%n",
                Math.abs(e0.getCenter().getY() - nodes.get(0).getCenter().getY()) < 0.05 ? "ok" : "FAIL",
                e0.getCenter().getY(), nodes.get(0).getCenter().getY());
        waitSeconds(1);
    }

    public static void main(String[] args) {
        render(new ManimEquivalents());
    }
}
```
