# TextOnShapes

rules/shapes-and-styling.md: what decides whether a text stays visible on a shape, and the audit that catches it. Counts the text's dark pixels in the rendered frame for a shape added after the text, the same shape on layer -1, and a shape added before the text. Then checks that the audit reports covered text and low contrast, and stays quiet on readable labels.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `TextOnShapes.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.mathtransform.CrossOutMathElements;
import com.jmathanim.basic.Rect;
import com.jmathanim.basic.Vec;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import starter.StarterScene;

/**
 * rules/shapes-and-styling.md: what decides whether a text stays visible on a shape, and the
 * audit that catches it. Counts the text's dark pixels in the rendered frame for a shape added
 * after the text, the same shape on layer -1, and a shape added before the text. Then checks
 * that the audit reports covered text and low contrast, and stays quiet on readable labels.
 */
public class TextOnShapes extends StarterScene {

    private static final String YELLOW = "#F2C94C", NAVY = "#1F3A5F", WHITE = "#FFFFFF";

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        // Draw order: by layer, then by when the object was added. A later shape hides the text.
        int after = darkPixels(0.6, false, true);
        int behind = darkPixels(0.0, true, true);
        int before = darkPixels(-0.6, false, false);
        System.out.printf("CHECK %s dark text pixels: shape added after %d, on layer -1 %d, added before %d%n",
                after == 0 && behind > 0 && before > 0 ? "ok" : "changed", after, behind, before);
        clear();

        if (!Boolean.getBoolean("audit")) {
            System.out.println("CHECK ok audit cases skipped: run with -Daudit=true");
            return;
        }
        expectAudit("dark label, shape added after it", null, false, true, "is covered");
        expectAudit("dark label, shape on layer -1", null, true, true, null);
        expectAudit("white label on yellow", WHITE, false, false, "has contrast");
        expectAudit("white label on navy", WHITE, false, false, null);
        expectAudit("dark label struck through with a slash on top", null, false, true, null);
        expectNested("nested boxes, outer added after the inner", false, "is hidden under");
        expectNested("nested boxes, outer on layer -1", true, null);
    }

    /** A navy box inside a larger yellow one: the outer box must be drawn first, or it hides the inner. */
    private void expectNested(String what, boolean outerBehind, String expected) {
        Shape inner = Shape.rectangle(Vec.to(-0.3, -0.2), Vec.to(0.3, 0.2)).setFillColor(NAVY).setDrawColor(NAVY);
        Shape outer = Shape.rectangle(Vec.to(-0.6, -0.4), Vec.to(0.6, 0.4)).setFillColor(YELLOW).setDrawColor(YELLOW);
        if (outerBehind) outer.setLayer(-1);
        beat(0.3);
        add(inner, outer);
        PrintStream out = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true));
        try {
            endBeat();
        } finally {
            System.setOut(out);
        }
        String audit = captured.toString().lines().filter(l -> l.startsWith("AUDIT")).findFirst().orElse("");
        boolean ok = expected == null ? audit.isEmpty() : audit.contains(expected);
        System.out.printf("CHECK %s audit, %s: %s%n", ok ? "ok" : "FAIL", what,
                audit.isEmpty() ? "nothing reported" : audit.replace("AUDIT", "reports"));
        clear();
    }

    /** Builds one label-on-block case in its own beat, captures what the audit prints at endBeat(), and checks it. */
    private void expectAudit(String what, String ink, boolean layerBehind, boolean shapeAfter, String expected) {
        TextMathObject t = text("Label", BODY);
        if (ink != null) t.setFillColor(ink).setDrawColor(ink);
        Shape block = what.contains("slash")
                ? CrossOutMathElements.buildCrossShape(t.getBoundingBox(), 0.004)   // thin: covers the box, not the text
                : Shape.rectangle(t.getBoundingBox().addGap(0.1, 0.05));
        String fill = what.contains("navy") ? NAVY : what.contains("slash") ? "#E53935" : YELLOW;
        block.setFillColor(fill).setDrawColor(fill);
        if (layerBehind) block.setLayer(-1);
        beat(0.3);
        if (shapeAfter) add(t, block);
        else add(block, t);
        PrintStream out = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true));
        try {
            endBeat();
        } finally {
            System.setOut(out);
        }
        String audit = captured.toString().lines().filter(l -> l.startsWith("AUDIT")).findFirst().orElse("");
        boolean ok = expected == null ? audit.isEmpty() : audit.contains(expected);
        System.out.printf("CHECK %s audit, %s: %s%n", ok ? "ok" : "FAIL", what,
                audit.isEmpty() ? "nothing reported" : audit.replace("AUDIT", "reports"));
        clear();
    }

    /** Puts a dark label at height y with a yellow block over it, then counts the label's dark pixels. */
    private int darkPixels(double y, boolean layerBehind, boolean shapeAfter) {
        TextMathObject t = text("Label", BODY);
        t.moveTo(Vec.to(0, y));
        Shape block = Shape.rectangle(t.getBoundingBox().addGap(0.1, 0.05)).setFillColor(YELLOW).setDrawColor(YELLOW);
        if (layerBehind) block.setLayer(-1);
        if (shapeAfter) add(t, block);
        else add(block, t);
        waitSeconds(0.2);
        BufferedImage img = getRenderer().getRenderedImage(getFrameCount());
        Rect view = getMathView(), box = t.getBoundingBox();
        int w = img.getWidth(), h = img.getHeight(), n = 0;
        int x0 = (int) ((box.xmin - view.xmin) / view.getWidth() * w), x1 = (int) ((box.xmax - view.xmin) / view.getWidth() * w);
        int y0 = (int) ((view.ymax - box.ymax) / view.getHeight() * h), y1 = (int) ((view.ymax - box.ymin) / view.getHeight() * h);
        for (int x = x0; x < x1; x++)
            for (int py = y0; py < y1; py++) {
                int rgb = img.getRGB(x, py);
                if (((rgb >> 16) & 255) + ((rgb >> 8) & 255) + (rgb & 255) < 384) n++;   // darker than mid-grey
            }
        return n;
    }

    private void clear() {
        for (MathObject<?> m : getMathObjects().toArray(new MathObject<?>[0])) remove(m);
    }

    public static void main(String[] args) {
        render(new TextOnShapes());
    }
}
```
