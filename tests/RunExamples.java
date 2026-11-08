import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Compile and render every example scene, and fail if any rule they prove has stopped holding.
 *
 *     java tests/RunExamples.java              # all examples
 *     java tests/RunExamples.java TextBasics   # just one
 *
 * Run it from the repository root. Needs Java 17+ and Maven on PATH (or MVN=/path/to/mvn); nothing
 * else. Renders at 640x360 (-Dpreview=true) with the safe-area audit on (-Daudit=true). say() uses
 * tests/FakeTts.java, a free, deterministic stand-in voice, whatever JMATHANIM_TTS is set to.
 * An example fails when:
 *   - the build prints any warning (examples must not teach deprecated API),
 *   - the run crashes or writes no mp4,
 *   - it prints "CHECK FAIL" or an "AUDIT" line,
 *   - it logs an ERROR it does not expect (EXPECTED_ERRORS lists the ones probes trigger on purpose).
 * "CHECK changed" is reported but is not a failure: the library behaves differently from what
 * rules/known-bugs.md says, so that rule needs updating.
 */
public class RunExamples {

    static final Path ROOT = Path.of("").toAbsolutePath();
    static final Path EXAMPLES = ROOT.resolve("tests/examples-project");   // Maven project; writes media/ here
    static final Path SOURCES = ROOT.resolve("skills/jmathanim/examples");
    static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase().startsWith("windows");

    /** Probes that trigger library errors on purpose, and the errors they are allowed to log. */
    static final Map<String, List<String>> EXPECTED_ERRORS = Map.of(
            "KnownBugs", List.of("Couldn't create ShowCreation strategy", "Error initializing animation showCreation",
                    "I/O error reading image"));

    /** Examples whose video must carry audible sound (checked with ffmpeg when it is on PATH). */
    static final Set<String> EXPECT_AUDIO = Set.of("BeatTiming");

    record Result(int code, String out) {}

    public static void main(String[] args) throws Exception {
        if (!Files.isDirectory(SOURCES)) {
            System.err.println("Run this from the repository root: java tests/RunExamples.java");
            System.exit(2);
        }
        // The skill folder is what people install, so it carries its own LICENSE and NOTICE. Keep them identical to the root copies.
        for (String f : List.of("LICENSE", "NOTICE"))
            if (Files.mismatch(ROOT.resolve(f), ROOT.resolve("skills/jmathanim/" + f)) != -1) {
                System.err.println(f + " and skills/jmathanim/" + f + " differ: copy the root " + f + " into the skill folder");
                System.exit(1);
            }
        List<String> wanted = new ArrayList<>(Arrays.asList(args));
        if (wanted.isEmpty())
            try (Stream<Path> s = Files.list(SOURCES)) {
                s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".java"))
                        .map(n -> n.substring(0, n.length() - 5)).sorted().forEach(wanted::add);
            }
        if (!compileAll()) System.exit(1);
        int failed = 0;
        for (String name : wanted) {
            List<String> lines = new ArrayList<>();
            boolean ok = render(name, lines);
            if (!ok) failed++;
            System.out.println((ok ? "ok   " : "FAIL ") + name);
            for (String l : lines) System.out.println("      " + l);
        }
        System.out.printf("%n%d/%d examples passed%n", wanted.size() - failed, wanted.size());
        System.exit(failed == 0 ? 0 : 1);
    }

    static String mvn() {
        String env = System.getenv("MVN");
        if (env != null && !env.isBlank()) return env;
        return WINDOWS ? "mvn.cmd" : "mvn";
    }

    static Result run(Path dir, String... argv) throws IOException, InterruptedException {
        Process p;
        try {
            p = new ProcessBuilder(argv).directory(dir.toFile()).redirectErrorStream(true).start();
        } catch (IOException e) {
            if (argv[0].equals(mvn())) {
                System.err.println("Maven not found: put mvn on PATH or set MVN=/path/to/mvn");
                System.exit(2);
            }
            return null;   // optional tool (ffmpeg) missing
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new Result(p.waitFor(), out);
    }

    static boolean compileAll() throws Exception {
        Result r = run(EXAMPLES, mvn(), "-B", "clean", "compile");
        Set<String> warnings = new TreeSet<>();
        for (String line : r.out().split("\\R"))
            if (line.startsWith("[WARNING]") && line.contains(".java")) warnings.add(line);
        if (r.code() != 0 || !warnings.isEmpty()) {
            System.out.println(r.code() != 0 ? "BUILD FAILED" : "BUILD HAS WARNINGS");
            List<String> show = new ArrayList<>(warnings);
            if (show.isEmpty()) {
                String[] all = r.out().split("\\R");
                show = Arrays.asList(all).subList(Math.max(0, all.length - 30), all.length);
            }
            for (String l : show) System.out.println("    " + l);
            return false;
        }
        System.out.println("build ok, no warnings");
        return true;
    }

    static boolean render(String name, List<String> report) throws Exception {
        // Videos are named by height: 360 for a 16:9 preview, 640 for a vertical one.
        Path landscape = EXAMPLES.resolve("media/" + name + "_360.mp4"), vertical = EXAMPLES.resolve("media/" + name + "_640.mp4");
        Files.deleteIfExists(landscape);
        Files.deleteIfExists(vertical);
        String fakeTts = ROOT.resolve("tests/FakeTts.java").toString().replace('\\', '/');
        Result r = run(EXAMPLES, mvn(), "-B", "-q", "exec:java", "-Dexec.mainClass=examples." + name,
                "-Dpreview=true", "-Daudit=true", "-Dtts=java " + fakeTts + " {text} {out}");
        List<String> problems = new ArrayList<>(), notes = new ArrayList<>();
        List<String> allowed = EXPECTED_ERRORS.getOrDefault(name, List.of());
        Pattern error = Pattern.compile("\\bERROR\\b|Exception");
        for (String raw : r.out().split("\\R")) {
            String line = raw.strip();
            if (line.contains("CHECK FAIL") || line.contains("AUDIT")) problems.add(line);
            else if (line.contains("CHECK changed")) notes.add("NOTE " + line);
            else if (error.matcher(line).find() && allowed.stream().noneMatch(line::contains)) problems.add(line);
        }
        if (r.code() != 0) problems.add("exit code " + r.code());
        Path mp4 = Files.exists(vertical) ? vertical : landscape;
        if (!Files.exists(mp4)) problems.add("no video written (" + mp4.getFileName() + ")");
        else if (EXPECT_AUDIO.contains(name) && Boolean.FALSE.equals(hasAudio(mp4)))
            problems.add("no audible sound in " + mp4.getFileName());
        report.addAll(problems);
        report.addAll(notes);
        return problems.isEmpty();
    }

    /** True when the soundtrack is audible; null without ffmpeg. JMathAnim writes a silent track even with no sound, so measure it. */
    static Boolean hasAudio(Path mp4) throws Exception {
        Result r = run(EXAMPLES, "ffmpeg", "-i", mp4.toString(), "-af", "volumedetect", "-vn", "-f", "null", "-");
        if (r == null) return null;
        Matcher m = Pattern.compile("max_volume: (-?[\\d.]+) dB").matcher(r.out());
        return m.find() && Double.parseDouble(m.group(1)) > -60;
    }
}
