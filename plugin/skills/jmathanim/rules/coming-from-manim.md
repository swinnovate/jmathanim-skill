# Coming from Manim

JMathAnim covers most of what Manim does, under different names. **It is 2D only.** `Cube`/`Dodecahedron` draw as flat wireframes, with no depth, perspective or lighting. There is no 3D scene, camera orbit or surface plot.

## Name map

| Manim | JMathAnim | where |
|---|---|---|
| `Create`, `Write`, `DrawBorderThenFill` | `play.showCreation` (picks the style by object type) | `animation.md` |
| `Uncreate`, `Unwrite` | `ShowCreation.make(t, obj).setReversed(true)` | `animation.md` |
| `FadeIn`/`FadeOut`, `GrowFromCenter`, `SpinInFromNothing` | `fadeIn`/`fadeOut`, `Commands.growIn(t, obj)`, `growIn(t, angle, obj)` | `animation.md` |
| `Transform`/`ReplacementTransform` | `play.transform(t, a, b)` behaves like ReplacementTransform | `animation.md` |
| `TransformMatchingTex` | `StarterScene.matchingTransform(t, a, b)` | `text.md` |
| `AnimationGroup`, `Succession`, `LaggedStart` | `play.run`/`AnimationGroup.make`, `Concatenate.make`, `.addDelayEffect(p)` | `animation.md` |
| `MoveAlongPath`, `Rotating` | `MoveAlongPath.make(...)`, an updater using `getDt()` | `animation.md`, `dynamic.md` |
| `ValueTracker`, `add_updater`, `always_redraw` | `Scalar` + `play.scalar`, `registerUpdater(AlwaysUpdater.make(...))` | `dynamic.md` |
| `DecimalNumber`, `Integer` | a `{#0}` placeholder in text + `play.scalar(..., t.getArg(0))` | `dynamic.md` |
| `TracedPath` | `Trail.make(marker)` | `dynamic.md` |
| `Circumscribe`, `ShowPassingFlash` | `ContourHighlight.makeBBox(t, gap, obj)`, `Commands.contourHighlight(t, shape)` | `motion-design.md` |
| `Brace`, `BraceLabel` | `Delimiter.makeStacked(obj, AnchorType.LOWER, DelimiterType.BRACE, gap)` + `addLabelTip` | `arrows-and-connectors.md` |
| `Arrow`, `CurvedArrow`, `DashedVMobject` | `Arrow.make` + `setArrowCurvature`, `setDashStyle(DashStyle.DASHED)` | `arrows-and-connectors.md`, `shapes-and-styling.md` |
| `Union`, `Intersection`, `Difference` | `a.union(b)`, `a.intersect(b)`, `a.substract(b)` | `shapes-and-styling.md` |
| `Axes`, `NumberPlane`, `plot`, `get_area` | `Axes`, `CartesianGrid`, `FunctionGraph`, `StarterScene.areaUnder` | `charts.md` |
| `MovingCameraScene` | `play.zoomToRect`, `play.cameraShift` (built in) | `motion-design.md` |
| `arrange`, `arrange_in_grid`, `next_to` | `setLayout(LayoutType...)`, `BoxLayout`, `stack().toObject()` | `layout.md` |
| `ImageMobject`, `SVGMobject` | `JMImage`, `SVGImport.load` | `images-and-svg.md` |
| `add_sound`, manim-voiceover | `playSound`, `StarterScene.say()` with the system voice, or `narrate()` with recorded clips | `timing-and-beats.md` |
| rate functions | `setLambda(t -> ...)`, `UsefulLambdas` | `motion-design.md` |

## Recipes for the rest

**Indicate** (swell and tint, then back). The scale goes first, and the tint is layered on it (see `animation.md`, "Two animations on the same object"):

```java
JMColor y = JMColor.parse("#E0A800");
playAnimation(AnimationGroup.make(
        Commands.scale(QUICK, 1.2, obj).setLambda(UsefulLambdas.backAndForth()),
        Commands.setColor(QUICK, y, y, obj).setUseObjectState(false).setLambda(UsefulLambdas.backAndForth())));
```

**Flash.** Build short rays round the point into a `MultiShapeObject`, without adding them to the stage, then play `ContourHighlight.make(QUICK, rays).setColor(...).setThickness(5)`.

**Wiggle.** A rotation whose curve swings and returns to 0:

```java
playAnimation(Commands.rotate(STANDARD, 0.12, obj).setLambda(t -> Math.sin(6 * Math.PI * t) * Math.sin(Math.PI * t)));
```

**BarChart.** Draw each bar at full height, flatten it onto its baseline with `bar.scale(foot, 1, 0.001)`, then grow it back with `Commands.scale(STANDARD, foot, 1, 1000, 1, bar)`. `foot` is the middle of the bar's bottom edge. Stagger with `addDelayEffect`. To put a number on each bar, use a `{#0}` counter (`dynamic.md`).

**Graph (network).** Make each node a group: a circle plus its label with `LayoutType.CENTER`. Arrange them with `CircularLayout.make(center, radius)`. Join them with `Connector.make(a, b)`. Add the edges before the nodes so the nodes draw on top. Connectors follow the nodes through any later move or re-layout.

**Table / MathTable.** See "Grids and tables" in `layout.md`.

## Real gaps

- **3D**, as above.
- **Word-level sync with the narration** (manim-voiceover bookmarks). Split the narration into one beat per visual instead (`timing-and-beats.md`).
- **Rich text inside one line** (`MarkupText`). Put several `TextMathObject`s in a row with `LayoutType.RIGHT`, or use LaTeX `\textbf`/`\textcolor`.
- **Syntax-highlighted code.** Colour tokens by hand: one `TextMathObject` per token in a monospace font.

