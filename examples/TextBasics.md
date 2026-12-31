# TextBasics

rules/text.md: plain text vs LaTeX, sizes, width prediction, wrapping a paragraph.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `TextBasics.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.mathtransform.CrossOutMathElements;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.text.LatexMathObject;
import com.jmathanim.mathobjects.text.TextMathObject;
import java.util.ArrayList;
import java.util.List;
import starter.StarterScene;

/** rules/text.md: plain text vs LaTeX, sizes, width prediction, wrapping a paragraph. */
public class TextBasics extends StarterScene {

    private static final String PARAGRAPH = "A model that predicts the next frame of a video has to learn "
            + "how objects move, which parts of the scene matter, and which details it can safely ignore.";

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        checkWidthFormula();

        TextMathObject title = text("Text and formulas", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        MathObjectGroup para = wrap(PARAGRAPH, BODY, 3.0);
        para.setLayout(LayoutType.LLOWER, 0.03);
        para.stack().withGaps(0.15).withDestinyAnchor(AnchorType.LOWER).toObject(title);

        LatexMathObject formula = LatexMathObject.make("$\\hat{x}_{t+1} = f_\\theta(x_t)$").scale(0.55);
        formula.stack().withGaps(0.2).withDestinyAnchor(AnchorType.LOWER).toObject(para);

        beat(3);
        play.showCreation(LONG, title);
        endBeat();

        beat(4);
        play.showCreation(STANDARD, para);
        play.showCreation(STANDARD, formula);
        endBeat();

        beat(2);
        int glyphs = formula.size();
        playAnimation(CrossOutMathElements.make(QUICK, formula, 2, 3));   // a red slash over glyphs 2 and 3
        System.out.printf("CHECK %s CrossOutMathElements: %d glyphs before, %d after (text.md: one extra glyph per slash)%n",
                formula.size() == glyphs + 2 ? "ok" : "changed", glyphs, formula.size());
        endBeat();

        // text.md: animating a tagged part of a formula puts that part on stage as an object of its own.
        LatexMathObject rule = LatexMathObject.make("$w \\leftarrow w - \\jmtag{eta}{\\eta}\\,\\nabla L$").scale(0.6);
        rule.stack().withGaps(0.2).withDestinyAnchor(AnchorType.LOWER).toObject(formula);
        add(rule);
        com.jmathanim.mathobjects.MathObject<?> eta = rule.getShapesOfTag("eta");
        beat(1.5);
        play.run(com.jmathanim.animations.Commands.highlight(QUICK, 1.5, eta));
        boolean stray = isInScene(eta);
        java.io.PrintStream out = System.out;         // the audit reports the stray part; capture it rather than fail the run
        java.io.ByteArrayOutputStream captured = new java.io.ByteArrayOutputStream();
        System.setOut(new java.io.PrintStream(captured, true));
        try {
            endBeat();                                // with -Daudit=true this used to crash on the part's missing text
        } finally {
            System.setOut(out);
        }
        remove(eta);
        System.out.printf("CHECK %s highlight of a tagged part leaves it on stage as its own object: %s; after remove(): %s, formula glyphs %d%n",
                stray && !isInScene(eta) && isInScene(rule) ? "ok" : "changed", stray, isInScene(eta), rule.size());
        if (Boolean.getBoolean("audit"))
            System.out.printf("CHECK %s audit with a formula part on stage: %s%n", captured.toString().contains("(part of a formula)") ? "ok" : "FAIL",
                    captured.toString().contains("(part of a formula)") ? "names it \"(part of a formula)\"" : "did not report it");
    }

    /** Greedy wrap: fill each line up to maxWidth, then start a new one. */
    private static MathObjectGroup wrap(String paragraph, double height, double maxWidth) {
        List<TextMathObject> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : paragraph.split(" ")) {
            String trial = cur.isEmpty() ? word : cur + " " + word;
            if (!cur.isEmpty() && text(trial, height).getWidth() > maxWidth) {
                lines.add(text(cur.toString(), height));
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(trial);
            }
        }
        lines.add(text(cur.toString(), height));
        return MathObjectGroup.make(lines.toArray(new TextMathObject[0]));
    }

    /** Prints measured widths next to the text.md estimate; the test runner fails on "CHECK FAIL". */
    private static void checkWidthFormula() {
        String[][] cases = {{"Vectors", "0.48"}, {"Gradient descent finds a minimum", "0.45"}, {"JEPA", "0.63"}};
        for (String[] c : cases) {
            double measured = text(c[0], BODY).getWidth();
            double predicted = c[0].length() * BODY * Double.parseDouble(c[1]);
            boolean ok = Math.abs(measured - predicted) / measured < 0.2;
            System.out.printf("CHECK %s text width \"%s\": measured %.3f, predicted %.3f%n",
                    ok ? "ok" : "FAIL", c[0], measured, predicted);
        }
        double h = text("Ag", BODY).getHeight();
        System.out.printf("CHECK %s text height: measured %.4f for requested %.4f%n",
                Math.abs(h - BODY) < 0.01 ? "ok" : "FAIL", h, BODY);
        // An inline \frac is set small; \displaystyle gives the full size.
        double small = com.jmathanim.mathobjects.text.LatexMathObject.make("$\\frac{n(n+1)}{2}$").getHeight();
        double full = com.jmathanim.mathobjects.text.LatexMathObject.make("$\\displaystyle\\frac{n(n+1)}{2}$").getHeight();
        System.out.printf("CHECK %s inline \\frac is %.2f of \\displaystyle\\frac's height%n",
                small / full < 0.8 ? "ok" : "changed", small / full);
    }

    public static void main(String[] args) {
        render(new TextBasics());
    }
}
```
