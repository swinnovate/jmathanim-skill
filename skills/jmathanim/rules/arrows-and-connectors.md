# Arrows and connectors

## Always set the head size

The library default is `arrowThickness` 20, which draws a fat shaft and a head as big as a label. **Set it on every arrow and connector:**

| use | `setArrowThickness` |
|---|---|
| links in diagrams, connectors between boxes | **5** |
| a standalone arrow or a thin axis | 6–8 |
| one deliberately bold arrow per scene | 12 |

`setArrowThickness` sizes the head *and* the shaft together. `setThickness()` doesn't make a head smaller, and `scale()` changes only the length.

**On 9:16, double these sizes** (links 10, standalone 12–16, bold 24). The thickness is in math units, and a vertical frame packs 270 px into a unit instead of 480, so the same number draws thinner. Measured at 1080p:

| `setArrowThickness` | 16:9 head / shaft | 9:16 head / shaft |
|---|---|---|
| 5 | 8 / 4 px | 6 / 2 px: the shaft is hard to see on a phone |
| 10 | 18 / 6 px | 10 / 4 px: the same shaft as 5 on 16:9 |

## Arrow: between two points

```java
Arrow a = Arrow.make(Vec.to(-1, 0), Vec.to(1, 0), ArrowType.ARROW1)
        .setDrawColor("#222222").setFillColor("#222222");     // set both, or the head is hollow
a.setArrowThickness(5);
Arrow both = Arrow.makeDouble(p, q, ArrowType.ARROW1, ArrowType.ARROW1);
a.setArrowCurvature(30 * DEGREES);                            // bend it (negative bends the other way)
```

Head types: `ARROW1`, `ARROW2`, `ARROW3`, `SQUARE`, `BULLET`, and `NONE_BUTT` / `NONE_ROUND` / `NONE_SQUARE` for a plain line.

Read an arrow's ends with `a.getStart().getVec()` and `a.getEnd().getVec()`, for example to send a dot along it.

## Connector: between two objects

A connector attaches to the objects' edges and keeps following them when they move:

```java
Connector link = Connector.make(encoder, predictor)
        .setDrawColor("#222222").setFillColor("#222222");
link.setArrowThickness(5);
```

For a span between two objects, for example a distance that stays attached while both ends move, give it a head at each end: `Connector.make(a, b, ArrowType.ARROW1, ArrowType.ARROW1)`. It leaves the same 0.1 gap to each object.

- It leaves a small gap at each end by default.
- For exact gaps, set the connection type explicitly first. In the default `AUTO` mode, the gap settings are ignored:

```java
link.setStartConnectionType(ConnectionType.BOXED).setEndConnectionType(ConnectionType.BOXED)
    .setStartGap(0.03, 0.03).setEndGap(0.03, 0.03);
```

## Elbows: SteppedConnector

For right-angle routing, don't chain segments by hand:

```java
Connector elbow = SteppedConnector.make(encoder, AnchorType.LOWER, target, AnchorType.LEFT);
elbow.setArrowThickness(5);
```

`SteppedConnector.make(a, b)` picks the sides automatically. The anchor form forces them. It returns a normal `Connector`, so styling and labels work the same.

## Labels on a connector

```java
link.addLabelTip(text("latent", BODY), true);       // any object: plain text or LaTeX; true = above / left of the line
link.getLabelTip().setRotationType(RotationType.FIXED).setLayer(1);
```

The label rides on the connector, so don't position a separate text object next to it. Use `RotationType.FIXED` so it stays upright. A LaTeX string also works (`addLabelTip("$z$", true)`), but comes out full size: `scale(0.5)` it.

## Braces and dimension marks

Under, over or beside any object or group:

```java
Delimiter brace = Delimiter.makeStacked(words, AnchorType.LOWER, DelimiterType.BRACE, 0.05);
brace.addLabelTip(text("three words", BODY));
play.showCreation(QUICK, brace);
```

Between two points of a shape: `Delimiter.make(shape.get(i), shape.get(j), DelimiterType.BRACE, gap)`.
- Use `get(i)`, the live path point that follows the shape, not `getPoint(i)`.
- The order of the two points decides which side it opens towards.

For both kinds:
- **Bring it in with `play.showCreation(...)`, not `add(...)`.** A delimiter that is only `add()`ed sits on stage but is never drawn (see `known-bugs.md`).
- `makeStacked` takes only `UPPER`, `LOWER`, `LEFT` and `RIGHT`.
- The label is outside every bounding box the library reports, so it can sink below the safe area unnoticed. `StarterScene`'s audit accounts for it.
- The other types are `BRACKET`, `PARENTHESIS`, `LENGTH_ARROW` and `LENGTH_BRACKET`.

Example: `examples/ArrowsAndConnectors.java`.

## Labels and marks on a shape

A tip rides on a shape's outline and follows it when the shape moves. `LabelTip` carries LaTeX; `TippableObject` carries any mark.

```java
LabelTip corner = LabelTip.make(tri, 0, "$A$").vertex(0);           // at point 0, upright, pushed outward
LabelTip side = LabelTip.make(tri, 0, "$c$").side(0).upSide(null)   // midpoint of side 0, outside the shape
        .rotation(RotationType.FIXED).gap(1.0);
corner.scale(0.5).setLayer(1);
TippableObject ticks = TippableObject.equalLengthTip(tri, 0, 2).side(1);         // two tick marks on side 1
TippableObject head = TippableObject.arrowHead(ring, 0, ArrowType.ARROW1);
head.scale(3).setLayer(1);
play.scalar(STANDARD, 0, 0.5, head);                                // slide it half way round the path
```

- **Place tips with `vertex(i)` and `side(i)`**, not perimeter fractions. A plain location (0 to 1) also works, and it is what `play.scalar` animates.
- `upSide(null)` puts a side label outside the shape, whichever way the path runs. Add `rotation(RotationType.FIXED)` to keep it upright. With the default it tilts along the side.
- `gap` is measured relative to the label's size. The default puts a side label almost on the line, and `1.0` clears it.
- A side label and an equal-length mark on the same side share its midpoint, so give the label that gap.
- An arrowhead tip is sized from the shape's stroke, which makes it tiny on a normal outline. Scale it up (`scale(3)`).
- The default label is full-size LaTeX: `scale(0.5)` it.
- A tip's position is only computed when it is first drawn. Before that, `getMarkLabelLocation()` reads (0, 0). Call `rebuildShape()` first if you need it.

Example: `examples/ShapeLabels.java`.
