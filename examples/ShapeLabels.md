# ShapeLabels

rules/arrows-and-connectors.md: labels and marks that ride on a shape's outline.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `ShapeLabels.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.ArrowType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.RotationType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.mathobjects.tippable.LabelTip;
import com.jmathanim.mathobjects.tippable.TippableObject;
import starter.StarterScene;

/** rules/arrows-and-connectors.md: labels and marks that ride on a shape's outline. */
public class ShapeLabels extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject title = text("Labels on shapes", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        Shape tri = Shape.polygon(Vec.to(0, 0), Vec.to(1.2, 0), Vec.to(0.6, 0.8))   // isosceles: a = b
                .setDrawColor("#1F6FB2").setFillColor("#CFE3F5").setThickness(4);
        Shape ring = Shape.circle().scale(0.4).setDrawColor("#444444").setThickness(4);
        MathObjectGroup shapes = MathObjectGroup.make(tri, ring);
        shapes.setLayout(LayoutType.RIGHT, 0.8);
        shapes.stack().withGaps(0.35).withDestinyAnchor(AnchorType.LOWER).toObject(title);

        // Corner labels: vertex(i) places the label at point i, upright, pushed outward.
        MathObjectGroup corners = MathObjectGroup.make();
        String[] names = {"A", "B", "C"};
        for (int i = 0; i < 3; i++) {
            LabelTip v = LabelTip.make(tri, 0, "$" + names[i] + "$").vertex(i);
            v.scale(0.5).setColor("#222222").setLayer(1);
            corners.add(v);
        }
        // Side labels: side(i) is the midpoint of side i; upSide(null) puts it outside the shape.
        MathObjectGroup sides = MathObjectGroup.make();
        String[] sideNames = {"c", "a", "b"};
        for (int i = 0; i < 3; i++) {
            LabelTip s = LabelTip.make(tri, 0, "$" + sideNames[i] + "$").side(i).upSide(null)
                    .rotation(RotationType.FIXED).gap(1.0);
            s.scale(0.5).setColor("#1F6FB2").setLayer(1);
            sides.add(s);
        }
        // Equal-length marks on two sides.
        TippableObject eq1 = TippableObject.equalLengthTip(tri, 0, 2).side(1);
        TippableObject eq2 = TippableObject.equalLengthTip(tri, 0, 2).side(2);
        MathObjectGroup marks = MathObjectGroup.make(eq1, eq2);
        marks.setDrawColor("#E07B39").setLayer(1);

        // An arrowhead riding on the circle; its location (0..1 around the path) is animatable.
        TippableObject head = TippableObject.arrowHead(ring, 0, ArrowType.ARROW1);
        head.scale(3).setLayer(1);

        beat(3);
        play.showCreation(LONG, title);
        endBeat();

        beat(3);
        play.showCreation(STANDARD, tri);
        play.showCreation(QUICK, corners);
        endBeat();
        checkCorners(tri, corners);

        beat(3);
        play.showCreation(QUICK, sides);
        play.showCreation(QUICK, marks);
        endBeat();

        beat(4);
        play.showCreation(QUICK, ring);
        add(head);
        head.rebuildShape();   // its placement is otherwise only computed when it is first drawn
        Vec start = head.getMarkLabelLocation().copy();
        play.scalar(STANDARD, 0, 0.5, head);
        Vec half = head.getMarkLabelLocation().copy();
        System.out.printf("CHECK %s play.scalar moves a tip along its path: %s -> %s (half way round)%n",
                start.to(half).norm() > 0.7 ? "ok" : "FAIL", start, half);
        endBeat();
    }

    /** Each corner label must sit near its own vertex, on the far side from the triangle's middle. */
    private static void checkCorners(Shape tri, MathObjectGroup corners) {
        Vec mid = tri.getCenter();
        for (int i = 0; i < 3; i++) {
            Vec v = tri.get(i).getV();
            Vec c = corners.get(i).getCenter();
            double d = v.to(c).norm();
            boolean outside = mid.to(c).norm() > mid.to(v).norm();
            System.out.printf("CHECK %s vertex(%d) label %.3f from its corner, outside=%s%n",
                    d < 0.25 && outside ? "ok" : "FAIL", i, d, outside);
        }
    }

    public static void main(String[] args) {
        render(new ShapeLabels());
    }
}
```
