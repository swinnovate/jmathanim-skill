# LayoutBasics

rules/layout.md: a title, a left-aligned bullet list under it, and a measured grid table.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `LayoutBasics.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.basic.Vec;
import com.jmathanim.enums.AlignType;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.BoxDirection;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.utils.layouts.BoxLayout;
import starter.StarterScene;

/** rules/layout.md: a title, a left-aligned bullet list under it, and a measured grid table. */
public class LayoutBasics extends StarterScene {

    private static final String[] BULLETS = {
            "• Stack every block under the one above it",
            "• Group related objects, then lay out the group",
            "• Nudge only after everything is placed"};

    private static final String[][] TABLE = {
            {"Method", "Predicts", "Space"},
            {"Pixel model", "next frame", "pixels"},
            {"Latent model", "next state", "embeddings"}};

    /** Cells may hold several lines; a row is as tall as its tallest cell. */
    private static final String[][][] FITTED = {
            {{"Method"}, {"Predicts"}},
            {{"Pixel model"}, {"the next frame,", "pixel by pixel"}},
            {{"Latent model"}, {"the next state"}}};

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject title = text("Layout without coordinates", TITLE);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        MathObjectGroup bullets = MathObjectGroup.make();
        for (String b : BULLETS) bullets.add(text(b, BODY));
        bullets.setLayout(LayoutType.LLOWER, 0.04);
        bullets.stack().withGaps(0.15).withDestinyAnchor(AnchorType.LOWER).toObject(title);
        bullets.align(getMathView().addGap(-0.15, 0), AlignType.LEFT);

        MathObjectGroup table = table(TABLE);
        table.stack().withGaps(0.2).withDestinyAnchor(AnchorType.LOWER).toObject(bullets);
        table.align(getMathView(), AlignType.HCENTER);

        beat(3);
        play.showCreation(LONG, title);
        endBeat();

        beat(3);
        play.showCreation(STANDARD, bullets);
        endBeat();

        beat(3);
        play.showCreation(STANDARD, table);
        endBeat();

        MathObjectGroup fitted = fittedTable(FITTED);
        fitted.stack().withGaps(0.2).withDestinyAnchor(AnchorType.LOWER).toObject(bullets);
        fitted.align(getMathView(), AlignType.HCENTER);
        checkFitted(fitted);
        beat(3);
        play.run(com.jmathanim.animations.Commands.fadeOut(QUICK, table), com.jmathanim.animations.Commands.fadeIn(QUICK, fitted));
        remove(table);
        endBeat();

        // Composite anchor: to the right of a box, tops level. smash(): pulled back on screen.
        play.fadeOut(QUICK, MathObjectGroup.make(bullets, fitted));
        Shape box = Shape.rectangle(Vec.to(-0.5, -0.3), Vec.to(0.5, 0.3)).setFillAlpha(0).setDrawColor("#444444");
        TextMathObject note = text("note", BODY);
        note.stack().withGaps(0.05).withDestinyAnchor(AnchorType.RIGHT_AND_ALIGNED_UPPER).toObject(box);
        TextMathObject stray = text("pulled back on screen", BODY);
        stray.moveTo(Vec.to(2.2, -1.2));
        stray.smash(com.jmathanim.basic.Rect.make(SAFE_LEFT, SAFE_BOTTOM, SAFE_RIGHT, SAFE_TOP));
        System.out.printf("CHECK %s RIGHT_AND_ALIGNED_UPPER: note left %.2f (box right 0.50 + gap), tops %.3f / %.3f%n",
                Math.abs(note.getBoundingBox().xmin - 0.55) < 1e-3 && Math.abs(note.getBoundingBox().ymax - 0.3) < 1e-3 ? "ok" : "FAIL",
                note.getBoundingBox().xmin, note.getBoundingBox().ymax, box.getBoundingBox().ymax);
        System.out.printf("CHECK %s smash() moved the stray label inside the safe area, touching its corner (%.2f, %.2f)%n",
                Math.abs(stray.getBoundingBox().xmax - SAFE_RIGHT) < 1e-3 && Math.abs(stray.getBoundingBox().ymin - SAFE_BOTTOM) < 1e-3 ? "ok" : "FAIL",
                stray.getBoundingBox().xmax, stray.getBoundingBox().ymin);
        // coordinates-and-safe-area.md: a Vec (and a Point) is read with getX()/getY(); a Rect has public fields.
        Vec c = box.getCenter();
        com.jmathanim.mathobjects.points.Point dot = com.jmathanim.mathobjects.points.Point.at(0.3, -0.2);
        com.jmathanim.basic.Rect r = box.getBoundingBox();
        System.out.printf("CHECK %s reading coordinates: centre (%.2f, %.2f), point (%.2f, %.2f), box x %.2f..%.2f%n",
                c.getX() == 0 && c.getY() == 0 && dot.getX() == 0.3 && dot.getY() == -0.2 && r.xmin == -0.5 && r.xmax == 0.5 ? "ok" : "FAIL",
                c.getX(), c.getY(), dot.getX(), dot.getY(), r.xmin, r.xmax);
        beat(2);
        play.fadeIn(QUICK, MathObjectGroup.make(box, note, stray));
        endBeat();
    }

    /**
     * Each column as wide as its widest cell, each row as tall as its tallest cell. A row is its
     * cells laid out RIGHT with no gap; the table is its rows laid out LLOWER with no gap.
     */
    private static MathObjectGroup fittedTable(String[][][] data) {
        int rows = data.length, cols = data[0].length;
        MathObjectGroup[][] content = new MathObjectGroup[rows][cols];
        double[] colW = new double[cols], rowH = new double[rows];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                MathObjectGroup lines = MathObjectGroup.make();
                for (String s : data[r][c]) lines.add(text(s, BODY).setBold(r == 0));
                lines.setLayout(LayoutType.LLOWER, 0.02);
                content[r][c] = lines;
                colW[c] = Math.max(colW[c], lines.getWidth() + 0.12);
                rowH[r] = Math.max(rowH[r], lines.getHeight() + 0.06);
            }
        }
        MathObjectGroup table = MathObjectGroup.make();
        for (int r = 0; r < rows; r++) {
            MathObjectGroup row = MathObjectGroup.make();
            for (int c = 0; c < cols; c++) {
                Shape box = Shape.rectangle(Vec.to(0, 0), Vec.to(colW[c], rowH[r]))
                        .setDrawColor("#444444").setFillAlpha(0).setThickness(2);
                MathObjectGroup cell = MathObjectGroup.make(box, content[r][c]);
                cell.setLayout(LayoutType.CENTER, 0);
                row.add(cell);
            }
            row.setLayout(LayoutType.RIGHT, 0);
            table.add(row);
        }
        table.setLayout(LayoutType.LLOWER, 0);
        return table;
    }

    /** Every row must start at the same x and each column's cells must share their left edge. */
    private static void checkFitted(MathObjectGroup t) {
        double worst = 0;
        MathObjectGroup first = (MathObjectGroup) t.get(0);
        for (int r = 1; r < t.size(); r++) {
            MathObjectGroup row = (MathObjectGroup) t.get(r);
            for (int c = 0; c < row.size(); c++)
                worst = Math.max(worst, Math.abs(row.get(c).getBoundingBox().xmin - first.get(c).getBoundingBox().xmin));
        }
        System.out.printf("CHECK %s fitted table columns line up (worst offset %.4f)%n", worst < 1e-6 ? "ok" : "FAIL", worst);
    }

    /** Every cell gets the widest and tallest cell's size, so rows and columns line up. */
    private static MathObjectGroup table(String[][] data) {
        int cols = data[0].length;
        TextMathObject[] texts = new TextMathObject[data.length * cols];
        double w = 0, h = 0;
        for (int r = 0; r < data.length; r++) {
            for (int c = 0; c < cols; c++) {
                TextMathObject t = text(data[r][c], BODY).setBold(r == 0);
                texts[r * cols + c] = t;
                w = Math.max(w, t.getWidth());
                h = Math.max(h, t.getHeight());
            }
        }
        w += 0.12;
        h += 0.06;
        MathObjectGroup table = MathObjectGroup.make();
        for (TextMathObject t : texts) {
            Shape box = Shape.rectangle(Vec.to(0, 0), Vec.to(w, h)).setDrawColor("#444444").setFillAlpha(0).setThickness(2);
            MathObjectGroup cell = MathObjectGroup.make(box, t);
            cell.setLayout(LayoutType.CENTER, 0);
            table.add(cell);
        }
        BoxLayout grid = BoxLayout.make(cols, 0, 0);
        grid.setBoxDirection(BoxDirection.RIGHT_DOWN);   // default fills rows upward: header would end up at the bottom
        table.setLayout(grid);
        return table;
    }

    public static void main(String[] args) {
        render(new LayoutBasics());
    }
}
```
