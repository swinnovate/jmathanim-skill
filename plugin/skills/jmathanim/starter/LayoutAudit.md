# LayoutAudit.java

The layout checks behind `-Daudit=true`: content outside the safe area, overlapping text, text hidden under shapes, low contrast and hidden nested boxes. `StarterScene` runs it at every `endBeat()`; scenes never call it.

Write the code block below to `src/main/java/starter/LayoutAudit.java` in the user's project, exactly as it is. Copy it out programmatically, taking every line between the opening and closing fence, rather than retyping it: a dropped or changed line breaks every scene. The file must come out as 164 lines with SHA-256 `8e8f3d5e5235195094ebb831962b65e11ab3c51c4bb57b687553cd38b131db81`; if it doesn't, copy it again.

```java
package starter;

import com.jmathanim.basic.Rect;
import com.jmathanim.basic.Vec;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.axes.Axes;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.delimiters.AbstractConnector;
import com.jmathanim.mathobjects.delimiters.Delimiter;
import com.jmathanim.mathobjects.tippable.AbstractTippableObject;
import com.jmathanim.mathobjects.shapes.AbstractShape;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.AbstractLatexMathObject;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.styling.JMColor;

/**
 * The layout checks behind {@code -Daudit=true}, run by {@link StarterScene} at every endBeat().
 * Each finding is printed as one {@code AUDIT beat N:} line. Scenes never call it directly.
 */
final class LayoutAudit {
    private LayoutAudit() {}

    /**
     * Delimiter and connector labels are not stage objects and are not in any bounding box
     * (not even getBoundingBoxWithInternals on 1.5.1), so fold them in by hand.
     */
    private static Rect withLabel(MathObject<?> o, Rect b) {
        AbstractTippableObject<?> tip = null;
        if (o instanceof Delimiter d) tip = d.getLabelTip();
        if (o instanceof AbstractConnector<?> c) tip = c.getLabelTip();
        return (tip == null || b == null) ? b : Rect.union(b, tip.getBoundingBox());
    }

    /**
     * Reports anything on stage that pokes outside the safe area. The limits are
     * relative to the camera's view, so a moved camera (see rules/charts.md) is audited correctly.
     * Axes are skipped: their bounding box is always the whole view, whatever their range.
     */
    static void check(java.util.List<MathObject<?>> objects, int beatNumber, java.util.function.Function<MathObject<?>, Rect> safeOf) {
        java.util.List<Rect> texts = new java.util.ArrayList<>();
        java.util.List<String> textNames = new java.util.ArrayList<>();
        for (MathObject<?> o : objects) {
            if (o instanceof Axes) continue;
            Rect b = withLabel(o, o.getBoundingBoxWithInternals());
            if (b == null) continue;
            Rect safe = safeOf.apply(o);
            String name = o.getClass().getSimpleName();
            if (b.ymin < safe.ymin - EPS) System.out.printf("AUDIT beat %d: %s bottom at %.3f (limit %.3f)%n", beatNumber, name, b.ymin, safe.ymin);
            if (b.ymax > safe.ymax + EPS) System.out.printf("AUDIT beat %d: %s top at %.3f (limit %.3f)%n", beatNumber, name, b.ymax, safe.ymax);
            if (b.xmin < safe.xmin - EPS || b.xmax > safe.xmax + EPS)
                System.out.printf("AUDIT beat %d: %s spans x %.3f..%.3f (limit %.3f..%.3f)%n", beatNumber, name, b.xmin, b.xmax, safe.xmin, safe.xmax);
            collectTexts(o, texts, textNames);
        }
        for (int i = 0; i < texts.size(); i++)
            for (int j = i + 1; j < texts.size(); j++) {
                Rect a = texts.get(i), b = texts.get(j);
                if (a.xmin < b.xmax && b.xmin < a.xmax && a.ymin < b.ymax && b.ymin < a.ymax)
                    System.out.printf("AUDIT beat %d: text \"%s\" overlaps text \"%s\"%n", beatNumber, textNames.get(i), textNames.get(j));
            }
        textOnShapes(objects, beatNumber);
    }


    /** A text or a filled shape on stage, and where it falls in the draw order: by layer, then by when it was added. */
    private record Drawn(MathObject<?> obj, Rect box, int layer, int order) {
        boolean drawnAfter(Drawn o) { return layer != o.layer ? layer > o.layer : order > o.order; }
    }

    /**
     * Reports texts hidden under a filled shape drawn on top of them (added later, or on a higher
     * layer), texts with too little contrast against the filled shape behind them, and filled
     * shapes hidden inside an opaque one drawn on top.
     */
    private static void textOnShapes(java.util.List<MathObject<?>> objects, int beatNumber) {
        java.util.List<Drawn> texts = new java.util.ArrayList<>(), shapes = new java.util.ArrayList<>();
        int order = 0;
        for (MathObject<?> o : objects) order = collectDrawn(o, texts, shapes, order);
        for (Drawn t : texts) {
            Drawn under = null;
            boolean covered = false;
            Vec centre = t.box.getCenter();
            for (Drawn s : shapes) {
                if (t.box.xmax <= s.box.xmin || s.box.xmax <= t.box.xmin || t.box.ymax <= s.box.ymin || s.box.ymax <= t.box.ymin) continue;
                // Sample the shape itself, not its bounding box: a strike-through slash over a label is fine.
                AbstractShape<?> shape = (AbstractShape<?>) s.obj;
                if (s.drawnAfter(t) && coveredShare(t.box, shape) >= 0.3) {
                    System.out.printf("AUDIT beat %d: text \"%s\" is covered by a filled %s drawn on top of it (add the shape first, or setLayer(-1) on it)%n",
                            beatNumber, textName(t.obj), s.obj.getClass().getSimpleName());
                    covered = true;
                    break;
                }
                if (!s.drawnAfter(t) && shape.containsPoint(centre) && (under == null || s.drawnAfter(under))) under = s;
            }
            if (covered || under == null) continue;
            if (t.obj.getMp().getFillColor() instanceof JMColor ink && under.obj.getMp().getFillColor() instanceof JMColor back) {
                double a = luminance(ink), b = luminance(back);
                double ratio = (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
                if (ratio < 3) System.out.printf("AUDIT beat %d: text \"%s\" has contrast %.1f:1 on the %s behind it (want 3:1 or more)%n",
                        beatNumber, textName(t.obj), ratio, under.obj.getClass().getSimpleName());
            }
        }
        // A filled shape entirely inside an opaque one drawn on top of it is invisible: usually nested boxes in the wrong order.
        for (Drawn h : shapes)
            for (Drawn s : shapes) {
                if (s == h || !s.drawnAfter(h) || s.obj.getMp().getFillColor().getAlpha() < 0.95) continue;
                if (h.box.xmin < s.box.xmin || h.box.xmax > s.box.xmax || h.box.ymin < s.box.ymin || h.box.ymax > s.box.ymax) continue;
                if (coveredShare(h.box, (AbstractShape<?>) s.obj) < 1) continue;
                System.out.printf("AUDIT beat %d: a filled shape at (%.2f, %.2f), %.2f x %.2f, is hidden under a filled shape drawn on top of it (nested boxes: put the outermost on the lowest layer)%n",
                        beatNumber, h.box.getCenter().getX(), h.box.getCenter().getY(), h.box.getWidth(), h.box.getHeight());
                break;
            }
    }

    private static int collectDrawn(MathObject<?> o, java.util.List<Drawn> texts, java.util.List<Drawn> shapes, int order) {
        if (o instanceof MathObjectGroup g) {
            for (MathObject<?> m : g) order = collectDrawn(m, texts, shapes, order);
            return order;
        }
        Rect b = o.isVisible() ? o.getBoundingBox() : null;
        if (b == null || b.getWidth() == 0) return order + 1;
        int layer = o.getLayer() == null ? 0 : o.getLayer();
        if (o instanceof TextMathObject || o instanceof AbstractLatexMathObject) texts.add(new Drawn(o, b, layer, order));
        else if (o instanceof Shape && o.getMp().getFillColor().getAlpha() > 0.3) shapes.add(new Drawn(o, b, layer, order));
        return order + 1;
    }

    /** The share of a 7 x 3 grid of points across {@code box} that falls inside {@code shape}. */
    private static double coveredShare(Rect box, AbstractShape<?> shape) {
        int inside = 0;
        for (int i = 0; i < 7; i++)
            for (int j = 0; j < 3; j++)
                if (shape.containsPoint(Vec.to(box.xmin + box.getWidth() * (i + 0.5) / 7, box.ymin + box.getHeight() * (j + 0.5) / 3))) inside++;
        return inside / 21.0;
    }

    /** WCAG relative luminance of a colour. */
    private static double luminance(JMColor c) {
        double[] rgb = {c.getRed(), c.getGreen(), c.getBlue()};
        for (int i = 0; i < 3; i++) rgb[i] = rgb[i] <= 0.03928 ? rgb[i] / 12.92 : Math.pow((rgb[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2];
    }

    private static String textName(MathObject<?> o) {
        String s = o instanceof TextMathObject t ? t.getText() : ((AbstractLatexMathObject<?>) o).getText();
        if (s == null) return "(part of a formula)";   // e.g. getShapesOfTag(): a LaTeX piece with no source text
        return s.length() > 30 ? s.substring(0, 30) + "…" : s;
    }

    private static final double EPS = 1e-6;

    /** Text inside groups counts too; a label inside a box is fine, two texts on top of each other are not. */
    private static void collectTexts(MathObject<?> o, java.util.List<Rect> boxes, java.util.List<String> names) {
        if (o instanceof MathObjectGroup g) {
            for (MathObject<?> m : g) collectTexts(m, boxes, names);
        } else if ((o instanceof TextMathObject || o instanceof AbstractLatexMathObject) && o.isVisible()) {
            Rect b = o.getBoundingBox();
            if (b == null || b.getWidth() == 0) return;
            boxes.add(b);
            names.add(textName(o));
        }
    }

}
```
