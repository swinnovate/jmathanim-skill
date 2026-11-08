# Images and SVG

Both load from **`resources/images/`, relative to the working directory**. That is a folder on disk, not the Java classpath. Pass the **file name only**, or a full path prefixed with `!` (`"!C:/art/logo.png"`).

**A missing or unreadable file doesn't throw.** It logs an `ERROR` and gives you an empty object, so the video just lacks the picture. Read the log.

## Bitmaps: JMImage

```java
JMImage photo = JMImage.make("diagram.png");      // NOT "resources/images/diagram.png"
photo.setHeight(0.8);                             // size by height; the view is 2.25 tall
photo.stack().withGaps(0.1).withDestinyAnchor(AnchorType.LOWER).toObject(title);
play.fadeIn(STANDARD, photo);                     // NOT showCreation (see below)
```

- **Enter with `fadeIn`, `add` or `play.moveIn(...)`, never `showCreation`.** On 1.5.1, `showCreation` on a `JMImage` logs `Couldn't create ShowCreation strategy`, takes 0 seconds, and **never adds the image**. The image is simply missing from the video, and the only trace is that log line.
- `shift`, `moveTo`, `scale`, `rotate` and `fadeOut` work normally.
- Formats: PNG, JPG, BMP and anything else JavaFX reads.

## Vector graphics: SVGImport

```java
MultiShapeObject icon = SVGImport.load("icon.svg");
icon.setHeight(0.5);
play.showCreation(STANDARD, icon);                 // draws path by path
```

- It returns a `MultiShapeObject`, a group of `Shape`s, one per path. Style or animate them together or one by one.
- Orientation is preserved: an SVG that points up still points up.
- Use **plain paths only**. Text elements, markers (arrowheads), gradients and filters don't import correctly. Convert text to paths in your editor first.
- Imported strokes already scale with the icon (`SVGImport` turns on `thicknessTracksScale`).

## Inline paths: Shape.fromSVGPath

For a single icon without a file:

```java
Shape s = Shape.fromSVGPath("M 0 0 L 100 0 L 100 60 L 50 90 L 0 60 Z");
s.setHeight(0.6);
s.moveTo(Vec.to(0, 0));     // path units are raw SVG units: always resize and reposition
```

It comes out in SVG units, often far off-screen until you move it. It may be mirrored vertically compared with an SVG editor, so check the first render.

## Choosing

| you have | use |
|---|---|
| a photo, screenshot or figure from a paper | `JMImage` + `fadeIn` |
| an icon or line drawing you want to draw on stroke by stroke | SVG + `showCreation` |
| a simple custom outline | build a `Shape` from points (see `shapes-and-styling.md`) or `fromSVGPath` |

Prefer redrawing a paper's figure as shapes over pasting it as an image. Shapes can be revealed, recoloured and animated piece by piece; a screenshot can only fade.

Example: `examples/KnownBugs.java`. It generates its own PNG and SVG.
