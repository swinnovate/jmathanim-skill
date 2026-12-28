# Setup: project, scene class, config

Applies to JMathAnim **1.5.1** (`com.github.davidgutierrezrubio:jmathanim-core`). It runs on Java 17 or newer.

The official manual has moved to Codeberg (davidgutierrezrubio.codeberg.page/jmathanim). Most of its examples are written in the library's Groovy scripting language, not Java: `shape(type: ...)`, `play { }`, and the short setter names will not compile in a Java scene. Use this skill's Java forms.

## Maven

```xml
<dependency>
    <groupId>com.github.davidgutierrezrubio</groupId>
    <artifactId>jmathanim-core</artifactId>
    <version>1.5.1</version>
</dependency>
<dependency>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-graphics</artifactId>
    <version>21.0.5</version>
</dependency>
<dependency>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-swing</artifactId>
    <version>21.0.5</version>
</dependency>
```

Add `<compilerArgs><arg>-Xlint:deprecation,rawtypes</arg></compilerArgs>` to `maven-compiler-plugin`. It names every deprecated setter and every bare `MathObject` with its file and line (see `shapes-and-styling.md`).

**New project:** the starter is five pages in `starter/`, each holding one file's code: `maven-pom.md` is the project's `pom.xml` (all of the above, ready to use), and `StarterScene.md`, `LayoutAudit.md`, `BurnedCaptions.md` and `Voice.md` are `src/main/java/starter/StarterScene.java`, `LayoutAudit.java`, `BurnedCaptions.java` and `Voice.java` (package `starter`). The four Java files go together: `StarterScene` needs the other three. Write each code block out programmatically, never by retyping it, and check the line count and SHA-256 its page gives. Put your scenes beside them in their own package. Then:

```bash
mvn compile exec:java -Dexec.mainClass=video.MyScene -Dpreview=true -Dtts=off
```

The scenes in `examples/` are in package `examples` and extend the starter. To run one in your project, save its code block as a `.java` file beside your scenes and change its `package` line.

## Imports

Every class this skill names, by package. All packages start with `com.jmathanim.`, so `Transform` is `import com.jmathanim.animations.transform.Transform;`.

| package | classes |
|---|---|
| `animations` | Animation, AnimationGroup, Commands, Concatenate, ContourHighlight, MoveAlongPath, ScalarAnimation, WaitAnimation |
| `animations.showcreation` | ShowCreation |
| `animations.transform` | Transform |
| `animations.mathtransform` | CrossOutMathElements |
| `basic` | Rect, Vec |
| `cameras` | Camera |
| `core` | Scene2D, JMathAnimConfig |
| `enums` | AlignType, AnchorType, ArrowType, BoxDirection, ConnectionType, DashStyle, DelimiterType, JumpType, LayoutType, OrientationType, RotationType, ScreenAnchor, TickType |
| `mathobjects` | MathObject, JMImage, Parametric |
| `mathobjects.axes` | Axes, AxisScale, CartesianGrid, PolarGrid, TickAxes |
| `mathobjects.compound` | MathObjectGroup, MultiShapeObject |
| `mathobjects.constructible` | OvalBox |
| `mathobjects.delimiters` | Arrow, Connector, Delimiter, SteppedConnector |
| `mathobjects.points` | Coordinates, Point |
| `mathobjects.polyhedrons` | Cube, Dodecahedron |
| `mathobjects.shapes` | ContourPlot, FunctionGraph, JMPathPoint, ParametricCurve, Shape, VectorFieldPlot |
| `mathobjects.text` | JMNumber, LatexMathObject, TextMathObject |
| `mathobjects.tippable` | LabelTip, TippableObject |
| `mathobjects.updaters` | AlwaysUpdater |
| `mathobjects.updateableobjects` | Trail |
| `styling` | ColorScale, JMColor, JMLinearGradient, JMRadialGradient, Stylable |
| `utils` | Scalar, UsefulLambdas |
| `utils.layouts` | BoxLayout, CircularLayout |
| `utils.svg` | SVGImport |

## The scene class

```java
public class Hello extends StarterScene {
    @Override
    public void setupSketch() {          // config only, nothing is drawn yet
        configure(false);                // false = light theme, true = dark
    }

    @Override
    public void runSketch() throws Exception {   // everything that appears in the video
        ...
    }

    public static void main(String[] args) { render(new Hello()); }
}
```

**Start scenes with `render(new X())`, not `new X().execute()`.** If `runSketch()` throws, `execute()` leaves the JVM hanging forever with no message, because the renderer's threads keep it alive. `render()` prints the error and exits.

Example: `examples/Hello.md`, the smallest scene. It extends `Scene2D` directly, so it also shows the plain library without the starter, and it loads its own config file from `resources/config/`.

Inside `runSketch()` you have `play`, `add`/`remove`, `waitSeconds`, `camera`, `config`, `getMathView()` and `getFrameCount()`.

## Rendering

```bash
mvn compile exec:java -Dexec.mainClass=demo.Hello -Dpreview=true -Daudit=true
```

| flag | effect |
|---|---|
| `-Dpreview=true` or `-Dsize=360` | 640×360 at 15 fps, fast |
| `-Dsize=720` | 1280×720 at 30 fps |
| `-Dsize=1080` (default) | 1920×1080 at 60 fps, about 4× slower than 360 |
| `-Dfps=30` | overrides the frame rate of any size, in scenes that call `configure()`; 1080 at 30 fps renders in about half the time of 60 |
| `-Dvertical=true` | swaps width and height, for 9:16 shorts; then use `safeArea()` and the `V_` text sizes (`coordinates-and-safe-area.md`) |
| `-Daudit=true` | at every `endBeat()`, prints an `AUDIT` line for anything outside the safe area, text overlapping text, text covered by a shape or low in contrast, a filled box hidden inside another, and an empty stage while the narrator is still talking |
| `-Dtiming=true` | at every `endBeat()`, prints a `TIMING` line: the clip's length against the animations, and any overrun (`timing-and-beats.md`) |
| `-Dtts=kokoro` / `say` / `windows` / `off`, or a command | the voice for `say()`; `-Dtts.voice` and `-Dtts.rate` pick the voice and speed. A command adds any other voice, such as a cloud one (see `timing-and-beats.md`) |
| `-Dcaptions=burn` | after rendering, draws the captions into a copy, `media/<ClassName>_<height>_captioned.mp4`, and raises the bottom of the safe area so content stays clear of them (`timing-and-beats.md`) |

- The video goes to `media/<ClassName>_<height>.mp4`, relative to the working directory.
- **Don't use `mvn -q` when compiling to check warnings.** It hides them.
- **Read the log for `ERROR`.** Several failures don't stop the render; they just leave something out (see `known-bugs.md`).
- On Windows, close the mp4 in your player before re-rendering. A locked file makes the encoder fail with `No video output stream`.

## Working on one section

To skip the early sections while you work on a late one:

```java
disableAnimations();       // everything from here jumps to its end state; no frames are written
section1();
section2();
enableAnimations();
section3();                // only this part is rendered
```

The objects the skipped sections leave on stage are still there. `StarterScene` also keeps their narration silent; the plain library would play it all at the start.

For a long lesson, put the skip point behind a property, so previewing section 7 needs no code change:

```java
int from = Integer.getInteger("from", 1);   // -Dfrom=7
for (int i = 1; i <= SECTIONS; i++) {
    if (i == from) enableAnimations(); else if (i == 1) disableAnimations();
    section(i);
}
```

A diagram that returns in several sections (a state machine, a frame layout) is built once, as a field. To clear a section but keep it, remove everything else. The stage holds the diagram's **members**, not its group (`animation.md`), so compare against them:

```java
java.util.Set<MathObject<?>> keep = new java.util.HashSet<>(diagram.getObjects());
MathObject<?>[] gone = getMathObjects().stream().filter(m -> !keep.contains(m)).toArray(MathObject<?>[]::new);
play.fadeOut(QUICK, gone);
```

## Review a render quickly

One contact sheet of 12 frames shows overlaps and clipping faster than watching the video:

```bash
ffmpeg -i media/Hello_360.mp4 -vf "fps=12/DURATION,scale=480:-1,tile=4x3" -frames:v 1 sheet.png
```

Replace `DURATION` with the video length in seconds. With 12 frames, a video over about 40 s has gaps long enough to hide a bug, such as an object that never appears. For longer videos, take one frame every 3 s instead. Scaling by height keeps 9:16 tiles small too, and one sheet covers 150 s:

```bash
ffmpeg -i media/Long_360.mp4 -vf "fps=1/3,scale=-1:180,tile=10x5" -frames:v 1 sheet.png
```

For the last frame only: `ffmpeg -sseof -0.3 -i media/Hello_360.mp4 -frames:v 1 last.png`.

## Config files

`configure()` sets the theme and the size in code. To use your own settings, call `config` setters after it:
- `config.setBackgroundColor("#FFFFFF")`
- `config.setMediaWidth(w)`, `setMediaHeight(h)`, `setFPS(f)`

Or parse an XML file with `config.parseFile("mine.xml")`. The built-in presets are `#light.xml`, `#dark.xml`, `#solarized_light.xml`, `#solarized_dark.xml`, `#chalkboard.xml` and `#blueprint.xml`.

Your own files are read from `resources/config/` **under the working directory**, not from the classpath. A missing file logs `Error loading config file` and the scene runs with the defaults.

**Keep the aspect ratio fixed within a project.** The view is always 4 units wide, so a different ratio changes its height, and everything placed against the top or bottom moves.
