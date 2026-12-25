# KnownBugs

rules/known-bugs.md and rules/images-and-svg.md: measures each known bug instead of trusting notes about it. Each probe prints how many frames an animation took and whether the object ended up on stage. The test runner fails on "CHECK FAIL"; "CHECK changed" means the library behaves differently from what known-bugs.md says, so the rule needs updating.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `KnownBugs.java` beside your scenes and change its `package` line.

**This scene reproduces library bugs on purpose. Read it to understand a bug, but never copy code from it.**

```java
package examples;

import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.animations.Commands;
import com.jmathanim.mathobjects.JMImage;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.compound.MultiShapeObject;
import com.jmathanim.mathobjects.axes.CartesianGrid;
import com.jmathanim.mathobjects.text.JMNumber;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.utils.svg.SVGImport;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import starter.StarterScene;

/**
 * rules/known-bugs.md and rules/images-and-svg.md: measures each known bug instead of trusting
 * notes about it. Each probe prints how many frames an animation took and whether the object
 * ended up on stage. The test runner fails on "CHECK FAIL"; "CHECK changed" means the library
 * behaves differently from what known-bugs.md says, so the rule needs updating.
 */
public class KnownBugs extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        makeAssets();

        // 1. showCreation on a bitmap image
        JMImage img = JMImage.make("probe.png");
        img.setHeight(0.5);
        probe("showCreation(JMImage)", false, () -> play.showCreation(QUICK, img), img);
        remove(img);
        probe("fadeIn(JMImage)", true, () -> play.fadeIn(QUICK, img), img);

        // 2. showCreation on a CartesianGrid
        CartesianGrid grid = CartesianGrid.make(0, 0, 4, 4);
        grid.setDrawColor("#DDDDDD");
        probe("showCreation(CartesianGrid)", false, () -> play.showCreation(QUICK, grid), grid);
        remove(grid);
        probe("fadeIn(CartesianGrid)", true, () -> play.fadeIn(QUICK, grid), grid);

        // 3. An SVG file with plain paths loads as a MultiShapeObject and draws in normally
        MultiShapeObject svg = SVGImport.load("probe.svg");
        svg.setHeight(0.5);
        svg.stack().withGaps(0.3).withDestinyAnchor(AnchorType.RIGHT).toObject(img);
        probe("showCreation(SVG)", true, () -> play.showCreation(QUICK, svg), svg);

        MathObjectGroup.make(img, svg).setLayout(LayoutType.RIGHT, 0.3);
        waitSeconds(1);
        remove(img, svg);

        // 4. A missing image file: no exception, just an ERROR line and an empty object
        JMImage missing = JMImage.make("no-such-file.png");
        System.out.printf("CHECK ok JMImage.make(missing file) returned %s instead of throwing%n", missing == null ? "null" : "an object");

        // 5. Commands.crossOut: its red X stays on stage after the crossed-out object is gone
        TextMathObject word = text("crossed out", TITLE);
        word.center();
        add(word);
        int onStage = getMathObjects().size();
        playAnimation(Commands.crossOut(QUICK, word));
        play.fadeOut(QUICK, word);
        int left = getMathObjects().size() - (onStage - 1);
        System.out.printf("CHECK %s Commands.crossOut left %d stroke(s) on stage after its target was removed%n", left > 0 ? "ok" : "changed", left);
        for (MathObject<?> m : getMathObjects().toArray(new MathObject<?>[0])) remove(m);

        // 6. JMNumber: the value animates but the drawing stays frozen on one number (visible in the render)
        JMNumber n = JMNumber.make(0).setFormat("0");
        n.scale(2).center();
        add(n);
        play.scalar(STANDARD, 0, 420, n);
    }

    /** Runs {@code anim}, then reports frames used and whether {@code obj} is on stage, against the expectation. */
    private void probe(String what, boolean expectWorks, Runnable anim, MathObject<?> obj) {
        int before = getFrameCount();
        anim.run();
        double took = (getFrameCount() - before) / (double) fps;
        boolean onStage = getMathObjects().contains(obj);
        boolean works = onStage && took > 0;
        System.out.printf("CHECK %s %s: took %.2fs, on stage=%s -> %s (known-bugs.md says %s)%n",
                works == expectWorks ? "ok" : "changed", what, took, onStage,
                works ? "works" : "BROKEN", expectWorks ? "works" : "broken");
    }

    /** Writes a small PNG and SVG into resources/images/, where JMImage and SVGImport look. */
    private static void makeAssets() throws Exception {
        Path dir = Path.of("resources", "images");
        Files.createDirectories(dir);
        BufferedImage png = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = png.createGraphics();
        g.setColor(new Color(0xCFE3F5));
        g.fillRect(0, 0, 200, 200);
        g.setColor(new Color(0x1F6FB2));
        g.fillOval(40, 40, 120, 120);
        g.dispose();
        ImageIO.write(png, "png", new File(dir.toFile(), "probe.png"));
        Files.writeString(dir.resolve("probe.svg"), """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
                  <path d="M 10 90 L 50 10 L 90 90 Z" fill="#CDE8CF" stroke="#2E7D32" stroke-width="4"/>
                </svg>
                """);
    }

    public static void main(String[] args) {
        render(new KnownBugs());
    }
}
```
