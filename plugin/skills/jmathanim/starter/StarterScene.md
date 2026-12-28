# StarterScene.java

The base class every scene extends: sizes and themes, the safe area, beats and narration, captions, the layout audit, and workarounds for library bugs. It needs `LayoutAudit.java` and `BurnedCaptions.java` beside it, from the pages of the same names.

Write the code block below to `src/main/java/starter/StarterScene.java` in the user's project, exactly as it is. Copy it out programmatically, taking every line between the opening and closing fence, rather than retyping it: a dropped or changed line breaks every scene. The file must come out as 474 lines with SHA-256 `fdcb19537d91fd435967d08be78ca651d23dcbe2c0c791414f2944421886846c`; if it doesn't, copy it again.

```java
package starter;

import com.jmathanim.animations.Commands;
import com.jmathanim.animations.mathtransform.MathAddStyle;
import com.jmathanim.animations.mathtransform.MathRemoveStyle;
import com.jmathanim.animations.mathtransform.TransformMathExpression;
import com.jmathanim.animations.showcreation.ShowCreationRegistry;
import com.jmathanim.basic.Rect;
import com.jmathanim.basic.Vec;
import com.jmathanim.core.Scene2D;
import com.jmathanim.mathobjects.MathObject;
import com.jmathanim.mathobjects.axes.Axes;
import com.jmathanim.mathobjects.shapes.FunctionGraph;
import com.jmathanim.mathobjects.shapes.JMPath;
import com.jmathanim.mathobjects.shapes.JMPathPoint;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.AbstractLatexMathObject;
import com.jmathanim.mathobjects.text.TextMathObject;
import com.jmathanim.utils.latex.LatexToken;
import java.io.File;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * A thin base class for JMathAnim 1.5.1 scenes. Copy it into your project and extend it
 * instead of {@code Scene2D}. Everything here is optional; each member exists because the
 * plain library gets that thing wrong or makes it tedious. See rules/*.md for the reasons.
 */
public abstract class StarterScene extends Scene2D {

    // ── Runtimes ─────────────────────────────────────────────────────────────
    /** Labels, small objects. */
    protected static final double QUICK = 1.0;
    /** Shapes, groups, bullet lines. */
    protected static final double STANDARD = 2.0;
    /** Titles, big diagrams, multi-path SVG. */
    protected static final double LONG = 3.0;

    // ── Text ────────────────────────────────────────────────────────────────
    /** A concrete font. Logical names like "SansSerif" change width at the end of a reveal. */
    protected static final String FONT = "Arial";
    /** Text heights in math units (the view is 4 wide by 2.25 tall). */
    protected static final double TITLE = 0.092, BODY = 0.058, SMALL = 0.050;
    /** The same roles on a 9:16 view (-Dvertical=true), watched on a phone: about 2.5 times larger. */
    protected static final double V_TITLE = 0.23, V_BODY = 0.145, V_SMALL = 0.125;

    // ── Safe area: keep readable content inside it ─────────────────────────
    /** The 16:9 safe area. On any view, {@link #safeArea()} gives the live one. */
    protected static final double SAFE_LEFT = -1.96, SAFE_RIGHT = 1.96, SAFE_TOP = 1.075, SAFE_BOTTOM = -0.97;

    /**
     * The safe area of the current view, to stack and align against. On 16:9 it is SAFE_LEFT..SAFE_RIGHT
     * by SAFE_BOTTOM..SAFE_TOP (moved with the camera). On a vertical view it also clears the YouTube
     * Shorts overlays: title and channel (bottom 19.8%), top bar (5%), and the button rail on the right
     * (about 105 px). The side margin is the same on both sides, so the box stays centred and anything
     * centred in it is centred on screen.
     */
    protected Rect safeArea() {
        return safeAreaOf(camera.getMathView());
    }

    private static Rect safeAreaOf(Rect view) {
        if (view.getHeight() > view.getWidth())
            return Rect.make(view.xmin + 0.0975 * view.getWidth(), view.ymin + (BURN_CAPTIONS ? captionBand(true) : 0.198) * view.getHeight(),
                    view.xmax - 0.0975 * view.getWidth(), view.ymax - 0.05 * view.getHeight());
        return Rect.make(view.xmin + 0.04, view.ymin + (BURN_CAPTIONS ? captionBand(false) * view.getHeight() : 0.155), view.xmax - 0.04, view.ymax - 0.05);
    }

    private static final boolean AUDIT = Boolean.getBoolean("audit");

    /**
     * Call first in {@code setupSketch()}. Size from {@code -Dsize=360|720|1080} (360 renders at
     * 15 fps, 720 at 30, 1080 at 60; {@code -Dpreview=true} means 360); default 1080.
     * {@code -Dfps=30} overrides the frame rate, e.g. to render 1080 in about half the time.
     * {@code -Dvertical=true} swaps width and height for 9:16. Numbers format with a decimal point
     * on any machine: counter formats follow the default locale, which can use a comma.
     */
    protected void configure(boolean dark) {
        java.util.Locale.setDefault(java.util.Locale.US);
        config.parseFile("#production.xml");
        config.parseFile(dark ? "#dark.xml" : "#light.xml");
        int h = Integer.getInteger("size", Boolean.getBoolean("preview") ? 360 : 1080);
        int w = h * 16 / 9;
        boolean vertical = Boolean.getBoolean("vertical");
        config.setMediaWidth(vertical ? h : w);
        config.setMediaHeight(vertical ? w : h);
        config.setFPS(Integer.getInteger("fps", h <= 360 ? 15 : h <= 720 ? 30 : 60));
        config.setLimitFPS(false);
        config.setBackgroundColor(dark ? "#121216" : "#FFFFFF");
        darkTheme = dark;
        // A TextMathObject reveal by glyph outlines is slower than a fade and looks the same.
        ShowCreationRegistry.registerFirst(
                ctx -> ctx.mobj instanceof TextMathObject,
                ctx -> Commands.fadeIn(ctx.runTime, ctx.mobj));
    }

    /** One line of plain text, {@code height} math units tall. */
    protected static TextMathObject text(String s, double height) {
        return TextMathObject.make(s, height).setFont(FONT);
    }

    /**
     * A rectangle with rounded corners, built as a plain {@link Shape}. Use this instead of
     * {@code OvalBox.make(...)}, whose corners render as stray strokes on 1.4.7 and 1.5.1.
     * Each corner is a quarter circle drawn as one cubic Bezier.
     */
    protected static Shape roundedRectangle(double xmin, double ymin, double xmax, double ymax, double radius) {
        double r = Math.min(radius, Math.min(xmax - xmin, ymax - ymin) / 2);
        double k = 0.5522847498 * r;   // handle length that makes a cubic Bezier look circular
        Vec[] anchors = {
                Vec.to(xmin + r, ymin), Vec.to(xmax - r, ymin),
                Vec.to(xmax, ymin + r), Vec.to(xmax, ymax - r),
                Vec.to(xmax - r, ymax), Vec.to(xmin + r, ymax),
                Vec.to(xmin, ymax - r), Vec.to(xmin, ymin + r)};
        // Outgoing tangent direction at each anchor, counter-clockwise.
        Vec[] dir = {Vec.to(1, 0), Vec.to(1, 0), Vec.to(0, 1), Vec.to(0, 1),
                Vec.to(-1, 0), Vec.to(-1, 0), Vec.to(0, -1), Vec.to(0, -1)};
        Shape s = new Shape();
        JMPath path = s.getPath();
        for (int i = 0; i < 8; i++) {
            // Even anchors end a corner arc; odd anchors end a straight side.
            JMPathPoint p = (i % 2 == 0) ? JMPathPoint.curveTo(anchors[i]) : JMPathPoint.lineTo(anchors[i]);
            p.getVEnter().copyCoordinatesFrom(Vec.to(anchors[i].getX() - k * dir[i].getX(), anchors[i].getY() - k * dir[i].getY()));
            p.getVExit().copyCoordinatesFrom(Vec.to(anchors[i].getX() + k * dir[i].getX(), anchors[i].getY() + k * dir[i].getY()));
            path.addJMPoint(p);
        }
        return s;
    }

    /** Same, sized around the origin: {@code roundedRectangle(width, height, radius)}. */
    protected static Shape roundedRectangle(double width, double height, double radius) {
        return roundedRectangle(-width / 2, -height / 2, width / 2, height / 2, radius);
    }

    // ── Beats ───────────────────────────────────────────────────────────────
    /** Silence left between one beat's end and the next beat's start. */
    protected static final double BEAT_GAP = 0.1;

    private int beatEndFrame = -1;
    private int beatNumber = 0;

    /** Frames per second from the config. The scene's own {@code fps} is 0 until the first frame is drawn. */
    private double fps() {
        return config.getFps();
    }

    /**
     * Start a beat that must last at least {@code seconds}, usually the length of the
     * narration clip that plays over it. Animate, then call {@link #endBeat()}.
     */
    protected void beat(double seconds) {
        beatNumber++;
        beatStartFrame = getFrameCount();
        beatEndFrame = beatStartFrame + (int) Math.ceil(seconds * fps());
    }

    private int beatStartFrame;

    /**
     * Wait until the current beat's time is up, plus {@link #BEAT_GAP}. Reads the real frame
     * counter, so it stays exact although JMathAnim rounds every runtime down to whole frames.
     * Does nothing if the animations already ran past the target.
     */
    protected void endBeat() {
        endBeat(BEAT_GAP);
    }

    /** As {@link #endBeat()}, with your own gap; {@code endBeat(0)} cuts straight to the next beat. */
    protected void endBeat(double gap) {
        if (AUDIT) audit();
        if (beatEndFrame < 0) return;
        int target = beatEndFrame + (int) Math.ceil(gap * fps());
        int need = target - getFrameCount();
        if (Boolean.getBoolean("timing")) {
            double clip = (beatEndFrame - beatStartFrame) / fps(), anim = (getFrameCount() - beatStartFrame) / fps();
            System.out.printf("TIMING beat %d at %.1fs: clip %.2fs, animations %.2fs, %s%n", beatNumber, beatStartFrame / fps(), clip, anim,
                    anim > clip ? String.format("OVERRUN by %.2fs of silence after the voice", anim - clip) : String.format("held %.2fs", clip - anim));
        }
        beatEndFrame = -1;
        // The voice is still talking over an empty stage: usually a section faded out inside its last beat.
        double blank = (need - Math.ceil(gap * fps())) / fps();
        if (AUDIT && !skipping && blank > 0.5 && getMathObjects().isEmpty())
            System.out.printf("AUDIT beat %d: the stage is empty for the last %.1fs of the narration. End the beat with endBeat(0) while the content is still up, and clear it at the start of the next beat%n",
                    beatNumber, blank);
        if (need > 0) waitSeconds((need + 0.5) / fps());   // waitSeconds truncates, so ask for a hair more
    }

    /**
     * Start playing a narration clip (a WAV file, path relative to the working directory or
     * absolute) and begin a beat exactly as long as the clip. Returns the clip length in seconds.
     */
    protected double narrate(String wavPath) throws Exception {
        if (skipping) return 0;
        File f = new File(wavPath).getAbsoluteFile();
        double seconds;
        try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) {
            seconds = in.getFrameLength() / in.getFormat().getFrameRate();
        }
        playSound("!" + f.getPath());   // "!" = absolute path; a bare name is looked up in resources/sounds/
        beat(seconds);
        return seconds;
    }

    /** As {@link #narrate(String)}, and writes {@code caption} for the clip, as {@link #say(String, String)} does. */
    protected double narrate(String wavPath, String caption) throws Exception {
        double start = getFrameCount() / fps();
        double seconds = narrate(wavPath);
        if (!skipping) appendCaption(caption, start, seconds);
        return seconds;
    }

    /** Reading pace assumed when no TTS command is set: about 150 words a minute. */
    protected static final double WORDS_PER_SECOND = 2.5;

    /**
     * Speak {@code text}, play it and start a beat as long as the clip. The voice comes from
     * {@code -Dtts=...}: {@code kokoro} (free, offline,
     * any OS), {@code say} (macOS), {@code windows}, or any command line with {@code {text}} and
     * {@code {out}} placeholders, such as a cloud voice. {@code -Dtts.voice} and
     * {@code -Dtts.rate} pick the voice and speed. See {@link Voice}.
     * Clips are cached in media/voice/ by engine, voice, speed and text, so re-renders cost nothing.
     * With no engine, or {@code -Dtts=off}, nothing is spoken and the beat lasts as long as the
     * text takes to read: renders stay silent and fast while you iterate.
     * The line is also written as a caption (see {@link #say(String, String)}), so every line is
     * captioned, whichever voice speaks it.
     */
    protected double say(String text) throws Exception {
        return say(text, text);
    }

    /** Speak {@code text} and start a beat as long as the clip, without writing a caption. */
    private double speak(String text) throws Exception {
        String engine = Voice.engine();
        if (skipping) return 0;
        if (engine.isEmpty() || engine.equals("off")) {
            double seconds = text.trim().split("\\s+").length / WORDS_PER_SECOND;
            beat(seconds);
            return seconds;
        }
        byte[] key = java.security.MessageDigest.getInstance("SHA-1")
                .digest((Voice.cacheKey(engine) + "\n" + text).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        File wav = new File("media/voice", java.util.HexFormat.of().formatHex(key) + ".wav").getAbsoluteFile();
        if (!wav.exists()) {
            wav.getParentFile().mkdirs();
            Voice.synthesize(engine, text, wav);
        }
        return narrate(wav.getPath());
    }

    /**
     * As {@link #say(String)}, for a line whose caption differs from what is spoken: speak the
     * spoken form ("G P U") and caption the written one ("GPU"). Writes the caption as subtitle cues
     * to media/&lt;Scene&gt;_&lt;height&gt;.srt, next to the video and with the same name, so players load
     * it. Long captions are split into evenly sized lines of up to 42 characters (28 on 9:16),
     * sharing the clip's time by letters.
     */
    protected double say(String spoken, String caption) throws Exception {
        double start = getFrameCount() / fps();
        double seconds = speak(spoken);
        if (!skipping) appendCaption(caption, start, seconds);
        return seconds;
    }

    private int captionCount = -1;

    private void appendCaption(String text, double start, double seconds) throws java.io.IOException {
        if (text == null || text.isBlank()) return;   // nothing to caption, and no characters to share the time by
        java.util.List<String> lines = captionLines(text, captionChars());
        // Time is shared by letters, not spaces: spaces take no time to say.
        int total = lines.stream().mapToInt(l -> l.replace(" ", "").length()).sum();

        File srt = new File("media", getClass().getSimpleName() + "_" + config.getMediaHeight() + ".srt");
        if (captionCount < 0) {   // first caption of this run: start a fresh file
            srt.getParentFile().mkdirs();
            java.nio.file.Files.writeString(srt.toPath(), "");
            captionCount = 0;
        }
        StringBuilder out = new StringBuilder();
        long t = Math.round(start * 1000), end = Math.round((start + seconds) * 1000);
        int done = 0;
        for (String line : lines) {
            done += line.replace(" ", "").length();
            long next = Math.round((start + seconds * done / total) * 1000);
            if (done == total) next = end;
            out.append(++captionCount).append('\n').append(srtTime(t)).append(" --> ").append(srtTime(next))
               .append('\n').append(line).append("\n\n");
            cueTimes.add(new long[]{t, next});
            cues.add(line);
            t = next;
        }
        java.nio.file.Files.writeString(srt.toPath(), out.toString(), java.nio.file.StandardOpenOption.APPEND);
    }

    /** Longest caption line: 42 characters (the usual subtitle limit), 28 on 9:16. */
    private int captionChars() {
        double aspect = getMathView().getWidth() / getMathView().getHeight();
        return (int) Math.min(42, Math.round(50 * aspect));
    }

    /**
     * Splits a caption into lines of at most {@code max} characters, each shown as its own cue.
     * Filling lines greedily can strand the last word of a clause ("face,") alone on screen for a
     * fraction of a second. So this uses as few lines as greedy filling would, but places the breaks
     * to make the lines as equal as possible, and prefers to break after punctuation.
     */
    static java.util.List<String> captionLines(String text, int max) {
        String[] w = text.trim().split("\\s+");
        int n = w.length, k = 0, total = -1;
        for (int i = 0, len = max + 1; i < n; i++) {   // k = the line count greedy filling needs
            total += w[i].length() + 1;
            if (len + 1 + w[i].length() > max) { k++; len = w[i].length(); } else len += 1 + w[i].length();
        }
        double target = (double) total / k, noPunctuation = Math.pow(max * 0.25, 2);
        // best[j][e]: cheapest way to set words 0..e-1 on j lines; cost = squared distance from the target length.
        double[][] best = new double[k + 1][n + 1];
        int[][] from = new int[k + 1][n + 1];
        for (double[] row : best) java.util.Arrays.fill(row, Double.MAX_VALUE);
        best[0][0] = 0;
        for (int j = 1; j <= k; j++)
            for (int end = 1; end <= n; end++) {
                int len = -1;
                for (int start = end - 1; start >= 0; start--) {
                    len += w[start].length() + 1;
                    if (len > max && start < end - 1) break;   // a single over-long word still gets a line
                    if (best[j - 1][start] == Double.MAX_VALUE) continue;
                    boolean clean = end == n || w[end - 1].matches(".*[,.;:!?—)]$");
                    double cost = best[j - 1][start] + (len - target) * (len - target) + (clean ? 0 : noPunctuation);
                    if (cost < best[j][end]) { best[j][end] = cost; from[j][end] = start; }
                }
            }
        java.util.LinkedList<String> lines = new java.util.LinkedList<>();
        for (int j = k, end = n; j > 0; end = from[j][end], j--)
            lines.addFirst(String.join(" ", java.util.Arrays.copyOfRange(w, from[j][end], end)));
        return lines;
    }

    /** Milliseconds as an SRT time, 01:02:03,456. Whole milliseconds, so 59.9996 s can't print as 60. */
    private static String srtTime(long ms) {
        return String.format(java.util.Locale.ROOT, "%02d:%02d:%02d,%03d", ms / 3600000, ms / 60000 % 60, ms / 1000 % 60, ms % 1000);
    }

    private boolean skipping;

    /**
     * Skip rendering until {@link #enableAnimations()}: animations jump to their end state and no
     * frames are written, so you can work on a late section without re-rendering the early ones.
     * Unlike the library's own version, narration in the skipped part is not played (1.5.1 still
     * plays it, all piled up at the start of the video).
     */
    @Override
    public void disableAnimations() {
        skipping = true;
        super.disableAnimations();
    }

    @Override
    public void enableAnimations() {
        skipping = false;
        super.enableAnimations();
    }

    /**
     * Use as {@code main}: {@code public static void main(String[] a) { render(new MyScene()); }}.
     * An exception in runSketch() otherwise leaves the JVM hanging with no message, because the
     * renderer's threads keep it alive; this prints the error and exits.
     */
    protected static void render(Scene2D scene) {
        try {
            scene.execute();
            if (BURN_CAPTIONS && scene instanceof StarterScene s) s.burnCaptions();
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    // ── Burned-in captions: -Dcaptions=burn ────────────────────────────────
    /** {@code -Dcaptions=burn}: after rendering, draw the captions into a copy of the video. */
    private static final boolean BURN_CAPTIONS = "burn".equals(System.getProperty("captions"));

    /**
     * Caption text height and gap below it, as fractions of the frame height. On 9:16 the gap
     * clears the Shorts title and channel name (bottom 19.8%) so the captions sit just above them.
     */
    static double captionTextHeight(boolean vertical) {
        return 0.042;   // 45 px at 1080p. At this size 28 characters fill a 1080x1920 frame, which is where the 9:16 line limit comes from.
    }
    static double captionMargin(boolean vertical) { return vertical ? 0.213 : 0.035; }

    /** Share of the frame height, from the bottom, that burned captions use; the safe area starts above it. */
    private static double captionBand(boolean vertical) {
        return captionMargin(vertical) + 1.4 * captionTextHeight(vertical) + 0.015;
    }

    private boolean darkTheme;

    /**
     * Draws the captions into media/&lt;Scene&gt;_&lt;height&gt;_captioned.mp4, keeping the original. Pure
     * Java: it reads the video with the ffmpeg libraries JMathAnim already ships (JavaCV), draws each
     * frame's caption with Java 2D, and writes a new H.264 file with the same sound. Nothing to install.
     * Text is white with a black outline on a dark theme, dark with a white outline on a light one,
     * centred at the bottom in {@link #FONT}.
     */
    private void burnCaptions() throws Exception {
        String base = getClass().getSimpleName() + "_" + config.getMediaHeight();
        File video = new File("media", base + ".mp4").getAbsoluteFile(), out = new File("media", base + "_captioned.mp4").getAbsoluteFile();
        if (cues.isEmpty())
            throw new IllegalStateException("-Dcaptions=burn: no captions were written. Narrate with say() so there are captions to burn in.");
        BurnedCaptions.burn(video, out, cueTimes, cues, darkTheme);
    }

    /** Every caption cue written this run, in time order: start and end in ms. */
    private final java.util.List<long[]> cueTimes = new java.util.ArrayList<>();
    private final java.util.List<String> cues = new java.util.ArrayList<>();

    /**
     * With -Daudit=true, report anything on stage that pokes outside the safe area. The limits are
     * relative to the camera's view, so a moved camera (see rules/charts.md) is audited correctly.
     * Axes are skipped: their bounding box is always the whole view, whatever their range.
     */
    private void audit() {
        if (beatNumber <= 1 && !auditAnnounced) {
            auditAnnounced = true;
            System.out.println("Audit on: safe area, text overlaps, covered text, text contrast and hidden nested boxes are checked at every endBeat()");
        }
        java.util.List<MathObject<?>> objects = new java.util.ArrayList<>();
        for (MathObject<?> o : getMathObjects()) objects.add(o);
        LayoutAudit.check(objects, beatNumber, o -> safeAreaOf((o.getCamera() == fixedCamera ? fixedCamera : camera).getMathView()));
    }
    private boolean auditAnnounced;

    /**
     * Rearrange one formula into another: each glyph of {@code from} glides to the first unused
     * glyph of {@code to} that is the same symbol; unmatched glyphs fade out or in. Play the
     * result with playAnimation(); afterwards {@code from} is gone and {@code to} is on stage.
     * Adjust single glyphs on the result before playing, e.g. {@code tr.map(i, j).addJumpEffect(0.2)}.
     */
    protected static TransformMathExpression matchingTransform(double runTime, AbstractLatexMathObject<?> from, AbstractLatexMathObject<?> to) {
        TransformMathExpression tr = TransformMathExpression.make(runTime, from, to);
        boolean[] used = new boolean[to.getShapes().size()];
        for (int i = 0; i < from.getShapes().size(); i++) {
            LatexToken a = from.getShapes().get(i).getLatexToken();
            for (int j = 0; a != null && j < used.length; j++) {
                LatexToken b = to.getShapes().get(j).getLatexToken();
                if (!used[j] && b != null && java.util.Objects.equals(a.getString(), b.getString())) {
                    tr.map(i, j);
                    used[j] = true;
                    break;
                }
            }
        }
        tr.setDefaultRemovingStyle(MathRemoveStyle.FADE_OUT);
        tr.setDefaultAddingStyle(MathAddStyle.FADE_IN);
        return tr;
    }

    /**
     * The region between {@code g} and the x axis (y = 0) from {@code a} to {@code b}, as a plain
     * {@link Shape}. Use instead of {@code g.getAreaShape(a, b)}, whose fill shows a white sliver
     * along the curve on 1.5.1. Sampled finely enough to look smooth.
     */
    protected static Shape areaUnder(FunctionGraph g, double a, double b) {
        int n = 120;
        Vec[] pts = new Vec[n + 3];
        for (int i = 0; i <= n; i++) {
            double x = a + (b - a) * i / n;
            pts[i] = Vec.to(x, g.getFunctionValue(x));
        }
        pts[n + 1] = Vec.to(b, 0);
        pts[n + 2] = Vec.to(a, 0);
        return Shape.polygon(pts);
    }
}
```
