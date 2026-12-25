# Shapes and styling

## Built-in shapes

Each is unit-sized, but they don't all sit at the same place. `circle()` (radius 1) and `regularInscribedPolygon(n)` are centred on the origin. `square()`, `triangle()`, `regularPolygon(n)` and `arc(angle)` have a corner or first vertex at the origin. Chain `.scale()` and `.moveTo()` onto them; both work about the shape's own centre, so the starting place rarely matters.

```java
Shape.circle()                 Shape.square()                Shape.regularInscribedPolygon(6)
Shape.triangle()               Shape.annulus(0.2, 0.45)      Shape.arc(Math.PI / 2)
Shape.rectangle(Vec.to(x0, y0), Vec.to(x1, y1))              Shape.rectangle(rect)   // from a Rect
Shape.segment(Vec.to(a, b), Vec.to(c, d))                    Shape.polygon(v1, v2, v3, ...)
Shape.polyLine(v1, v2, ...)    Shape.fromSVGPath("M 0 0 L 10 0 L 5 8 Z")   // SVG y points down: flip/resize after
```

**Rounded rectangle:** use `StarterScene.roundedRectangle(w, h, radius)`. **Never** `OvalBox.make(...)` (see `known-bugs.md`).

Boolean operations: `a.union(b)`, `a.intersect(b)`, `a.substract(b)`. The last one really is spelled with an extra s.

## Style with the `setXxx` names

```java
shape.setDrawColor("#1F6FB2")     // outline
     .setFillColor("#CFE3F5")     // inside
     .setThickness(4)             // outline width in screen units
     .setDashStyle(DashStyle.DASHED);   // SOLID, DASHED, DOTTED, DASHDOTTED
shape.setColor("#222222");        // both draw and fill
shape.setLayer(1);                // draw above layer 0
```

1.5.1 deprecated the short forms (`color()`, `thickness()`, `setLaTeX`…). Always use the `setXxx` names; `-Xlint:deprecation` reports any short form with its line.

**Write `MathObject<?>`, never a bare `MathObject`.** In 1.5.1, calling a setter *on* a bare `MathObject` variable returns `Stylable`, and assigning that back is a **compile error**:

```java
MathObject m = Shape.circle();
MathObject n = m.setColor("red");          // ERROR: Stylable cannot be converted to MathObject
MathObject<?> w = Shape.circle();
MathObject<?> v = w.setColor("red");       // fine
```

Colours can be SVG names (`"steelblue"`), hex (`"#4682B4"`), `JMColor.parse("#4682B4")` or `JMColor.rgba(r, g, b, a)` with components in 0–1.

## Fills: opaque or nothing

Use a fill alpha of **0 or 1 only**. For a pale fill, pick a pale opaque colour (`"#CFE3F5"`) rather than a dark colour at 30% alpha.
- A translucent fill changes colour with whatever happens to be behind it.
- It shows through the strokes of overlapping shapes.
- It looks muddy when `Commands.setColor` animates it.

`setFillAlpha(0)` gives an outline-only shape.

Don't use `setAlpha()` or the deprecated `alpha()`. They **multiply** the fill alpha instead of setting it, so two `setAlpha(0.5)` calls leave 0.25. Set `setFillAlpha`/`setDrawAlpha` explicitly.

## Gradients

```java
bar.setFillColor(JMLinearGradient.make(Vec.to(0, 0), Vec.to(0, 1))   // bottom to top
        .add(0, "#1F6FB2").add(1, "#E07B39"));
disc.setFillColor(JMRadialGradient.make(Vec.to(0.5, 0.5), 0.5)       // centre, radius
        .add(0, "#FFFFFF").add(1, "#1F6FB2"));
```

- Coordinates are fractions of the shape's bounding box: (0, 0) is its lower-left corner and (1, 1) its upper-right. So the gradient moves and stretches with the shape. `setRelativeToShape(false)` switches to math coordinates.
- Use opaque stop colours, by the rule above.
- `Commands.setColor` animates a gradient to a flat colour and back smoothly.

## Custom paths

A `Shape` is a path of points. Build one point by point:

```java
Shape leaf = new Shape();
leaf.getPath().addJMPoint(
        JMPathPoint.make(0, -0.3, 0.25, -0.15, -0.25, -0.15),   // x, y, then the entering and exiting Bezier handles
        JMPathPoint.make(0, 0.3, -0.25, 0.15, 0.25, 0.15));
Shape zig = new Shape();
for (int i = 0; i < 5; i++) zig.getPath().addJMPoint(JMPathPoint.lineTo(0.15 * i, i % 2 == 0 ? 0 : 0.3));
zig.get(0).setSegmentToThisPointVisible(false);                 // leave it open
```

- `lineTo(x, y)` adds a straight segment. `curveTo(v)` adds a curved one; set its handles with `getVEnter()`/`getVExit().copyCoordinatesFrom(...)`.
- **A path built this way closes itself**: the last point joins back to the first. To leave it open, hide the segment into the first point, as above. `getPath().openPath()` is *not* the way: it appends a copy of the first point, so the outline stays closed.
- Edit an existing shape the same way. For example, `square.getPath().getJmPathPoints().remove(3)` turns a square into a right triangle.

## Thickness doesn't scale with the shape

`thicknessTracksScale` is false by default: `shape.scale(3)` makes it bigger but keeps the line width. This is usually what you want, because lines stay consistent across a diagram. For icons or drawings that are shrunk to fit and should keep their proportions, opt in:

```java
icon.setThicknessTracksScale(true);
```

An explicit `.setThickness(n)` after `.scale()` always wins.

## Layers and draw order

Later-added objects draw on top. `setLayer(n)` overrides that: higher numbers are on top and the default is 0.
- Put labels and tips on layer 1 so a fill never covers them.
- Put backgrounds on layer −1.
- **`Commands.setColor` resets the layer to 0** on every object it recolours, from its first frame. A background on −1 that you recolour then draws in add order, often over labels added before it; a label on 1 that you recolour can sink under a fill. Call `setLayer` again right after the `setColor` animation (`known-bugs.md`).
- Within one layer, use `bringToFront()` / `sendToBack()`.
- **Nested filled boxes: the outermost goes at the back.** A container drawn after the boxes inside it hides all of them, with their labels if those share its layer. If you build inner-first, give each outer level a lower layer, for example `setLayer(-depth)`, where the outermost has the largest depth.

**Text on a filled shape needs contrast** of at least 3:1: dark text on yellow, not white. To dim an old label, recolour it to a grey that still reads, or fade it out. Recolouring it to its box's own fill leaves an invisible label on stage.

The audit (`-Daudit=true`) reports three problems:
- a label covered by a filled shape drawn on top of it;
- a label whose colour is too close to the shape behind it;
- a filled shape hidden entirely inside an opaque one drawn on top of it. It tests the shapes themselves, not their bounding boxes, so a strike-through slash over a label is fine. Example: `examples/TextOnShapes.java`.

## Reuse a look

```java
JMathAnimConfig.getConfig().createStyleFrom(prototype, "card");   // register once
box.setStyle("card");                                             // apply anywhere
```

## Drop shadow

For titles and big boxed callouts only, never on every cell:

```java
shape.getRendererEffects().setShadowParameters(0.05, 0.01, -0.01, "black", 0.7);   // blur, dx, dy, colour, alpha
```

It works the same on shapes, `LatexMathObject` and `TextMathObject`: set it on the object itself. All numbers are in math units.

`getRendererEffects().setGaussianBlurRadius(r)` blurs an object (see `motion-design.md`).

## Small icons

Explainers need pictograms: a sun, a factory, a tree, a battery. Build each from circles, rectangles and polygons inside a box about 0.5 units across, centred on the origin. Group the pieces, then place the group with `stack()` or `CENTER` it in a tile, like any other object. Don't build icons in place on the canvas: one group is easy to move, scale and animate together.

`showCreation` traces a small filled shape's outline before filling it. On arrowheads, dots and other tiny parts, this flashes a stray outline, so fade them in instead.

Example: `examples/ShapesAndStyle.java`.
