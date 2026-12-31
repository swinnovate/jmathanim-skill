---
name: jmathanim
description: "Write, fix and review JMathAnim (Java) animation scenes. Use when code imports com.jmathanim, extends Scene2D, or the user wants an animated video rendered with JMathAnim in Java: explainers, math and diagram videos, data stories, marketing clips, vertical shorts. Covers layout, text, narration with the system voice or recorded clips, timing, motion design, charts, live counters, and the library's silent-failure bugs in 1.5.1. Not for Python Manim."
license: Apache-2.0. See NOTICE in this folder.
---

# JMathAnim

JMathAnim renders 2D animations to MP4 from Java code (`Scene2D`, `play.*`). This skill targets **1.5.1**. Every rule here was checked by rendering. `examples/` holds six complete scenes, one page each, as working code to start from: `Hello` (the smallest scene), `FirstLineSay` (one narrated beat), `BeatTiming` (beats and narration timing), `LayoutBasics` (placing things relative to each other and the safe area), `AnimationBasics` and `Charts`.

## Before writing a scene

1. Read the rule files for what the scene uses (table below). Always read `rules/known-bugs.md`.
2. Extend `StarterScene`. `starter/StarterScene.md`, `starter/LayoutAudit.md`, `starter/BurnedCaptions.md` and `starter/Voice.md` hold the code for the project's `StarterScene.java`, `LayoutAudit.java`, `BurnedCaptions.java` and `Voice.java`, and for a new project `starter/maven-pom.md` holds its `pom.xml`. Write each out exactly as its page says, as `rules/setup.md` describes. Call `configure(dark)` in `setupSketch()`, and start the scene with `render(new X())`.
3. Plan in beats: one idea per beat, each with its own narration line. Write the whole script first and check its length (`rules/timing-and-beats.md`). **Write it as an explanation, not a list of claims:** open with the question the video answers, explain each term before using it, give the reason for every step, and narrate in complete sentences (`rules/motion-design.md`, "Writing the explanation"). Read the rest of `rules/motion-design.md` for what makes a beat watchable.

**Preserve the user's edits.** If a scene file changed since you last read it, assume the change is intentional: re-read it and build on it. Never overwrite it with your earlier version. Ask if a change looks like a mistake.

## The ten rules that matter most

1. **One focal point per beat, revealed in narration order.** Nothing appears before it is mentioned. Dim or remove what is no longer discussed.
2. **Keep content inside the safe area**: x within ±1.96, y between −0.97 and 1.075. The view is 4 × 2.25. For a 9:16 short, `safeArea()` gives the limits that clear the platform's buttons, and text needs about 2.5× the size (`rules/coordinates-and-safe-area.md`). Run with `-Daudit=true` to list violations, overlapping text, and text that is covered or hard to read.
3. **Position relative to things**: `stack().toObject()`, `align()`, groups with `setLayout()`. Never place by typed coordinates, except where the position *is* the data or the geometry. Headings and the closing card are always centred on screen, with each line of a wrapped heading centred too (`rules/layout.md`).
4. **Plain text is `TextMathObject` with a real font** (`"Arial"`); LaTeX only for math. Body height 0.058, never below 0.050. Predict widths, and wrap rather than shrink.
5. **Start each beat with `say("...")`, end it with `endBeat()`.** Never hand-sum runtimes; they round down per frame. Every `say()` also writes a caption; when the written form differs from the spoken one, use `say(spoken, caption)` (`rules/timing-and-beats.md`). A video with no narration starts each beat with `beat(seconds)` instead.
6. **To show things together, put them in one `play.run(...)`.** Separate calls run one after another. Two animations on the *same* object need the order and `setUseObjectState(false)` from `rules/animation.md`.
7. **`setArrowThickness(5)` on every arrow and connector, 10 on 9:16.** The default head is huge.
8. **Rounded boxes come from `roundedRectangle()`**, never `OvalBox.make`.
9. **Images enter with `fadeIn`**, never `showCreation`; it silently adds nothing.
10. **Read the render log for `ERROR`.** Several failures don't crash: they just leave something out.

## Rule files

| topic | file |
|---|---|
| Maven, imports (which package each class is in), scene class, render flags and sizes, iterating, reviewing a render | `rules/setup.md` |
| coordinates, view size, safe area | `rules/coordinates-and-safe-area.md` |
| text, LaTeX, sizes, width estimate, wrapping, crossing out, rearranging equations | `rules/text.md` |
| shapes, colours, setXxx API, fills, gradients, custom paths, icons, layers, shadows | `rules/shapes-and-styling.md` |
| stack, align, anchors, groups, tables | `rules/layout.md` |
| play.*, Commands, parallel, same-object animations, effects, paths, sequences, morph | `rules/animation.md` |
| counters, values that drive objects, updaters, trails, continuous motion | `rules/dynamic.md` |
| narration (system voices, recorded clips), beats, script length, pacing, sound effects | `rules/timing-and-beats.md` |
| design rules, easing, focus, annotations and emphasis, blur, camera, scene transitions | `rules/motion-design.md` |
| arrows, connectors, elbows, braces, labels and marks on shapes | `rules/arrows-and-connectors.md` |
| axes, function graphs, data plots, parametric curves, contours, timelines and Gantt rows | `rules/charts.md` |
| bitmaps, SVG | `rules/images-and-svg.md` |
| Manim names and how to get each effect here | `rules/coming-from-manim.md` |
| silent failures and workarounds | `rules/known-bugs.md` |

## After writing a scene

1. Compile with `-Xlint:deprecation,rawtypes` (not `mvn -q`) and fix every warning.
2. Render a preview: `-Dpreview=true -Daudit=true -Dtts=off`. It is silent and fast. Fix every `AUDIT` and `ERROR` line.
3. Look at a contact sheet of frames (command in `rules/setup.md`). Check for overlaps, clipped text and anything missing. The audit looks only at the still moment at each `endBeat()`, so for swaps, hops, morphs and objects on paths, also take frames during the motion. Check that pieces meant to stay joined (a box's edges) stay joined, and that labels move with what they label.
4. Render with the voice (`-Dtts=say` on macOS, `-Dtts=windows` on Windows, or the user's own clips through `narrate()`, as `rules/timing-and-beats.md` shows), and at full size (`-Dsize=1080` or `720`), only when the preview is right. A video with no narration renders with `-Dsize=1080 -Dtts=off`; skip the volume check in step 5.
5. Check the final render. The log must end with `Movie created at ...` and contain no `ERROR`. Then check the voice is really there: `ffmpeg -i video.mp4 -af volumedetect -vn -f null -` must report a `max_volume` well above −60 dB. Don't just check that an audio stream exists. JMathAnim writes one even when it is silent (about −91 dB).
