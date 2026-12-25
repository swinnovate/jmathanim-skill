# Charts

Axes, function graphs, data plots, parametric and polar curves, contour lines. Every call here was rendered on 1.5.1; `examples/Charts.java` prints a `CHECK` line for each trap below.

## Build charts at the origin; move the camera instead

Plots are computed in screen coordinates, and the library recomputes them later. So `shift()` and `scale()` don't stick:
- **Graphs and curves forget a shift when they are recomputed.** `play.scalar` on a `FunctionGraph` or `ParametricCurve` rebuilds it from its formula, back at the unshifted place. A sideways shift is worse: the graph evaluates f at the shifted x.
- **Axes ignore a shift in part.** The axis labels are re-placed every frame at the unshifted axis end, which is often off-screen. `toWorld()` also keeps returning unshifted positions.
- **A non-zero `AxisScale` origin is no way out either.** The axis line moves, but its ticks stay at world 0.

Build every chart around (0, 0). If it should sit elsewhere on screen, move the camera:

```java
camera.setCenter(1.3, 0.75);     // world (0,0) now shows 1.3 left of and 0.75 below the screen centre
// ... build and animate the chart ...
camera.reset();
```

- Anything placed with `toScreen()` or `getMathView()` **after** the move follows the new view.
- Anything that must stay put while the camera moves, such as a title, goes on the fixed camera (see `motion-design.md`).
- `StarterScene`'s audit measures against the moved view.

## Axes

```java
Axes axes = Axes.make();
axes.setXAxisRange(-1.8, 1.8).setYAxisRange(-0.8, 0.8);            // segments, not lines across the view
axes.generatePrimaryXTicks(-1.5, 1.5, 0.5);                        // start, end, step
axes.generatePrimaryYTicks(-0.5, 0.5, 0.5);
axes.addXTicksLegend("$\\displaystyle\\frac{1}{4}$", 0.25, TickType.PRIMARY);   // one extra tick with a LaTeX label, full size
axes.setXAxisLabel("x");                                           // LaTeX, drawn just past the range end
play.fadeIn(QUICK, axes);
```

- **Always set the ranges.** Without them both axes run across the whole view, through the safe-area margins.
- **`getBoundingBox()` of an `Axes` is always the whole view**, whatever its range. So `stack()` and `align()` can't place it, and the audit skips it. Check its extent from the ranges yourself.
- To style the parts, use:
  - `getxAxis()` and `getyAxis()` for the axis lines;
  - each `TickAxes` in `getXticks()`, through its `getTick()` and `getLegend()`.
- **Tick labels come out 0.038 high**, below the 0.050 minimum for text. Scale them up: `for (TickAxes t : axes.getXticks()) t.getLegend().scale(1.6);` gives body size, and it sticks. `setLegendVisible(false)` hides one, for example where the curve crosses it. Scale a custom LaTeX label too, and write a fraction in it as `\\displaystyle\\frac`: `\\tfrac` or a plain `\\frac` is set at 0.64 size, too small to read.
- **`generatePrimaryXTicks` and `generatePrimaryYTicks` never make a tick at 0.** From 0 to 40 by 10 gives 10, 20, 30, 40, so `getYticks().get(0)` is the 10. There is no 0 label to hide where the axes meet.

## Function graphs

```java
FunctionGraph wave = FunctionGraph.make(x -> 0.5 * Math.sin(Math.PI * x), -1.5, 1.5);
wave.setDrawColor("#1F6FB2").setThickness(4);
play.showCreation(STANDARD, wave);
```

- **Always pass the x range.** The one-argument `make(f)` spans the full view width and follows the camera.
- **Area under a curve:** `areaUnder(wave, a, b)` from `StarterScene`, on layer −1 under the curve. Avoid `wave.getAreaShape(a, b)`: its fill shows a white sliver along the curve (see `known-bugs.md`).
- **Animate a parameter:** write the function as `(x, w) -> ...`. `w` starts at 1, and `play.scalar(STANDARD, 1, 2, graph)` sweeps it.
- `graph.getFunctionValue(x)` reads a value back, for example to put a dot on the curve.

## Data axes

To plot in data units (epochs, dB, ms), give each axis an `AxisScale`:

```java
data.setXScale(AxisScale.linear(0, 2.6 / 100));   // 100 data units span 2.6 screen units
data.setYScale(AxisScale.linear(0, 1.4 / 50));
data.setXAxisRange(0, 100).setYAxisRange(0, 50);  // ranges and ticks are in DATA units
data.generatePrimaryXTicks(0, 80, 20);            // stop short of the end: the axis label sits there
data.setXAxisLabel("\\textsf{epoch}").setYAxisLabel("\\textsf{loss}");   // sans serif, like the rest of the text
data.getXAxisLabel().scale(1.3);                  // axis names come out small: scale them like any LaTeX
dot.moveTo(data.toWorld(50, 15));                 // a data point, placed on screen
```

- The unit is the screen length you have for the axis divided by the data range.
- Keep the scale origin at 0 and place the chart with the camera.
- `AxisScale.logarithmic(base, origin, unit)` gives a log axis.
- A curve given in data units converts on the way in and on the way out:

```java
FunctionGraph fit = FunctionGraph.make(
        x -> data.getYScale().toWorld(f(data.getXScale().toData(x))),
        data.getXScale().toWorld(0), data.getXScale().toWorld(100));
```

## Parametric and polar curves

```java
ParametricCurve.make(t -> 0.8 * Math.cos(3 * t), t -> 0.6 * Math.sin(2 * t), t -> 0.0,   // x(t), y(t), z(t) = 0 in 2D
        0, 2 * Math.PI, 200);                                                         // t range, samples
ParametricCurve.makePolar(t -> 0.7 * Math.cos(3 * t), t -> t, 0, Math.PI, 200);      // r(t), angle(t)
```

- Pass a sample count. 200 is enough for curves with loops; the default 50 looks angular.
- `(t, w) -> ...` lambdas plus `play.scalar` animate a parameter, as for graphs.
- A curve you never animate is an ordinary shape, so `stack()` and layouts can place it. A curve whose parameter you animate must be built where it will be drawn.

## Contour lines

```java
ContourPlot hills = ContourPlot.make((x, y) -> f(x, y),
        -1.8, 1.8, -0.9, 0.85, 180, 90,      // bounds, then grid columns and rows
        0.3, 0.5, 0.7, 0.9);                 // the levels to draw
hills.applyColorScale(ColorScale.viridis(0.3, 0.9));
for (Shape s : hills.getShapes()) s.setThickness(3);
play.showCreation(STANDARD, hills);
```

- **Give bounds inside the safe area.** The short form `make(f, levels...)` samples the whole view. Lines are cut off at the bounds, so pick levels whose lines close inside them.
- **Colour scales:** `viridis`, `magma`, `inferno`, `plasma`, `turbo`, `rainbow` and `grayscale` are built in. Or build your own with `ColorScale.make().add(level, colour)`.

## Timelines and Gantt rows

Use bars on a time axis for sequences, schedules, processes and progress. `Axes` is the wrong tool here: it fixes the view, and its bounding box is the whole screen. Instead, map time to x through **one function**. That is the one place typed coordinates are right, because x *is* the data. Place everything else relative to it.

```java
Rect safe = safeArea();
x0 = safe.xmin + nameWidth + 0.12;            // row names take the left
x1 = safe.xmax - 0.1;                         // room for the last tick label
double tx(double t) { return x0 + (x1 - x0) * t / SPAN; }

Shape bar = Shape.rectangle(Rect.make(tx(a), y - BAR_H / 2, tx(b), y + BAR_H / 2)).setFillColor(fill);
name.setToAnchor(AnchorType.RIGHT, Vec.to(x0 - 0.12, y));             // row name, right-aligned
label.stack().withDestinyAnchor(AnchorType.CENTER).toObject(bar);     // on the full-size bar
```

- **Rows** are a fixed pitch apart (bar height + 0.28 reads well at 16:9). Put the axis 0.2 under the last row, with a tick every few units and the tick labels stacked `LOWER` onto the ticks.
- **Grow each bar from its left edge** with the recipe in `animation.md`. Don't morph a sliver into the bar, and don't use `growIn`, which grows from the centre.
- **Place a bar's label on the full-size bar, before you squash it**, then fade the label in after the bar grows. Adding it after the bar draws it on top.
- **Keep labels readable on the fill.** White needs a dark fill. The audit reports a label below 3:1 contrast, and one hidden under a bar.

Example: `examples/Timeline.java` (16:9). For a 9:16 short, the same code works against `safeArea()` with the `V_` text sizes.

## Also in the library, not covered here

`PolarGrid` and `VectorFieldPlot`. `CartesianGrid` is covered only by its entry in `known-bugs.md`: enter it with `fadeIn`.

Example: `examples/Charts.java`.
