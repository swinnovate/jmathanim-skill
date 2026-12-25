# Animation

Every `play.*` call **blocks**: the video advances by the animation's runtime, then the next line runs. Runtimes are in seconds; use `QUICK` 1, `STANDARD` 2 and `LONG` 3 so pacing stays consistent.

## The calls you'll use most

| goal | call |
|---|---|
| draw it in (preferred entrance) | `play.showCreation(STANDARD, obj)` |
| fade in / out | `play.fadeIn(QUICK, obj)`, `play.fadeOut(QUICK, obj)` |
| grow from nothing / shrink away | `Commands.growIn(QUICK, obj)`, `Commands.shrinkOut(QUICK, obj)`; `growIn(QUICK, angle, obj)` spins in |
| slide in from / out to an edge | `Commands.moveIn(QUICK, ScreenAnchor.LEFT, obj)`; `moveOut(...)` also removes it |
| un-draw | `ShowCreation.make(QUICK, obj).setReversed(true)`; removes it at the end |
| move to a place / by an amount | `play.moveTo(STANDARD, Vec.to(x, y), obj)`, `play.shift(STANDARD, dx, dy, obj)` |
| follow a path | `MoveAlongPath.make(LONG, path, obj, AnchorType.CENTER, RotationType.SMART, true)`: draw `obj` pointing along +x; `SMART` turns it with the path without flipping it upside down; `true` = constant speed, except along a `FunctionGraph` (`known-bugs.md`) |
| recolour | `Commands.setColor(QUICK, drawColor, fillColor, obj)`; `null` leaves one unchanged; colours as `JMColor.parse("#F2C94C")`. It resets the layer to 0: call `setLayer` again after it |
| morph A into B | `play.transform(STANDARD, a, b)`; as an Animation for `play.run` or a group, `Transform.make(STANDARD, a, b)` (there is no `Commands.transform`). Any two segments, and any two shapes of the same form, count as "similar", so the morph turns and scales each one along its own arc. Pieces that share corners (a box's edges, a mesh) then come apart mid-morph: add `.setTransformMethod(Transform.TransformMethod.INTERPOLATE_SIMPLE_SHAPES_BY_POINT)` so every point moves in a straight line |
| scale / rotate | `Commands.scale(STANDARD, factor, obj)`, `Commands.rotate(STANDARD, angle, obj)`. A group turns rigidly about its bounding-box centre; to turn about a chosen point, `Commands.rotate(STANDARD, Vec.to(x, y), angle, obj)` |
| appear / vanish instantly | `add(obj)`, `remove(obj)` |
| hold still | `waitSeconds(1)` |

`play.*` covers the common cases. `Commands.*(...)` **returns** an `Animation` instead of playing it; run it with `playAnimation(anim)` or `play.run(anim, ...)`. Not everything is in `Commands`: the returning form of showCreation is `ShowCreation.make(t, obj)`, and there is no `Commands.showCreation`.

## Several things at once

```java
play.run(Commands.shift(STANDARD, -0.6, 0, a),
         ShowCreation.make(STANDARD, b));
```

`play.run(a, b, ...)` plays its animations **in parallel** and advances by the longest runtime. `AnimationGroup.make(a, b, ...)` bundles them into one `Animation`. Calls on separate lines play one after another.

## Two animations on the same object

Each animation restores the object's starting state on every frame, then applies its own change. Two on one object in one group overwrite each other, and only the last one shows. Fading in while sliding up, written naively, slides in at full opacity:

```java
card.shift(0, -0.15);                                   // start a little low
add(card);                                              // or the shift logs "not in the scene"
play.run(Commands.shift(STANDARD, 0, 0.15, card),       // the mover first
         Commands.fadeIn(STANDARD, card).setUseObjectState(false));   // the rest layered on top
```

Put the animation that moves or reshapes first. Mark every other one on the same object `setUseObjectState(false)`. **Only on the same object:** a flagged `fadeIn` of a different object, played beside an animation of something else, leaves that object invisible for good, and nothing is logged.

**Moving into a slot while resizing a group:** don't pair `moveTo` with a flagged `scale`. In the probe, a group sent to (1.20, −0.60) at half size landed at (0.00, −0.05). Use one `scale` about the single point that stays put. It moves and resizes at once:

```java
Vec c = group.getCenter();                               // where it is now
double s = 0.5;                                          // the new size (not 1)
Vec pivot = Vec.to((slot.getX() - s * c.getX()) / (1 - s), (slot.getY() - s * c.getY()) / (1 - s));
play.run(Commands.scale(STANDARD, pivot, s, s, 1, group));   // ends centred on slot, at half size
```

## Grow a bar from one edge

Timelines, progress bars and Gantt rows grow from their left edge. `growIn(t, 0, OrientationType.HORIZONTAL, bar)` grows from the centre, and morphing a thin sliver into the bar glitches (`known-bugs.md`). Instead, squash the bar onto its edge and scale it back about that edge:

```java
Rect r = bar.getBoundingBox();
Vec left = Vec.to(r.xmin, (r.ymin + r.ymax) / 2);       // middle of the left edge
bar.scale(left, 0.01, 1);                               // squash it onto that edge
add(bar);
play.run(Commands.scale(STANDARD, left, 100, 1, 1, bar));   // scale x by 100 about that edge
```

`Commands.scale(t, point, sx, sy, sz, obj)` scales about `point`, which stays fixed. For a bar growing upwards, use the middle of the bottom edge and scale y.

**A label that rides the bar's end**, such as a value or a counter, re-stacks itself every frame from an updater (`dynamic.md`):

```java
value.registerUpdater(AlwaysUpdater.make(m -> {
    m.stack().withGaps(0.05).withDestinyAnchor(AnchorType.RIGHT).toObject(bar);
    return true;
}));
add(bar, value);                                         // then play the scale as above
```

**On and off stage:** `fadeIn` and `growIn` add an object that isn't on stage yet, so they need no `add()`. A `shift` does: on an object not yet added it logs "not in the scene". `fadeOut` removes the object from the scene when it ends, as `moveOut` does.

## Effects on a move

Any shift, moveTo, transform, stack or layout animation can hop, spin or pulse on the way:

```java
playAnimation(Commands.shift(STANDARD, 1.2, 0, card).addJumpEffect(0.4).addRotationEffect(1));
```

- `addJumpEffect(height)` hops along an arc (`addJumpEffect(JumpType.BOUNCE1, h)` and others vary the shape). `addRotationEffect(turns)` spins whole turns. `addScaleEffect(s)` swells to `s` mid-way and back.
- Add effects **before** `setLambda`. `setLambda` returns a plain `Animation`, so effects can't be chained after it.
- They do nothing on fades, growIn and showCreation.

## Staggered reveals and sequences

```java
playAnimation(ShowCreation.make(STANDARD, group).addDelayEffect(0.6));                    // members start one after another
playAnimation(Concatenate.make(WaitAnimation.make(QUICK), Commands.growIn(QUICK, dot)));  // wait, then pop
```

- `addDelayEffect(p)`: p (0 to under 1) is the share of the runtime spent spreading the starts. The whole animation still ends on time. It exists only on `AnimationGroup`, showCreation, shift and `moveTo`, and LaTeX transforms. `fadeIn`, `growIn`, `scale`, `rotate` and `setColor` don't have it: put one per object in `AnimationGroup.make(...)` and call it on the group.
- `Concatenate` plays its parts in order, and its runtime is their sum. Put one inside `play.run` to start something part-way through another.

## Morphing: what is on stage afterwards

After `play.transform(t, a, b)`, **`a` is removed and `b` is on stage**, exactly where `b` was placed. So position `b` first and animate `b` afterwards. To keep the original, transform a `copy()`.

**During the morph, neither `a` nor `b` is drawn:** a moving copy is, and `a` stays hidden and still. So an updater that keeps a label beside `a` (or `b`) holds it still while the shape visibly moves. Keep the `Transform` (`Transform.make(...)`, not `play.transform`) and follow its copy, which `getIntermediateObject()` returns once the morph has started (null before):

```java
Transform morph = Transform.make(LONG, a, b);
label.registerUpdater(AlwaysUpdater.make(m -> {
    MathObject<?> drawn = morph.getIntermediateObject();   // the moving copy, while the morph runs
    m.stack().withGaps(0.1).withDestinyAnchor(AnchorType.LOWER).toObject(drawn != null ? drawn : a);
    return true;
}));
play.run(morph);
```

After the morph, point the updater at `b`.

**Rectangle to rectangle bulges mid-morph, more the bigger the change.** Height reached mid-morph, as a multiple of the shapes' own, when the target is wider:

| target is | 1.5× wider | 2× | 3× | 4× | 8× | a sliver grown to a bar |
|---|---|---|---|---|---|---|
| tallest mid-morph | 1.04× | 1.12× | 1.33× | 1.56× | 2.5× | about 25× |

Up to about twice the width it reads as a clean morph. Beyond that, grow from an edge (above), or fade one out while the other fades in.

**Never fade out a replaced source.** `fadeOut(a)` puts `a` back on stage for the length of the fade, so the old object flashes up where it was. This bites in a section's clear-out list, which was built before the transform. Fade `b` instead, or fade only what is still on stage:

```java
MathObject<?>[] onStage = stage.stream().filter(getMathObjects()::contains).toArray(MathObject<?>[]::new);
play.run(Commands.fadeOut(QUICK, onStage));
```

The same happens to an object taken off with `remove()`. Probe: `examples/MoreKnownBugs.java`.

## Rearranging a group

`Commands.setLayout(t, layout, group)` animates into a new layout, but it keeps the first member fixed, so the result is usually off-centre. To land it where you want, lay out a copy and move each member to its twin:

```java
MathObjectGroup goal = tiles.copy();
goal.setLayout(BoxLayout.make(3, 0.1, 0.1));
goal.center();                                          // or stack/align it anywhere
AnimationGroup regroup = AnimationGroup.make();
for (int i = 0; i < tiles.size(); i++) regroup.add(Commands.moveTo(STANDARD, goal.get(i).getCenter(), tiles.get(i)));
playAnimation(regroup.addDelayEffect(0.3));
```

Connectors attached to the members follow them.

## Groups and exits

- Pass a `MathObjectGroup` instead of listing members: `play.fadeIn(QUICK, group)`.
- `play.rotate` on several separate objects spins each around its own centre. Group them to rotate rigidly.
- End a section by fading out what you showed, then `remove(group)` if you'll rebuild it. `getMathObjects()` lists everything on stage. A group is never on that list: `add`, `fadeIn` and `showCreation` put its **members** there, so `getMathObjects().contains(group)` is false. `remove(group)` still removes the members.

## Don't

- **Don't compute a shift from bounding boxes** to reach a spot. Use `moveTo`, or `stack()` the object into place and fade it in there.
- **Don't run a long chain of tiny QUICK animations.** One staggered animation reads better.
- **Don't let the visuals outrun the narration.** End every beat with `endBeat()` (see `timing-and-beats.md`).

Equations that rearrange themselves are in `text.md`; values, counters and things that follow other things are in `dynamic.md`.

Examples: `examples/AnimationBasics.java`, `examples/MoreAnimation.java`.
