# VerticalShort

rules/coordinates-and-safe-area.md and rules/text.md: a 9:16 short. Checks the vertical safe area (clear of the Shorts button rail and title), that the audit reports content under those overlays, and that headline and body lines at the vertical sizes fit the safe width.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `VerticalShort.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.basic.Rect;
import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AlignType;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import starter.StarterScene;

/**
 * rules/coordinates-and-safe-area.md and rules/text.md: a 9:16 short. Checks the vertical safe
 * area (clear of the Shorts button rail and title), that the audit reports content under those
 * overlays, and that headline and body lines at the vertical sizes fit the safe width.
 */
public class VerticalShort extends StarterScene {

    @Override
    public void setupSketch() {
        System.setProperty("vertical", "true");   // what -Dvertical=true does, so the test runner needs no flag
        configure(true);
    }

    @Override
    public void runSketch() throws Exception {
        Rect view = getMathView(), safe = safeArea();
        System.out.printf("CHECK %s vertical view %.2f x %.2f, safe area x %.3f..%.3f, y %.3f..%.3f%n",
                Math.abs(view.getHeight() - 64 / 9.0) < 1e-6 && near(safe, -1.61, 1.61, -2.148, 3.2) ? "ok" : "FAIL",
                view.getWidth(), view.getHeight(), safe.xmin, safe.xmax, safe.ymin, safe.ymax);

        // Centring against the safe area must centre on screen, or every title and CTA drifts sideways.
        TextMathObject cta = text("Follow for more", V_TITLE);
        cta.stack().withDestinyAnchor(AnchorType.CENTER).toObject(safe);
        Rect ctaBox = cta.getBoundingBox();
        double ctaX = (ctaBox.xmin + ctaBox.xmax) / 2;
        System.out.printf("CHECK %s centred in safeArea() is centred on screen (centre x %.3f)%n",
                Math.abs(ctaX) < 1e-6 ? "ok" : "FAIL", ctaX);

        // layout.md "Headings": a two-line heading, lines centred on each other, the block centred on screen.
        MathObjectGroup heading = MathObjectGroup.make(text("Why the loss", V_TITLE), text("curve flattens", V_TITLE));
        heading.setLayout(LayoutType.LOWER, 0.06);
        heading.align(safe, AlignType.UPPER);
        heading.align(safe, AlignType.HCENTER);
        boolean centred = true;
        for (MathObject<?> line : heading) {
            Rect b = line.getBoundingBox();
            centred &= Math.abs((b.xmin + b.xmax) / 2) < 1e-6;
        }
        System.out.printf("CHECK %s two-line heading: each line centred on screen, top at %.3f (safe top %.3f)%n",
                centred && Math.abs(heading.getBoundingBox().ymax - safe.ymax) < 1e-6 ? "ok" : "FAIL",
                heading.getBoundingBox().ymax, safe.ymax);

        // coordinates-and-safe-area.md: the main content goes in the middle of the room left under the heading,
        // not stacked against it. Stacked, a short chart leaves the lower half of the screen empty.
        Rect room = Rect.make(safe.xmin, safe.ymin, safe.xmax, heading.getBoundingBox().ymin - 0.3);
        Shape chart = Shape.rectangle(Vec.to(-1.4, -1), Vec.to(1.4, 1));
        chart.stack().withDestinyAnchor(AnchorType.CENTER).toObject(room);
        Rect chartBox = chart.getBoundingBox();
        double gapAbove = room.ymax - chartBox.ymax, gapBelow = chartBox.ymin - room.ymin;
        System.out.printf("CHECK %s content centred in the room under the heading: %.3f above, %.3f below%n",
                Math.abs(gapAbove - gapBelow) < 1e-6 && gapBelow > 0 ? "ok" : "FAIL", gapAbove, gapBelow);

        // text.md: LaTeX on 9:16 is 2.5 times the 16:9 scales, so its letters match the V_ text sizes.
        StringBuilder pairs = new StringBuilder();
        boolean matches = true;
        // getHeight() of a text is its line height, of LaTeX the glyph's, so compare each pair's ratio with the 16:9 pair's.
        for (double[][] p : new double[][][] {{{0.55, TITLE}, {1.38, V_TITLE}}, {{0.35, BODY}, {0.88, V_BODY}}, {{0.30, SMALL}, {0.75, V_SMALL}}}) {
            double wide = latexX(p[0][0]) / text("x", p[0][1]).getHeight(), tall = latexX(p[1][0]) / text("x", p[1][1]).getHeight();
            matches &= Math.abs(tall / wide - 1) < 0.05;
            pairs.append(String.format(" %.2f -> %.2f: ratio %.3f vs %.3f;", p[0][0], p[1][0], wide, tall));
        }
        System.out.printf("CHECK %s LaTeX scales 1.38 / 0.88 / 0.75 on 9:16 keep the 16:9 proportion to the text sizes:%s%n", matches ? "ok" : "FAIL", pairs);

        // A headline and a body line at the vertical sizes, placed against the safe area.
        TextMathObject head = text("Why the loss curve flattens", V_TITLE);
        head.align(safe, AlignType.UPPER);
        head.align(safe, AlignType.LEFT);
        TextMathObject body = text("Each step moves the weights a little downhill", V_BODY);
        body.stack().withGaps(0.25).withDestinyAnchor(AnchorType.LOWER_AND_ALIGNED_LEFT).toObject(head);
        System.out.printf("CHECK %s widths: headline %.2f, body line %.2f, safe width %.2f%n",
                head.getWidth() <= safe.getWidth() && body.getWidth() <= safe.getWidth() ? "ok" : "FAIL",
                head.getWidth(), body.getWidth(), safe.getWidth());

        if (!Boolean.getBoolean("audit")) {
            add(head, body);
            System.out.println("CHECK ok audit cases skipped: run with -Daudit=true");
            waitSeconds(1);
            return;
        }
        String quiet = auditOf(() -> add(head, body));
        System.out.printf("CHECK %s audit, content inside safeArea(): %s%n", quiet.isEmpty() ? "ok" : "FAIL",
                quiet.isEmpty() ? "nothing reported" : quiet);

        TextMathObject rail = text("under the buttons", V_SMALL);
        rail.align(view, AlignType.RIGHT);
        String railAudit = auditOf(() -> add(rail));
        remove(rail);
        TextMathObject low = text("under the title", V_SMALL);
        low.align(view.addGap(0, -0.3), AlignType.LOWER);
        String lowAudit = auditOf(() -> add(low));
        remove(low);
        System.out.printf("CHECK %s audit reports the button rail (%s) and the bottom band (%s)%n",
                railAudit.contains("spans x") && lowAudit.contains("bottom at") ? "ok" : "FAIL",
                railAudit.isEmpty() ? "nothing" : "reported", lowAudit.isEmpty() ? "nothing" : "reported");
        waitSeconds(1);
    }

    /** Runs one beat containing {@code body} and returns what the audit printed at its end. */
    private String auditOf(Runnable body) {
        beat(0.3);
        body.run();
        PrintStream out = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true));
        try {
            endBeat();
        } finally {
            System.setOut(out);
        }
        return String.join(" | ", captured.toString().lines().filter(l -> l.startsWith("AUDIT")).toList());
    }

    private static double latexX(double scale) {
        return com.jmathanim.mathobjects.text.LatexMathObject.make("$x$").scale(scale).getHeight();
    }

    private static boolean near(Rect r, double xmin, double xmax, double ymin, double ymax) {
        return Math.abs(r.xmin - xmin) < 1e-3 && Math.abs(r.xmax - xmax) < 1e-3
                && Math.abs(r.ymin - ymin) < 1e-3 && Math.abs(r.ymax - ymax) < 1e-3;
    }

    public static void main(String[] args) {
        render(new VerticalShort());
    }
}
```
