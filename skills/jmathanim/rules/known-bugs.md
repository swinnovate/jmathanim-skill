# Known bugs in JMathAnim 1.5.1

Each entry was **reproduced by rendering**. Most have a probe in `examples/` that prints a `CHECK` line. If a future version fixes one, its probe prints `CHECK changed`, and the entry here should be updated.

Many of these fail **silently**: the build and the run succeed, and the only evidence is an `ERROR` line in the log or something missing from the video. Always scan the render log for `ERROR`.

| bug | symptom | do this instead | probe |
|---|---|---|---|
| an exception in `runSketch()` | the render **hangs forever** with no message; the mp4 stays a few bytes | start scenes with `StarterScene.render(new X())` | none (it would hang the suite) |
| `OvalBox.make(...)` corrupts its corners | four wild strokes zig-zag across the box | `StarterScene.roundedRectangle(w, h, r)` | `OvalBoxCheck` |
| `play.showCreation(JMImage)` | logs `Couldn't create ShowCreation strategy`; takes 0 s; the image is **never added** | `play.fadeIn(img)` or `add(img)` | `KnownBugs` |
| `play.showCreation(CartesianGrid)` | same: 0 s, nothing added | `play.fadeIn(grid)` or `add(grid)` | `KnownBugs` |
| a missing image or SVG file | no exception: an `ERROR` line and an empty object | check the file name; read the log | `KnownBugs` |
| `add(delimiter)` | the brace is on stage with a correct bounding box, but is **never drawn** | `play.showCreation(QUICK, delimiter)` | `ArrowsAndConnectors` |
| delimiter and connector labels missing from bounding boxes | layout and safe-area checks miss the label | measure `getLabelTip().getBoundingBox()` too; `StarterScene`'s audit does | `ArrowsAndConnectors` |
| `JMNumber` | the value animates, but the drawing stays frozen on one number | a `{#0}` placeholder in a `TextMathObject` (`dynamic.md`) | `KnownBugs` (visible in the render) |
| `Commands.crossOut` | its red X stays on stage after the crossed-out object is gone, and you get no handle to remove it | `CrossOutMathElements` (`text.md`) | `KnownBugs` |
| the scene's `fps` field before the first frame | it is 0, so anything timed from it before the first animation goes wrong: the first caption was stamped `00:00 --> 00:00` | `StarterScene` reads the frame rate from `config.getFps()`; in your own code, do the same | `FirstLineSay` |
| `disableAnimations()` | narration in the skipped part still plays, all piled up at the start | `StarterScene` overrides it to stay silent | none |
| custom config files are not on the classpath | `Error loading config file x.xml`; the scene runs with the defaults | put the file in `resources/config/` under the working directory | `Hello` |
| `\dfrac` in LaTeX | NullPointerException | `\frac` | none |
| `FunctionGraph.getAreaShape(a, b)` | the filled area shows a white sliver along the curve | `StarterScene.areaUnder(graph, a, b)` | `Charts` (visible in the render) |
| `getArgumentFormat(n)` on a `LatexMathObject` | returns null, so chaining a format onto it throws | keep the default `0.00`, or use a `TextMathObject` counter | `Dynamic` |
| `setToAnchor(a, point)` with a corner `DIAG1`–`DIAG4` (also `BASELINE*`, `UPPER/LOWER_AND_ALIGNED_*`, `BY_POINT`, `ZTOP`/`ZBOTTOM`) | NullPointerException | place by a side anchor, or `stack().withDestinyAnchor(DIAG3).toObject(...)`, where the corners work | `MoreKnownBugs` |
| `setUseObjectState(false)` on a fade of a **different** object than the one animated beside it | that object **never appears**: it stays fully transparent, with nothing in the log | use the flag only on the second animation of the *same* object (`animation.md`) | `MoreKnownBugs` |
| `fadeOut` of an object that is no longer on stage (a transform's source, or one taken off with `remove()`) | it is **put back** for the length of the fade, so the old object flashes up where it was | fade only what `getMathObjects()` still contains (`animation.md`) | `MoreKnownBugs` |
| `MoveAlongPath.make(..., true)` along a `FunctionGraph` | not constant speed: the object crawls at the bends and rushes the straight parts, has covered about 70% of the curve when time runs out, then **jumps** to the end. With `false` it finishes, but still speeds up and slows down | build the graph from evenly spaced points, `FunctionGraph.make(f, a, b, 300)`, and pass `false` | none |
| a `{#0}` counter whose value an updater sets with `getArg(0).setValue(v)` | the value changes but the drawn text doesn't: without `dependingOn` it never redraws; with it, it redraws a frame late and stays a step behind when the motion stops (146 for 150 in the probe) | call `t.performMathObjectUpdateActions()` right after `setValue`, or drive the value with `play.scalar` (`dynamic.md`) | `MoreKnownBugs` |
| `Commands.setColor` | resets the layer of every object it recolours to 0, from the first frame, so a background on −1 can cover labels and a label on 1 can sink under a fill | call `setLayer` again right after it | `MoreKnownBugs` |
| `play.transform` from a thin sliver to a wide bar | mid-morph it balloons into a tall block (25× the bar's height in the probe) before flattening | grow it from its edge by scaling. Normal rectangles bulge less: under 1.15× up to twice the width (`animation.md`) | `MoreKnownBugs` (visible in the render), `MoreAnimation` |

Traps that aren't bugs live with their topic:
- frame rounding: `timing-and-beats.md`;
- arrow heads: `arrows-and-connectors.md`;
- `BoxLayout` direction and `toScreen`: `layout.md`;
- two animations on one object, and transform removing its source: `animation.md`;
- fonts: `text.md`;
- `MathObject<?>`: `shapes-and-styling.md`;
- Windows file locks: `setup.md`.

Examples: `examples/KnownBugs.java`, `examples/MoreKnownBugs.java`, `examples/OvalBoxCheck.java`. They trigger the bugs on purpose, to show each failure: never copy code from them.
