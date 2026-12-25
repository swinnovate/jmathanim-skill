# ShapesAndStyle

rules/shapes-and-styling.md: built-in shapes, a rounded box, setXxx styling, dashes, layers, custom paths, linear and radial gradients.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `ShapesAndStyle.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.Commands;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.DashStyle;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.JMPathPoint;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.LatexMathObject;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.styling.JMColor;
import com.jmathanim.styling.JMLinearGradient;
import com.jmathanim.styling.JMRadialGradient;
import starter.StarterScene;

/** rules/shapes-and-styling.md: built-in shapes, a rounded box, setXxx styling, dashes, layers, custom paths, linear and radial gradients. */
public class ShapesAndStyle extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject title = text("Shapes and styling", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        Shape circle = Shape.circle().scale(0.3).setDrawColor("#1F6FB2").setFillColor("#CFE3F5").setThickness(4);
        Shape hexagon = Shape.regularPolygon(6).scale(0.35).setDrawColor("#2E7D32").setFillColor("#CDE8CF").setThickness(4);
        Shape card = roundedRectangle(0.8, 0.5, 0.08).setDrawColor("#B26A00").setFillColor("#FBE3C0").setThickness(4);
        Shape dashed = Shape.square().scale(0.5).setDrawColor("#6A1B9A").setFillAlpha(0).setThickness(4)
                .setDashStyle(DashStyle.DASHED);
        MathObjectGroup row = MathObjectGroup.make(circle, hexagon, card, dashed);
        row.setLayout(LayoutType.RIGHT, 0.25);
        row.center();

        // A label drawn on top of its box: later-added objects draw on top, setLayer(1) makes it explicit.
        TextMathObject cardLabel = text("rounded", BODY).setColor("#5A3500");
        cardLabel.stack().withDestinyAnchor(AnchorType.CENTER).toObject(card);
        cardLabel.setLayer(1);

        // Drop shadow on LaTeX per glyph, LaTeX as a whole, and plain text: all three render one on 1.5.1.
        LatexMathObject shadowLatex = LatexMathObject.make("Shadow").scale(0.9);
        for (var g : shadowLatex.getShapes()) g.getRendererEffects().setShadowParameters(0.05, 0.02, -0.02, "black", 0.7);
        TextMathObject shadowText = text("Shadow", 0.15);
        shadowText.getRendererEffects().setShadowParameters(0.05, 0.02, -0.02, "black", 0.7);
        LatexMathObject wholeLatex = LatexMathObject.make("Whole").scale(0.9);
        wholeLatex.getRendererEffects().setShadowParameters(0.05, 0.02, -0.02, "black", 0.7);
        MathObjectGroup shadows = MathObjectGroup.make(shadowLatex, wholeLatex, shadowText);
        shadows.setLayout(LayoutType.RIGHT, 0.5);
        shadows.stack().withGaps(0.25).withDestinyAnchor(AnchorType.LOWER).toObject(row);

        beat(3);
        play.showCreation(LONG, title);
        endBeat();

        beat(4);
        play.showCreation(STANDARD, row);
        play.fadeIn(QUICK, cardLabel);
        endBeat();

        add(shadows);
        waitSeconds(1);
        play.fadeOut(QUICK, MathObjectGroup.make(row, cardLabel, shadows));

        // Custom paths. A leaf from two curve points: make(x, y, enterX, enterY, exitX, exitY) sets the
        // point and both Bezier handles. A path built from points closes itself.
        Shape leaf = new Shape();
        leaf.getPath().addJMPoint(
                JMPathPoint.make(0, -0.3, 0.25, -0.15, -0.25, -0.15),
                JMPathPoint.make(0, 0.3, -0.25, 0.15, 0.25, 0.15));
        leaf.setDrawColor("#2E7D32").setFillColor("#CDE8CF").setThickness(4);
        // An open zig-zag: hide the segment into the first point, or the last point joins back to it.
        // (openPath() is not this: it appends a copy of the first point, so the outline stays closed.)
        Shape zig = new Shape();
        for (int i = 0; i < 5; i++) zig.getPath().addJMPoint(JMPathPoint.lineTo(0.15 * i, i % 2 == 0 ? 0 : 0.3));
        zig.get(0).setSegmentToThisPointVisible(false);
        zig.setDrawColor("#1F6FB2").setThickness(4);
        // Remove a corner from a square to get a right triangle.
        Shape tri = Shape.square().scale(0.5).setDrawColor("#B26A00").setFillColor("#FBE3C0").setThickness(4);
        tri.getPath().getJmPathPoints().remove(3);
        // A gradient fill. Coordinates are fractions of the shape's box: (0,0) lower left, (1,1) upper right.
        Shape bar = Shape.rectangle(Vec.to(0, 0), Vec.to(0.3, 0.6)).setDrawColor("#444444").setThickness(3);
        bar.setFillColor(JMLinearGradient.make(Vec.to(0, 0), Vec.to(0, 1)).add(0, "#1F6FB2").add(1, "#E07B39"));
        // A radial gradient: centre (0.5, 0.5) of the box, radius 0.5 of its size, white core to blue rim.
        Shape disc = Shape.circle().scale(0.3).setDrawColor("#444444").setThickness(3);
        disc.setFillColor(JMRadialGradient.make(Vec.to(0.5, 0.5), 0.5).add(0, "#FFFFFF").add(1, "#1F6FB2"));
        MathObjectGroup paths = MathObjectGroup.make(leaf, zig, tri, bar, disc);
        paths.setLayout(LayoutType.RIGHT, 0.35);
        paths.center();
        System.out.printf("CHECK %s path closing: leaf closed=%s, zig-zag closed=%s with %d points, triangle points=%d%n",
                leaf.getPath().isClosed() && !zig.getPath().isClosed() && zig.size() == 5 && tri.size() == 3 ? "ok" : "FAIL",
                leaf.getPath().isClosed(), zig.getPath().isClosed(), zig.size(), tri.size());
        Shape opened = Shape.square();
        opened.getPath().openPath();
        System.out.printf("CHECK %s openPath() keeps the outline closed: square went from 4 to %d points%n",
                opened.size() == 5 ? "ok" : "changed", opened.size());

        beat(3);
        play.showCreation(STANDARD, paths);
        endBeat();
        // A gradient animates to a flat colour (and a flat colour to a gradient) smoothly.
        beat(2);
        playAnimation(Commands.setColor(STANDARD, null, JMColor.parse("#CFE3F5"), bar));
        endBeat();
    }

    public static void main(String[] args) {
        render(new ShapesAndStyle());
    }
}
```
