# ArrowsAndConnectors

rules/arrows-and-connectors.md: arrow head size, box-to-box connectors, labels, elbows.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `ArrowsAndConnectors.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.ArrowType;
import com.jmathanim.enums.RotationType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.delimiters.Arrow;
import com.jmathanim.enums.DelimiterType;
import com.jmathanim.mathobjects.delimiters.Connector;
import com.jmathanim.mathobjects.delimiters.Delimiter;
import com.jmathanim.mathobjects.delimiters.SteppedConnector;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import starter.StarterScene;

/** rules/arrows-and-connectors.md: arrow head size, box-to-box connectors, labels, elbows. */
public class ArrowsAndConnectors extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject title = text("Arrows and connectors", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        // Head size: library default (20) vs the recommended 5.
        Arrow big = Arrow.make(Vec.to(-1.6, 0.65), Vec.to(-0.4, 0.65), ArrowType.ARROW1)
                .setDrawColor("#C62828").setFillColor("#C62828");
        Arrow small = Arrow.make(Vec.to(0.4, 0.65), Vec.to(1.6, 0.65), ArrowType.ARROW1)
                .setDrawColor("#2E7D32").setFillColor("#2E7D32");
        small.setArrowThickness(5);
        TextMathObject bigLabel = text("default", BODY), smallLabel = text("setArrowThickness(5)", BODY);
        bigLabel.stack().withGaps(0.06).withDestinyAnchor(AnchorType.LOWER).toObject(big);
        smallLabel.stack().withGaps(0.06).withDestinyAnchor(AnchorType.LOWER).toObject(small);

        // Three boxes: encoder -> predictor (straight, labelled) and encoder -> target (elbow).
        Shape encoder = box(), predictor = box(), target = box();
        encoder.moveTo(Vec.to(-1.1, -0.1));
        predictor.moveTo(Vec.to(1.1, -0.1));
        target.moveTo(Vec.to(0, -0.6));
        MathObjectGroup names = MathObjectGroup.make(
                centred("Encoder", encoder), centred("Predictor", predictor), centred("Target", target));

        Connector link = Connector.make(encoder, predictor).setDrawColor("#222222").setFillColor("#222222");
        link.setArrowThickness(5);
        link.addLabelTip(text("latent", BODY), true);      // plain text works as a label
        link.getLabelTip().setRotationType(RotationType.FIXED).setLayer(1);

        Connector elbow = SteppedConnector.make(encoder, AnchorType.LOWER, target, AnchorType.LEFT)
                .setDrawColor("#1F6FB2").setFillColor("#1F6FB2");
        elbow.setArrowThickness(5);

        // A brace under the Target box. get(i) = live path points; point order picks the side it opens to.
        Delimiter brace = Delimiter.make(target.get(1), target.get(0), DelimiterType.BRACE, 0.03);
        brace.setDrawColor("#6A1B9A").setFillColor("#6A1B9A");
        brace.addLabelTip("$w$");
        brace.getLabelTip().setRotationType(RotationType.FIXED).scale(0.5);

        // A brace stacked over any object, following it.
        Delimiter over = Delimiter.makeStacked(predictor, AnchorType.UPPER, DelimiterType.BRACE, 0.04);
        over.setDrawColor("#6A1B9A").setFillColor("#6A1B9A");
        over.addLabelTip(text("one module", BODY));
        System.out.printf("CHECK %s makeStacked(UPPER) brace sits above the box (brace bottom %.2f, box top %.2f)%n",
                over.getBoundingBox().ymin > predictor.getBoundingBox().ymax ? "ok" : "FAIL",
                over.getBoundingBox().ymin, predictor.getBoundingBox().ymax);

        // A double-headed connector stays attached at both ends; an arrow's ends are read with getStart()/getEnd().
        Shape left = box(), right = box();
        left.moveTo(Vec.to(-1, -0.9));
        right.moveTo(Vec.to(1, -0.9));
        Connector span = Connector.make(left, right, ArrowType.ARROW1, ArrowType.ARROW1);
        span.setArrowThickness(5);
        add(left, right, span);
        double endBefore = span.getBoundingBox().xmax;
        right.shift(0.3, 0);
        com.jmathanim.basic.Rect sb = span.getBoundingBox();
        System.out.printf("CHECK %s two-headed Connector follows a moved box: right end %.2f -> %.2f, gap to each box %.2f / %.2f%n",
                Math.abs(sb.xmax - endBefore - 0.3) < 1e-6 && Math.abs((sb.xmin - left.getBoundingBox().xmax) - (right.getBoundingBox().xmin - sb.xmax)) < 1e-6 ? "ok" : "FAIL",
                endBefore, sb.xmax, sb.xmin - left.getBoundingBox().xmax, right.getBoundingBox().xmin - sb.xmax);
        Vec from = small.getStart().getVec(), to = small.getEnd().getVec();
        System.out.printf("CHECK %s arrow ends: start (%.2f, %.2f), end (%.2f, %.2f)%n",
                from.getX() == 0.4 && to.getX() == 1.6 && from.getY() == 0.65 ? "ok" : "FAIL", from.getX(), from.getY(), to.getX(), to.getY());
        remove(left, right, span);

        beat(3);
        play.showCreation(LONG, title);
        endBeat();

        beat(3);
        play.showCreation(STANDARD, MathObjectGroup.make(big, small));
        play.fadeIn(QUICK, MathObjectGroup.make(bigLabel, smallLabel));
        endBeat();

        beat(4);
        play.showCreation(STANDARD, MathObjectGroup.make(encoder, predictor, target));
        play.fadeIn(QUICK, names);
        play.showCreation(QUICK, link);
        play.showCreation(QUICK, elbow);
        play.showCreation(QUICK, brace);
        play.showCreation(QUICK, over);
        endBeat();
    }

    private static Shape box() {
        return roundedRectangle(0.7, 0.3, 0.05).setDrawColor("#444444").setFillColor("#F2F2F2").setThickness(3);
    }

    private static TextMathObject centred(String s, Shape box) {
        TextMathObject t = text(s, BODY);
        t.stack().withDestinyAnchor(AnchorType.CENTER).toObject(box);
        t.setLayer(1);
        return t;
    }

    public static void main(String[] args) {
        render(new ArrowsAndConnectors());
    }
}
```
