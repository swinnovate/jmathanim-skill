# OvalBoxCheck

rules/known-bugs.md: is OvalBox still broken? Draws the library's OvalBox next to StarterScene.roundedRectangle(), and measures how far OvalBox's curve handles sit from their corner points. A correct quarter-circle handle is about 0.55 x radius long.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `OvalBoxCheck.java` beside your scenes and change its `package` line.

**This scene reproduces library bugs on purpose. Read it to understand a bug, but never copy code from it.**

```java
package examples;

import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.mathobjects.constructible.OvalBox;
import com.jmathanim.mathobjects.shapes.JMPath;
import com.jmathanim.mathobjects.shapes.JMPathPoint;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import starter.StarterScene;

/**
 * rules/known-bugs.md: is OvalBox still broken? Draws the library's OvalBox next to
 * StarterScene.roundedRectangle(), and measures how far OvalBox's curve handles sit from
 * their corner points. A correct quarter-circle handle is about 0.55 x radius long.
 */
public class OvalBoxCheck extends StarterScene {

    private static final double R = 0.1;

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        OvalBox raw = OvalBox.make(Vec.to(-0.5, -0.3), Vec.to(0.5, 0.3), R);
        raw.setDrawColor("#C62828").setFillAlpha(0).setThickness(4);
        Shape mine = roundedRectangle(1.0, 0.6, R).setDrawColor("#2E7D32").setFillAlpha(0).setThickness(4);

        double worst = 0;
        JMPath path = raw.getMathObject().getPath();
        for (int i = 0; i < path.size(); i++) {
            JMPathPoint p = path.get(i);
            worst = Math.max(worst, Math.max(p.getV().to(p.getVEnter()).norm(), p.getV().to(p.getVExit()).norm()));
        }
        boolean broken = worst > 0.6 * R * 1.5;
        System.out.printf("CHECK ok OvalBox %s: longest handle %.3f (a correct one is about %.3f)%n",
                broken ? "still BROKEN, keep the workaround" : "looks FIXED, update known-bugs.md", worst, 0.552 * R);

        mine.stack().withGaps(0.4).withDestinyAnchor(AnchorType.RIGHT).toObject(raw.getMathObject());
        TextMathObject a = text("OvalBox.make", BODY), b = text("roundedRectangle", BODY);
        a.stack().withGaps(0.08).withDestinyAnchor(AnchorType.LOWER).toObject(raw.getMathObject());
        b.stack().withGaps(0.08).withDestinyAnchor(AnchorType.LOWER).toObject(mine);

        add(raw, mine, a, b);
        waitSeconds(1);
    }

    public static void main(String[] args) {
        render(new OvalBoxCheck());
    }
}
```
