# Charts

rules/charts.md: axes, function graphs, the area under a curve, an animated parameter, a data chart placed by moving the camera, parametric and polar curves, contour lines. The CHECK lines pin down why charts are never moved with shift(); "changed" means a library update fixed that.

A working example scene for JMathAnim 1.5.1, in package `examples`. It extends the starter, unless it says otherwise. To run it in a project, save the code below as `Charts.java` beside your scenes and change its `package` line.

```java
package examples;

import com.jmathanim.animations.showcreation.ShowCreation;
import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.LayoutType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.enums.TickType;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.axes.Axes;
import com.jmathanim.mathobjects.axes.AxisScale;
import com.jmathanim.mathobjects.axes.TickAxes;
import com.jmathanim.mathobjects.compound.MathObjectGroup;
import com.jmathanim.mathobjects.shapes.ContourPlot;
import com.jmathanim.mathobjects.shapes.FunctionGraph;
import com.jmathanim.mathobjects.shapes.ParametricCurve;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.styling.ColorScale;
import starter.StarterScene;

/**
 * rules/charts.md: axes, function graphs, the area under a curve, an animated parameter, a data
 * chart placed by moving the camera, parametric and polar curves, contour lines. The CHECK lines
 * pin down why charts are never moved with shift(); "changed" means a library update fixed that.
 */
public class Charts extends StarterScene {

    @Override
    public void setupSketch() {
        configure(false);
    }

    @Override
    public void runSketch() throws Exception {
        checkChartsIgnoreShift();

        // Pinned to the fixed camera, so the title stays put when the camera moves in beat 4.
        TextMathObject title = text("Charts", TITLE);
        title.setCamera(fixedCamera);
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);
        add(title);

        // 1. Math axes at the origin, ticks every 0.5, one custom LaTeX tick label.
        Axes axes = Axes.make();
        axes.setXAxisRange(-1.8, 1.8).setYAxisRange(-0.8, 0.8);
        axes.generatePrimaryXTicks(-1.5, 1.5, 0.5);
        axes.generatePrimaryYTicks(-0.5, 0.5, 0.5);
        axes.addXTicksLegend("$\\displaystyle\\frac{1}{4}$", 0.25, TickType.PRIMARY);   // \tfrac sets it at 0.64 size
        for (TickAxes t : axes.getXticks()) t.getLegend().scale(1.6);   // tick labels start under the text minimum
        for (TickAxes t : axes.getYticks()) t.getLegend().scale(1.6);
        FunctionGraph wave = FunctionGraph.make(x -> 0.5 * Math.sin(Math.PI * x), -1.5, 1.5);
        wave.setDrawColor("#1F6FB2").setThickness(4);
        beat(3);
        probe("fadeIn(Axes)", () -> play.fadeIn(QUICK, axes), axes);
        probe("showCreation(FunctionGraph)", () -> play.showCreation(STANDARD, wave), wave);
        endBeat();

        // 2. The area under the curve.
        Shape area = areaUnder(wave, 0, 1).setFillColor("#CFE3F5").setDrawColor("#CFE3F5").setLayer(-1);
        beat(2);
        play.fadeIn(QUICK, area);
        endBeat();

        // 3. A parameter animated with play.scalar: the lambda takes (x, w); w starts at 1.
        FunctionGraph param = FunctionGraph.make((x, w) -> 0.5 * Math.sin(w * Math.PI * x), -1.5, 1.5);
        param.setDrawColor("#1F6FB2").setThickness(4);
        beat(3);
        remove(area);
        play.transform(QUICK, wave, param);
        play.scalar(STANDARD, 1, 2, param);
        endBeat();
        play.fadeOut(QUICK, axes, param);

        // 4. A data chart. Axes scale data units onto the screen; the chart is built at the
        //    origin and the camera moves so the origin appears at the lower left.
        camera.setCenter(1.3, 0.75);
        Axes data = Axes.make();
        data.setXScale(AxisScale.linear(0, 2.6 / 100)).setYScale(AxisScale.linear(0, 1.4 / 50));
        data.setXAxisRange(0, 100).setYAxisRange(0, 50);
        data.generatePrimaryXTicks(0, 80, 20);   // data units; stop short of the axis label
        data.generatePrimaryYTicks(0, 40, 10);
        data.setXAxisLabel("\\textsf{epoch}").setYAxisLabel("\\textsf{loss}");   // sans serif, to match the rest
        double labelH = data.getXAxisLabel().getHeight();
        data.getXAxisLabel().scale(1.3);
        data.getYAxisLabel().scale(1.3);
        System.out.printf("CHECK %s axis-name labels can be restyled: height %.3f -> %.3f%n",
                data.getXAxisLabel().getHeight() > labelH * 1.2 ? "ok" : "FAIL", labelH, data.getXAxisLabel().getHeight());
        double[][] pts = {{10, 37}, {30, 22}, {50, 15}, {70, 9}, {90, 8}};
        MathObjectGroup dots = MathObjectGroup.make();
        for (double[] p : pts)
            dots.add(Shape.circle().scale(0.025).setColor("#1F6FB2").moveTo(data.toWorld(p[0], p[1])));
        // A curve in data units: convert x to data, evaluate, convert y back to the screen.
        FunctionGraph fit = FunctionGraph.make(
                x -> data.getYScale().toWorld(40 * Math.exp(-data.getXScale().toData(x) / 30) + 5),
                data.getXScale().toWorld(0), data.getXScale().toWorld(100));
        fit.setDrawColor("#E07B39").setThickness(4);
        // Tick labels come out below the 0.050 text minimum: scale them up; hide one where it would clash.
        TickAxes firstTick = data.getXticks().get(0);
        double tickH = firstTick.getLegend().getHeight();
        for (TickAxes t : data.getXticks()) t.getLegend().scale(1.6);
        for (TickAxes t : data.getYticks()) t.getLegend().scale(1.6);
        beat(3);
        play.fadeIn(QUICK, data);
        playAnimation(ShowCreation.make(STANDARD, dots).addDelayEffect(0.5));
        System.out.printf("CHECK %s tick labels %.3f high (under the 0.050 minimum), %.3f after scale(1.6) and a fade%n",
                tickH < 0.05 && firstTick.getLegend().getHeight() > 0.055 ? "ok" : "changed", tickH, firstTick.getLegend().getHeight());
        // generatePrimary*Ticks never makes a tick at 0, so getYticks().get(0) is the 10, not a 0 to hide.
        StringBuilder yValues = new StringBuilder();
        boolean allShown = true, noZero = true;
        for (TickAxes t : data.getYticks()) {
            double y = data.getYScale().toData(t.getTick().getCenter().getY());
            yValues.append(String.format(" %.0f", y));
            allShown &= t.isLegendVisible();
            noZero &= Math.abs(y) > 1e-6;
        }
        System.out.printf("CHECK %s y ticks%s: no tick at 0, every label shown%n", allShown && noZero ? "ok" : "FAIL", yValues);
        double quarterH = axes.getXticks().stream().mapToDouble(t -> t.getLegend().getHeight()).min().orElse(0);
        System.out.printf("CHECK %s smallest x tick label on the sine chart %.3f high (the 1/4 included; minimum 0.050)%n",
                quarterH >= 0.05 ? "ok" : "FAIL", quarterH);
        endBeat();
        beat(2);
        play.showCreation(STANDARD, fit);
        endBeat();
        play.fadeOut(QUICK, data, dots, fit);
        camera.reset();

        // 5. Parametric and polar curves.
        ParametricCurve lissajous = ParametricCurve.make(t -> 0.8 * Math.cos(3 * t), t -> 0.6 * Math.sin(2 * t), t -> 0.0, 0, 2 * Math.PI, 200);
        lissajous.setDrawColor("#1F6FB2").setThickness(4);
        ParametricCurve rose = ParametricCurve.makePolar(t -> 0.7 * Math.cos(3 * t), t -> t, 0, Math.PI, 200);
        rose.setDrawColor("#E07B39").setThickness(4);
        MathObjectGroup curves = MathObjectGroup.make(lissajous, rose);
        curves.setLayout(LayoutType.RIGHT, 0.4);
        curves.stack().withGaps(0.25).withDestinyAnchor(AnchorType.LOWER).toObject(title);
        beat(3);
        probe("showCreation(ParametricCurve)", () -> play.showCreation(STANDARD, curves), lissajous);
        endBeat();
        play.fadeOut(QUICK, curves);

        // 6. Contour lines of f(x, y), coloured by level with a built-in colour scale.
        ContourPlot hills = ContourPlot.make(
                (x, y) -> Math.exp(-2 * ((x - 0.5) * (x - 0.5) + y * y)) + Math.exp(-3 * ((x + 0.6) * (x + 0.6) + (y + 0.2) * (y + 0.2))),
                -1.8, 1.8, -0.9, 0.85, 180, 90, 0.3, 0.5, 0.7, 0.9);
        hills.applyColorScale(ColorScale.viridis(0.3, 0.9));
        for (Shape s : hills.getShapes()) s.setThickness(3);
        beat(3);
        probe("showCreation(ContourPlot)", () -> play.showCreation(STANDARD, hills), hills);
        endBeat();
        waitSeconds(1);
    }

    /** Charts are computed in screen coordinates and recomputed later, so a shift() does not stick. */
    private void checkChartsIgnoreShift() {
        FunctionGraph g = FunctionGraph.make((x, w) -> 0.5 * Math.sin(w * Math.PI * x), -1.5, 1.5);
        g.shift(0, -0.3);
        g.setValue(1);   // what play.scalar does on every frame
        double top = g.getBoundingBox().ymax;
        System.out.printf("CHECK %s FunctionGraph forgets shift() when recomputed: top at %.2f, shifted would be 0.20%n",
                Math.abs(top - 0.5) < 1e-3 ? "ok" : "changed", top);

        Axes a = Axes.make();
        a.setXAxisRange(-1, 1).setXAxisLabel("x");
        MathObjectGroup.make(a).shift(-0.5, 0);
        System.out.printf("CHECK %s Axes.toWorld ignores shift(): toWorld(0,0) = %s%n",
                Math.abs(a.toWorld(0, 0).getX()) < 1e-9 ? "ok" : "changed", a.toWorld(0, 0));
        System.out.printf("CHECK %s Axes bounding box is the whole view: %s%n",
                Math.abs(a.getBoundingBox().getWidth() - getMathView().getWidth()) < 1e-9 ? "ok" : "changed", a.getBoundingBox());
    }

    private void probe(String what, Runnable anim, MathObject<?> obj) {
        int before = getFrameCount();
        anim.run();
        double took = (getFrameCount() - before) / (double) fps;
        boolean works = getMathObjects().contains(obj) && took > 0;
        System.out.printf("CHECK %s %s: took %.2fs, on stage=%s%n", works ? "ok" : "FAIL", what, took, getMathObjects().contains(obj));
    }

    public static void main(String[] args) {
        render(new Charts());
    }
}
```
