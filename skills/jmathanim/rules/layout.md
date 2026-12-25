# Layout: stack, align, groups

**Place objects relative to other objects or to the screen, never by typed coordinates.** When one block grows, everything stacked under it moves with it. With absolute positions, it overlaps. The exception is data: when a position *is* a value, such as a time on a timeline, map it through one function and place everything else relative to that (`charts.md`). Geometry is the same: a figure whose shape *is* its coordinates, such as a 3-4-5 triangle or a unit circle, is built from coordinates in its own units. Group it, then place the group relative to the screen, and its labels relative to its parts.

## stack(): put A next to B

```java
title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);                         // top centre, 0.05 from the edge
body.stack().withGaps(0.12).withDestinyAnchor(AnchorType.LOWER).toObject(title);   // body under title
label.stack().withGaps(0.04).withDestinyAnchor(AnchorType.RIGHT).toObject(box);    // label right of box
label.stack().withDestinyAnchor(AnchorType.CENTER).toObject(box);                  // label centred on box
```

- `withDestinyAnchor(X)` is the side of the *target* to attach to. By default the object attaches with its opposite side.
- `withGaps(g)` or `withGaps(gx, gy)` must come **before** `toObject`/`toScreen`.
- `toScreen(X)` picks its own anchors, so `withDestinyAnchor` before it is ignored. `toScreen(LEFT)` sets **both** x and y, so the object is also centred vertically. To move only one axis, use `align`.
- Corners: `DIAG1` upper-right, `DIAG2` upper-left, `DIAG3` lower-left, `DIAG4` lower-right.
- `withOriginAnchor(X)` overrides which part of the object attaches.
- `toObject` also takes a `Rect`, so you can place into a region with no shape to stack against: `card.stack().withDestinyAnchor(AnchorType.CENTER).toObject(safeArea())` centres the card in the safe area.
- Composite anchors attach and align in one step: `RIGHT_AND_ALIGNED_UPPER` puts the object to the right with the tops level. `LOWER_AND_ALIGNED_LEFT` puts it below with left edges level. All eight combinations exist.

## Headings are centred

Scene headings, the opening title and the closing card are **centred on screen**, every one, the whole way through. Body content (lists, diagrams, timelines) may be left-aligned. Headings never are. A heading that wraps keeps each line centred: build it as a group with `LayoutType.LOWER`, not `LLOWER`, which left-aligns the lines.

```java
MathObjectGroup heading = MathObjectGroup.make(text("Why the loss", V_TITLE), text("curve flattens", V_TITLE));
heading.setLayout(LayoutType.LOWER, 0.06);         // lines centred on each other
heading.align(safeArea(), AlignType.UPPER);        // top of the safe area
heading.align(safeArea(), AlignType.HCENTER);      // centred on screen
```

On 9:16, centre the main content in the room under the heading rather than stacking it there (`coordinates-and-safe-area.md`).

This works on 16:9 and 9:16 alike. `toScreen(ScreenAnchor.UPPER)` is also centred, but on 9:16 it puts the heading above the safe area, under the platform's top bar. Example: `examples/VerticalShort.java`.

## align(): match one edge, leave the other axis alone

```java
caption.align(diagram, AlignType.LEFT);                           // same left edge
list.align(getMathView().addGap(-0.04, 0), AlignType.LEFT);       // 0.04 inside the screen's left edge
```

The types are `LEFT`, `RIGHT`, `UPPER`, `LOWER`, `HCENTER` (same x centre) and `VCENTER` (same y centre).

## Groups and layouts

```java
MathObjectGroup bullets = MathObjectGroup.make(b1, b2, b3);
bullets.setLayout(LayoutType.LLOWER, 0.04);      // downward, left edges aligned
bullets.stack().withGaps(0.12).withDestinyAnchor(AnchorType.LOWER).toObject(title);
play.showCreation(STANDARD, bullets);            // animate the group, not each member
```

| layout | arrangement |
|---|---|
| `RIGHT` / `LEFT` | in a row, vertical centres aligned (`URIGHT`/`DRIGHT` align tops/bottoms) |
| `LOWER` / `UPPER` | in a column, horizontal centres aligned |
| `LLOWER` / `RLOWER` | in a column, left/right edges aligned: bullet lists, code |
| `CENTER` | every member centred on the first: a label inside a box |

`CircularLayout.make(Vec.to(0, 0), r)` arranges the members round a circle.

`setLayout` **does not move the first member**; it arranges the others around it. Position the group afterwards with `stack`, `align` or `center()`. Re-apply the layout after `group.add(x)`.

## The recipe that prevents overlap

1. Create every object for the slide.
2. Group related objects and apply a layout.
3. Stack each group under the previous one with `toObject`.
4. Only then nudge: indents, small shifts.
5. Check that the lowest group's `getBoundingBox().ymin` is ≥ −0.97 (see `coordinates-and-safe-area.md`).

To pull a stray label back on screen without working out the shift, use `label.smash(Rect.make(-1.96, -0.97, 1.96, 1.075))`. It moves the object the least distance that puts it inside the rectangle, and never resizes it.

Indent one bullet *after* the layout: `b2.shift(0.15, 0)`. Hanging indents for wrapped bullets: shift the continuation lines by the measured width of `"• "`.

## Grids and tables

Measure the widest and tallest cell, make every cell box that size, then let `BoxLayout` place them:

```java
double w = 0, h = 0;
for (TextMathObject t : cells) { w = Math.max(w, t.getWidth()); h = Math.max(h, t.getHeight()); }
w += 0.12; h += 0.06;                                    // padding
MathObjectGroup table = MathObjectGroup.make();
for (TextMathObject t : cells) {
    Shape box = Shape.rectangle(Vec.to(0, 0), Vec.to(w, h)).setDrawColor("#444444").setFillAlpha(0);
    MathObjectGroup cell = MathObjectGroup.make(box, t);
    cell.setLayout(LayoutType.CENTER, 0);
    table.add(cell);
}
BoxLayout grid = BoxLayout.make(columns, 0, 0);          // columns, gapX, gapY (0 = shared borders)
grid.setBoxDirection(BoxDirection.RIGHT_DOWN);           // REQUIRED: the default fills rows upward
table.setLayout(grid);
table.stack().withGaps(0.12).withDestinyAnchor(AnchorType.LOWER).toObject(title);
```

When one long column would make every cell wide, size each column by its widest cell and each row by its tallest cell instead:
1. Measure `colW[c]` and `rowH[r]`, plus padding.
2. Give cell (r, c) a box `colW[c]` × `rowH[r]`.
3. Make each row a group laid out `LayoutType.RIGHT` with gap 0.
4. Make the table a group of rows laid out `LayoutType.LLOWER` with gap 0.

A cell may hold several lines (an `LLOWER` group); its row grows to fit. See `fittedTable` in the example.

**On 9:16, measure before you place.** The safe width is only 3.22. In one trial, a 5-column table at `V_BODY` came out 3.5 wide. Compare `table.getWidth()` with `safeArea().getWidth()`, and if it doesn't fit, fix it in this order: `V_SMALL` text, then two-line cells, then swap rows and columns. Never scale the table down, because that shrinks the text below the minimum.

## Box around text

```java
Shape frame = Shape.rectangle(label.getBoundingBox().addGap(0.06, 0.04)).setFillAlpha(0);
```

Build it **after** the label's final position is set. A box is a snapshot of the bounding box at that moment.

## Fixed coordinates, when you really need them

`obj.setCenter(Vec)`, `setUpperLeft(Vec)` and `setToAnchor(AnchorType.LOWER, Vec)` place an anchor exactly. Use them for chart origins and safe-area corners, not for neighbours. Give `setToAnchor` only `CENTER` or a side. The corners `DIAG1`–`DIAG4` throw a NullPointerException there; they work only in `stack()` (`known-bugs.md`).

Example: `examples/LayoutBasics.java`.
