# Live values: counters, followers, trails

For anything driven by a number: a counter ticking up, a dot riding a curve, a label that stays next to a moving object, a wheel that keeps turning.

## Counters

Put a `{#0}` placeholder in the text and animate the number behind it:

```java
TextMathObject co2 = TextMathObject.make("CO2: {#0} ppm", BODY).setFont(FONT).setArgumentFormat(0, "0");
add(co2);
play.scalar(STANDARD, 315, 420, co2.getArg(0));        // counts 315 → 420
```

- The format is a Java `DecimalFormat` pattern: `"0"` whole numbers, `"0.0"` one decimal, `"#,##0"` thousands separators. It follows the default locale, which on many machines prints a decimal comma ("2,4"). `configure()` sets the locale to US English, so `StarterScene` scenes always get a point. Without the starter, call `Locale.setDefault(Locale.US)` before building any counter. Example: `examples/Dynamic.java` checks it under a German locale.
- `{#1}`, `{#2}`… add more numbers. `play.scalar` takes several at once, but they all share one from/to. For different ranges at the same time, give each its own `ScalarAnimation` in one `play.run`:

```java
play.run(ScalarAnimation.make(STANDARD, 7, 5, slots.getArg(0)),     // 7 → 5
         ScalarAnimation.make(STANDARD, 4, 2, slots.getArg(1)));    // 4 → 2, at the same time
```

- `LatexMathObject.make("$T = {#0}$")` works the same way with `getArg(0)`. Its default format is `0.00`. `getArgumentFormat(0)` returns null until you set one, on both classes, so set it before reading it.
- **Don't use `JMNumber`.** On 1.5.1 it shows one frozen glyph while its value changes (see `known-bugs.md`).
- **Change a counter only with `play.scalar` / `ScalarAnimation`, or redraw it yourself.** `t.getArg(0).setValue(v)` from code changes the number but not the drawn text: in an updater without `dependingOn` it never redraws, and with it, it redraws a frame late and ends a step behind. Call `t.performMathObjectUpdateActions()` right after `setValue` (below). Probe: `examples/MoreKnownBugs.md`.
- A plain-text counter is centred, so it grows both ways as digits are added. To keep its left edge still, re-align it from an updater (below).

## A value that drives other things

A `Scalar` is a number you can animate. An updater is code that runs every frame, as long as its object is on stage:

```java
FunctionGraph g = FunctionGraph.make(x -> 0.5 * Math.sin(Math.PI * x), -1.5, 1.5);
Scalar x = Scalar.make(-1.5);
Shape dot = Shape.circle().scale(0.04).setColor("#C62828");
dot.registerUpdater(AlwaysUpdater.make(m -> {
    m.moveTo(Vec.to(x.getValue(), g.getFunctionValue(x.getValue())));
    return true;
}).dependingOn(x));
TextMathObject y = TextMathObject.make("{#0}", BODY).setFont(FONT);
y.registerUpdater(AlwaysUpdater.make(m -> {
    y.getArg(0).setValue(g.getFunctionValue(x.getValue()));
    y.performMathObjectUpdateActions();                                           // redraw the number now
    m.stack().withGaps(0.03).withDestinyAnchor(AnchorType.UPPER).toObject(dot);   // stays above the dot
    return true;
}).dependingOn(x));
add(g, dot, y);
play.scalar(LONG, -1.5, 1.5, x);
```

- The updater must `return true`.
- `dependingOn(x)` makes it rerun when `x` changes. Without it, it runs every frame anyway.
- **A counter set in an updater needs `performMathObjectUpdateActions()`** after `setValue`, as above, or its text shows a stale number (see Counters).
- `obj.unregisterUpdater(u)` stops one; keep a reference to `u`.

## Shapes that change every frame

A radius that turns, an angle arc that opens, a graph traced as it grows: write each as a `ParametricCurve` with `(s, w) -> ...` lambdas, and set its `w` from one shared `Scalar` in an updater. Then one `ScalarAnimation` moves everything together, in step:

```java
Scalar theta = Scalar.make(0);
ParametricCurve arc = ParametricCurve.make(          // s runs 0..1 along the curve; w is the angle
        (s, w) -> 0.5 * Math.cos(s * w), (s, w) -> 0.5 * Math.sin(s * w), (s, w) -> 0.0, 0, 1, 80);
arc.registerUpdater(AlwaysUpdater.make(m -> { arc.setValue(Math.max(theta.getValue(), 1e-4)); return true; })
        .dependingOn(theta));
dot.registerUpdater(AlwaysUpdater.make(m -> {
    m.moveTo(0.5 * Math.cos(theta.getValue()), 0.5 * Math.sin(theta.getValue()));
    return true;
}).dependingOn(theta));
add(arc, dot);
playAnimation(ScalarAnimation.make(LONG, 0, Math.PI, theta));
```

- Keep `w` above 0 (`1e-4` here): a curve of length 0 has nothing to draw.
- Build such curves where they will be drawn; the recompute ignores `shift()` (`charts.md`).

## Trails

```java
dot.moveTo(start);                     // place the marker FIRST
Trail trail = Trail.make(dot);         // then make the trail
trail.setDrawColor("#E07B39").setThickness(6);
add(trail, dot);
```

A trail made before its marker is in place starts with a straight line from wherever the marker was. `raisePen()` and `lowerPen()` pause and resume drawing.

## Continuous motion

For something that keeps moving while other animations play, such as a spinning fan, a ticking clock hand or a drifting cloud, use an updater with the frame time:

```java
fan.registerUpdater(AlwaysUpdater.make(m -> { m.rotate(Math.PI * getDt()); return true; }));   // half a turn a second
add(fan);
```

It keeps going through every `play.*` call and `waitSeconds`, until you `remove` the object or unregister the updater.

Example: `examples/Dynamic.java`.
