# Motion design

You are making a **video, not a slide**. The viewer can't pause to read, and the narration sets the pace. Mechanics (layout, timing) get things on screen correctly; this file is about making them *watchable*.

## Design rules

1. **One focal point per beat.** Before animating, decide what the viewer should look at during this sentence, and build the frame around that one thing.
2. **Reveal in the order of the narration.** Nothing appears before it is mentioned. A diagram with every part visible from the start makes the viewer read ahead and stop listening.
3. **Remove what's no longer discussed.** Fade it out, dim it, or move it aside. Clutter accumulates silently across beats. Clear it at the start of the beat that no longer needs it: `remove()` it instantly, or fade it while the new content comes in. A slow fade under the new narration reads as lag. Never fade *everything* out at the end of a beat: `endBeat()` waits out the rest of the clip, so the narrator keeps talking over a blank screen, often for seconds. `-Daudit=true` reports it.
4. **No redundant elements.** Don't caption what the narrator is saying word for word, and don't add decoration that carries no meaning.
5. **Colour means something.** Pick 2–3 accent colours and keep each tied to one concept for the whole video (e.g. blue = input, orange = prediction). Use grey for "not now".
6. **Big and few beats small and many.** Body text at 0.058 is the floor (see `text.md`). If a beat needs smaller text, it has too much on screen.
7. **Motion has a job.** Every movement should explain something: where data goes, what changes, what's being compared. Don't bounce or spin for decoration.

## Easing: how motion accelerates

Every animation maps time (0→1) to progress (0→1) through a curve, its *lambda*. The defaults differ by type (verified):

| animation | default curve | feel |
|---|---|---|
| moves: `shift`, `moveTo`, transforms | `UsefulLambdas.smooth()`: slow, fast, slow | natural; keep it |
| `fadeIn` / `fadeOut` | linear | fine for opacity |

For **entrances**, an ease-out curve makes things *arrive*: a fast start that settles gently. It's the most useful custom curve:

```java
DoubleUnaryOperator EASE_OUT = t -> 1 - Math.pow(1 - t, 3);
card.shift(0, -0.15);                                                    // after placing it: start 0.15 lower
add(card);
play.run(Commands.shift(STANDARD, 0, 0.15, card).setLambda(EASE_OUT),   // glide up into place
         Commands.fadeIn(STANDARD, card).setUseObjectState(false));     // and fade in at the same time
```

The order and `setUseObjectState(false)` matter. Without them the fade is silently lost (see `animation.md`).

**Read positions before the entrance shift.** After `card.shift(0, -0.15)`, `card.getCenter()` is 0.15 below where the card will land. So anything aimed at the card in the same `play.run`, such as a highlight ring moving to it, must use a position read before the shift.

- **Exits** feel right with ease-in, `t -> t * t * t`: they start slowly and leave quickly.
- `UsefulLambdas.bounce1()` / `bounce2()` overshoot and settle. Use them sparingly, for something landing playfully.
- `UsefulLambdas.backAndForth()` goes there and back within one animation, for a nudge.
- Any `t -> f(t)` with f(0)=0 and f(1)=1 works.

## Focus: dim the rest

The cheapest way to direct attention is to grey out everything else, then restore it. `Commands.setColor` resets each object's layer to 0, so re-apply `setLayer` to anything that was on another layer (`shapes-and-styling.md`):

```java
playAnimation(Commands.setColor(QUICK, JMColor.parse("#BBBBBB"), JMColor.parse("#BBBBBB"), others));
// ... talk about the focused item ...
playAnimation(Commands.setColor(QUICK, JMColor.parse(INK), JMColor.parse(INK), others));
```

## Annotations: underline, marker, ring, box

These are built from plain shapes measured from the target's bounding box (see `examples/MotionDesign.java`):

| annotation | build | reveal |
|---|---|---|
| underline | `Shape.segment` from `(xmin, ymin − 0.015)` to `(xmax, ymin − 0.015)` | `showCreation`: draws left to right |
| marker highlight | `Shape.rectangle(box.addGap(0.02, 0.005))` with an opaque pale fill (e.g. `#FFE38A`), **`setLayer(-1)`** so it sits behind the text | `Commands.growIn(QUICK, 0, OrientationType.HORIZONTAL, marker)`: grows out sideways |
| ring around a word | `Shape.circle().scale(w × 0.62, h × 1.6)`, then `setCenter(word.getCenter())` | `showCreation`: traced around |
| box around a group | `Shape.rectangle(group.getBoundingBox().addGap(0.08, 0.06))`, `setFillAlpha(0)` | `showCreation` |
| cross out | `CrossOutMathElements` (see `text.md`) | its own animation |
| quick pulse | `Commands.highlight(QUICK, obj)`, which grows to 150% and back; `highlight(QUICK, 1.15, obj)` is subtler | itself |
| glow running round an outline | `Commands.contourHighlight(STANDARD, shape).setColor(...).setThickness(6)` (default red, 10). Plain text has no outline, so use `ContourHighlight.makeBBox(STANDARD, 0.04, text)` | itself |
| twist-and-grow pulse | `Commands.twistAndScale(STANDARD, obj)` | itself |
| swell and tint, wiggle, flash | recipes in `coming-from-manim.md` | itself |

Build annotations **after** the target's final position is set. They snapshot the bounding box. Remove them when the point is made.

## Depth: blur the background

`obj.getRendererEffects().setGaussianBlurRadius(20)` softens an object, as if it were out of focus. Use it to push a background back behind the subject, or to keep a "before" picture on screen without competing. `setGaussianBlurRadius(0)` sharpens it again.

## Camera: zoom into a detail

```java
Rect home = getMathView().copy();                                       // remember the full view
play.zoomToRect(STANDARD, detail.getBoundingBox().addGap(0.4, 0.25));  // zoom in
waitSeconds(1);
play.zoomToRect(STANDARD, home);                                        // back out
```

- Zooming makes small things readable without rebuilding the layout.
- Objects at the edge get cropped mid-move; that's expected.
- Don't place new content while zoomed in. Text sizes and margins assume the normal zoom. A camera that is only moved, not zoomed, is fine (see `charts.md`).
- `play.cameraShift(STANDARD, dx, dy)` pans.
- To keep something put while the camera moves (a corner tag, a logo, a title), give it the fixed camera: `tag.setCamera(fixedCamera)`.

## Scene transitions

JMathAnim has no transition library, but the two you need are one line each:

```java
// Crossfade: old and new scenes overlap
play.run(Commands.fadeOut(STANDARD, sceneA), Commands.fadeIn(STANDARD, sceneB));
remove(sceneA);

// Slide: build the next scene one screen width (4 units) to the right, move both together
sceneC.shift(4, 0);
play.run(Commands.shift(STANDARD, -4, 0, sceneB), Commands.shift(STANDARD, -4, 0, sceneC));
remove(sceneB);
```

**Swapping a heading in the same spot:** don't crossfade. Both words show on top of each other for part of a second. Fade the old one out, then the new one in:

```java
playAnimation(Concatenate.make(Commands.fadeOut(QUICK / 2, oldHeading), Commands.fadeIn(QUICK / 2, newHeading)));
```

Use half runtimes, 1 s in all. At full `QUICK` each, the swap costs 2 s at the start of every section, which pushes beats past their clips in a narrated video.

- **Use a crossfade** between topics and a **slide** for "next step" in a sequence.
- **Keep scenes in one `MathObjectGroup`** (title + body + annotations). Then a transition moves the whole scene and nothing is left behind.
- **Pick one transition style** for the video and stick with it.
- **Don't transition inside a topic.** Evolve the scene instead: move, recolour, morph.

Example: `examples/MotionDesign.java`. It prints the default-easing check.
