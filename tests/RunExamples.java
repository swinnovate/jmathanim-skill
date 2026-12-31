import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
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
 * The skill keeps its code inside Markdown pages (plugin/skills/jmathanim/examples/*.md, examples/*.md and
 * starter/*.md), one fenced block each. This runner extracts those blocks into
 * tests/examples-project/generated/ and compiles that, so what is tested is exactly what the agent
 * copies. It also checks that each starter page still states its block's true line count and SHA-256.
 *
 *     java tests/RunExamples.java              # all examples
 *     java tests/RunExamples.java TextBasics   # just one
 *
 * Run it from the repository root. Needs Java 17+ and Maven on PATH (or MVN=/path/to/mvn); nothing
 * else. Renders at 640x360 (-Dpreview=true) with the safe-area audit on (-Daudit=true). say() uses
 * -Dtts=tone, Voice.java's placeholder voice: free, deterministic, 0.3 s per word.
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
    static final Path SKILL = ROOT.resolve("plugin/skills/jmathanim");
    static final Path SOURCES = SKILL.resolve("examples");                       // the examples that ship with the skill
    static final Path MORE = ROOT.resolve("examples");                           // the rest, kept in the repository only
    static final Path GENERATED = EXAMPLES.resolve("generated");                  // extracted code, compiled by the pom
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
        // The plugin and the skill folder are what people install: keep their LICENSE and NOTICE identical to the root copies.
        for (String f : List.of("plugin/LICENSE", "plugin/NOTICE", "plugin/skills/jmathanim/NOTICE")) {
            String root = f.substring(f.lastIndexOf('/') + 1);
            if (Files.mismatch(ROOT.resolve(root), ROOT.resolve(f)) != -1) {
                System.err.println(f + " differs from the root " + root + ": copy the root one there");
                System.exit(1);
            }
        }
        if (!extractAll()) System.exit(1);
        List<String> wanted = new ArrayList<>(Arrays.asList(args));
        if (wanted.isEmpty())
            for (Path page : examplePages())
                wanted.add(page.getFileName().toString().replace(".md", ""));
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

    /** The code of a page's single fenced block, one "\n" after every line. */
    static String codeBlock(Path page) throws IOException {
        List<String> lines = Files.readAllLines(page, StandardCharsets.UTF_8);
        int start = -1;
        for (int i = 0; i < lines.size(); i++)
            if (lines.get(i).startsWith("```") && lines.get(i).length() > 3) { start = i; break; }
        if (start < 0) throw new IOException(page + ": no fenced code block");
        StringBuilder code = new StringBuilder();
        for (int i = start + 1; i < lines.size(); i++) {
            if (lines.get(i).equals("```")) return code.toString();
            code.append(lines.get(i)).append('\n');
        }
        throw new IOException(page + ": code block is never closed");
    }

    static final Pattern STATED = Pattern.compile("come out as (\\d+) lines with SHA-256 `([0-9a-f]{64})`");

    /** Every example page, from the skill and from the repository's examples/, sorted by name. */
    static List<Path> examplePages() throws IOException {
        List<Path> pages = new ArrayList<>();
        for (Path dir : List.of(SOURCES, MORE))
            if (Files.isDirectory(dir))
                try (Stream<Path> s = Files.list(dir)) { s.filter(p -> p.toString().endsWith(".md")).forEach(pages::add); }
        pages.sort(Comparator.comparing(p -> p.getFileName().toString()));
        return pages;
    }

    /** Writes every example and starter block into GENERATED, and checks each starter page's stated size and hash. */
    static boolean extractAll() throws Exception {
        boolean ok = true;
        Path ex = GENERATED.resolve("examples"), st = GENERATED.resolve("starter");
        for (Path dir : List.of(ex, st)) {
            if (Files.isDirectory(dir))
                try (Stream<Path> old = Files.list(dir)) { for (Path f : old.toList()) Files.delete(f); }
            Files.createDirectories(dir);
        }
        for (Path page : examplePages()) {
            String name = page.getFileName().toString().replace(".md", ".java");
            Files.writeString(ex.resolve(name), codeBlock(page), StandardCharsets.UTF_8);
        }
        for (String[] f : new String[][] {{"StarterScene.md", "StarterScene.java"}, {"LayoutAudit.md", "LayoutAudit.java"}, {"BurnedCaptions.md", "BurnedCaptions.java"}, {"Voice.md", "Voice.java"}, {"maven-pom.md", null}}) {
            Path page = SKILL.resolve("starter/" + f[0]);
            String code = codeBlock(page);
            Matcher m = STATED.matcher(Files.readString(page, StandardCharsets.UTF_8));
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
            long lines = code.chars().filter(c -> c == '\n').count();
            if (!m.find() || Long.parseLong(m.group(1)) != lines || !m.group(2).equals(hash)) {
                System.out.println("STARTER PAGE OUT OF DATE: starter/" + f[0] + " must state " + lines + " lines with SHA-256 `" + hash + "`");
                ok = false;
            }
            if (f[1] != null) Files.writeString(st.resolve(f[1]), code, StandardCharsets.UTF_8);
        }
        if (ok) System.out.println("extracted the code from the skill's pages; starter pages state the right size and hash");
        return ok;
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
        Result r = run(EXAMPLES, mvn(), "-B", "-q", "exec:java", "-Dexec.mainClass=examples." + name,
                "-Dpreview=true", "-Daudit=true", "-Dtts=tone");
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
