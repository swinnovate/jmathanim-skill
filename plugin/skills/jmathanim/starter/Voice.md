# Voice.java

Turns each narration line into a WAV file: Kokoro, the macOS and Windows voices, or any command line.

Write the code block below to `src/main/java/starter/Voice.java` in the user's project, exactly as it is. Copy it out programmatically, taking every line between the opening and closing fence, rather than retyping it: a dropped or changed line breaks every scene. The file must come out as 427 lines with SHA-256 `1d00e0905fa53fd13689a266964936164a76b924d874559d95e142b1064eb508`; if it doesn't, copy it again.

```java
package starter;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text to WAV for {@link StarterScene#say}. Pure Java: no Python, no scripts to copy.
 *
 * <p>Pick the engine with {@code -Dtts=...}:
 * <ul>
 *   <li>{@code kokoro}: free, offline, natural, on Windows, macOS and Linux. Kokoro through
 *       sherpa-onnx. The first use downloads sherpa-onnx (about 10 MB) and the model (132 MB) once
 *       to ~/.jmathanim/tts/, checked against pinned SHA-256 hashes. Nothing is needed at build time.</li>
 *   <li>{@code say}: the macOS built-in voice. Free, offline.</li>
 *   <li>{@code windows}: the Windows built-in voice (System.Speech). Free, offline, robotic.</li>
 *   <li>anything else: a command line, run without a shell, in which {@code {text}} becomes a UTF-8
 *       file holding the line and {@code {out}} the WAV to write. Use it for any other engine,
 *       such as a cloud voice: rules/timing-and-beats.md shows how.</li>
 * </ul>
 * {@code -Dtts.voice=...} picks the voice and {@code -Dtts.rate=1.1} the speed (1.0 is each
 * engine's normal pace). Settings come only from these -D flags, never from environment variables.
 */
final class Voice {

    private Voice() {}

    /** The engine, from -Dtts; "" when unset. */
    static String engine() {
        return setting("tts", "");
    }

    static String voice() {
        return setting("tts.voice", "");
    }

    static double rate() {
        String r = setting("tts.rate", "1.0");
        try {
            return Double.parseDouble(r);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("tts.rate must be a number such as 1.1, not \"" + r + "\"");
        }
    }

    private static String setting(String property, String fallback) {
        String v = System.getProperty(property);
        return v == null || v.isBlank() ? fallback : v.trim();
    }

    /** Everything that changes the audio, so the clip cache is keyed by it. */
    static String cacheKey(String engine) {
        return engine + "|" + voice() + "|" + rate();
    }

    /**
     * Write {@code text} as speech to {@code wav}. The audio goes to a temporary file first and is
     * renamed into place only when complete, so a failed or interrupted run never leaves a broken
     * clip in the cache.
     */
    static void synthesize(String engine, String text, File wav) throws Exception {
        File part = new File(wav.getParentFile(), wav.getName().replaceAll("\\.wav$", "") + ".part.wav");
        Files.deleteIfExists(part.toPath());
        switch (engine.toLowerCase(Locale.ROOT)) {
            case "kokoro" -> Kokoro.synthesize(text, part);
            case "say" -> macSay(text, part);
            case "windows" -> windows(text, part);
            default -> command(engine, text, part);
        }
        if (!part.exists() || part.length() < 100)
            throw new IOException("TTS engine \"" + engine + "\" wrote no audio for: " + text);
        Files.move(part.toPath(), wav.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    // ── any command line ────────────────────────────────────────────────────

    private static void command(String cmd, String text, File out) throws Exception {
        if (!cmd.contains("{out}"))
            throw new IllegalArgumentException("-Dtts=\"" + cmd + "\" is not an engine (kokoro, say, windows)"
                    + " and, as a command, it has no {out} placeholder for the WAV to write");
        File txt = File.createTempFile("say", ".txt");
        try {
            Files.writeString(txt.toPath(), text);
            List<String> argv = new ArrayList<>();
            Matcher m = Pattern.compile("\"([^\"]*)\"|(\\S+)").matcher(cmd);
            while (m.find()) {   // split on spaces, keeping "quoted parts" whole; no shell involved
                String arg = m.group(1) != null ? m.group(1) : m.group(2);
                argv.add(arg.replace("{text}", txt.getPath()).replace("{out}", out.getPath()));
            }
            run(argv);
        } finally {
            txt.delete();
        }
    }

    // ── built-in OS voices ──────────────────────────────────────────────────

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    private static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("mac");
    }

    /** macOS {@code say}. Its normal pace is about 175 words a minute; tts.rate scales it. */
    private static void macSay(String text, File out) throws Exception {
        if (!isMac()) throw new IllegalStateException("-Dtts=say is the macOS voice. On this system use -Dtts=kokoro"
                + (isWindows() ? " or -Dtts=windows" : ""));
        File txt = File.createTempFile("say", ".txt");
        try {
            Files.writeString(txt.toPath(), text);
            List<String> argv = new ArrayList<>(List.of("say", "-r", String.valueOf(Math.round(175 * rate())),
                    "-o", out.getPath(), "--file-format=WAVE", "--data-format=LEI16@22050", "-f", txt.getPath()));
            if (!voice().isEmpty()) argv.addAll(1, List.of("-v", voice()));
            run(argv);
        } finally {
            txt.delete();
        }
    }

    /** The Windows voice, System.Speech, driven from an inline PowerShell script. tts.rate maps onto its -10..10 scale. */
    private static void windows(String text, File out) throws Exception {
        if (!isWindows()) throw new IllegalStateException("-Dtts=windows is the Windows voice. On this system use -Dtts=kokoro"
                + (isMac() ? " or -Dtts=say" : ""));
        File txt = File.createTempFile("say", ".txt");
        try {
            Files.writeString(txt.toPath(), text);
            int r = (int) Math.max(-10, Math.min(10, Math.round((rate() - 1) * 10)));
            String script = "Add-Type -AssemblyName System.Speech;"
                    + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer;"
                    + (voice().isEmpty() ? "" : "$s.SelectVoice(" + psQuote(voice()) + ");")
                    + "$s.Rate = " + r + ";"
                    + "$s.SetOutputToWaveFile(" + psQuote(out.getPath()) + ");"
                    + "$s.Speak([IO.File]::ReadAllText(" + psQuote(txt.getPath()) + ", [Text.Encoding]::UTF8));"
                    + "$s.Dispose()";
            run(List.of("powershell", "-NoProfile", "-NonInteractive", "-Command", script));
        } finally {
            txt.delete();
        }
    }

    private static String psQuote(String s) {
        return "'" + s.replace("'", "''") + "'";
    }

    private static void run(List<String> argv) throws Exception {
        Process p;
        try {
            p = new ProcessBuilder(argv).inheritIO().start();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot run \"" + argv.get(0) + "\": is it installed and on PATH?", e);
        }
        int rc = p.waitFor();
        if (rc != 0) throw new IllegalStateException("TTS command failed (exit " + rc + "): " + argv);
    }

    // ── Kokoro: local, free, cross-platform ─────────────────────────────────

    /**
     * Kokoro v1.0, run by sherpa-onnx. Nothing is needed at build time: on first use this downloads
     * sherpa-onnx's jar and the native library for this OS from sherpa-onnx's own GitHub release,
     * checks each file against the SHA-256 pinned below, and loads them with a class loader of
     * their own. The voice model is downloaded and checked the same way. Everything lands in
     * ~/.jmathanim/tts/ once and is reused.
     */
    static final class Kokoro {
        private static final String SHERPA = "1.13.5";
        private static final String SHERPA_URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v" + SHERPA + "/";
        /** SHA-256 of each sherpa-onnx release file. A download that doesn't match is deleted, never loaded. */
        private static final Map<String, String> SHERPA_SHA256 = Map.of(
                "jvm", "8e6c693054c04906e78f18fa62edf0cd4138fe21846c5f16d50756fc737c9e49",
                "linux-aarch64", "7022842c324829f33be7f4d1851a5cc53092c66f68bd8d7b3b12499213113898",
                "linux-x64", "7975f0c2d86d046388dbd97d08fdee1fcf48ebbde43a65c8c2f4b2c631d46980",
                "osx-aarch64", "c07becf23a88edcdb82934e4521317bbeaf607aa66c4dd391a37cfa84ee1ebe9",
                "osx-x64", "986d847725b800c52b92df72949fc93aaec35fad8848044171871b42f155617f",
                "win-arm64", "2cc33aa72558d0460dcf3c1f07965c2ed7312678e71a76fcc0e227e857b7e144",
                "win-x64", "fbb6781a5149069d2c0dbfe1f31f92799a985b2ad84dd6d9250d6e0f4834551f");

        private static final String MODEL = "kokoro-int8-multi-lang-v1_0";
        private static final String MODEL_URL =
                "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/" + MODEL + ".tar.bz2";
        private static final String MODEL_SHA256 = "72c347230107ef8a31098ec4d468a605244beef5f1ed00db97efa13518800653";
        private static final String[] REQUIRED = {"model.int8.onnx", "voices.bin", "tokens.txt",
                "espeak-ng-data/phontab", "espeak-ng-data/phonindex", "espeak-ng-data/phondata"};

        /**
         * English voices by name. The grades are from Kokoro's own VOICES.md (how much training each
         * voice had); stay near the top. af_heart (A) and af_bella (A-) are the most natural.
         */
        private static final Map<String, Integer> VOICES = Map.ofEntries(
                Map.entry("af_heart", 3), Map.entry("af_bella", 2), Map.entry("af_nicole", 6),
                Map.entry("bf_emma", 21), Map.entry("af_aoede", 1), Map.entry("af_kore", 5),
                Map.entry("af_sarah", 9), Map.entry("af_alloy", 0), Map.entry("af_nova", 7),
                Map.entry("bf_isabella", 22), Map.entry("bm_fable", 25), Map.entry("bm_george", 26),
                Map.entry("am_fenrir", 14), Map.entry("am_michael", 16), Map.entry("am_puck", 18));

        private static Object tts;   // a com.k2fsa.sherpa.onnx.OfflineTts

        static synchronized void synthesize(String text, File out) throws Exception {
            if (tts == null) tts = load();
            Object audio = call(tts, "generate", text, speaker(), (float) rate());
            // sherpa reports trouble with an empty clip or a false from save(), never by throwing.
            if (((float[]) call(audio, "getSamples")).length == 0) throw new IOException("Kokoro produced no audio for: " + text);
            if (!(Boolean) call(audio, "save", out.getPath())) throw new IOException("Kokoro could not write " + out);
        }

        private static int speaker() {
            String v = voice();
            if (v.isEmpty()) return VOICES.get("af_heart");
            if (v.matches("\\d+")) return Integer.parseInt(v);
            Integer id = VOICES.get(v.toLowerCase(Locale.ROOT));
            if (id == null) throw new IllegalArgumentException("Unknown Kokoro voice \"" + v + "\". Use one of "
                    + new java.util.TreeSet<>(VOICES.keySet()) + ", or a speaker number.");
            return id;
        }

        private static Path home() {
            return Paths.get(System.getProperty("user.home"), ".jmathanim", "tts");
        }

        /** sherpa-onnx's name for this OS and CPU, as in its release file names. */
        private static String platform() {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
            String cpu = arch.equals("aarch64") || arch.equals("arm64") ? "arm"
                    : arch.equals("amd64") || arch.equals("x86_64") ? "x64" : null;
            String p = cpu == null ? null
                    : os.startsWith("mac") ? (cpu.equals("arm") ? "osx-aarch64" : "osx-x64")
                    : os.startsWith("windows") ? (cpu.equals("arm") ? "win-arm64" : "win-x64")
                    : os.startsWith("linux") ? (cpu.equals("arm") ? "linux-aarch64" : "linux-x64") : null;
            if (p == null) throw new IllegalStateException("Kokoro runs on Windows, macOS and Linux, on x64 or arm64; this is "
                    + os + " / " + arch + ". Use the system voice (-Dtts=say or -Dtts=windows) or a TTS command instead.");
            return p;
        }

        private static Object load() throws Exception {
            String platform = platform();
            Path lib = home().resolve("sherpa-onnx-" + SHERPA);
            Path jvmJar = fetch(SHERPA_URL + "sherpa-onnx-jvm-" + SHERPA + ".jar", lib, SHERPA_SHA256.get("jvm"));
            Path nativeJar = fetch(SHERPA_URL + "sherpa-onnx-native-lib-" + platform + "-" + SHERPA + ".jar", lib,
                    SHERPA_SHA256.get(platform));
            // sherpa-onnx loads its native libraries from this folder when the property names it.
            Path nativeDir = lib.resolve("native-" + platform);
            unpackNative(nativeJar, "sherpa-onnx/native/" + platform + "/", nativeDir);
            System.setProperty("sherpa_onnx.native.path", nativeDir.toString());
            ClassLoader loader = new java.net.URLClassLoader(new java.net.URL[]{jvmJar.toUri().toURL()}, Voice.class.getClassLoader());
            String pkg = "com.k2fsa.sherpa.onnx.";

            Path dir = modelDir();
            Object kokoro = build(loader.loadClass(pkg + "OfflineTtsKokoroModelConfig"),
                    "setModel", dir.resolve("model.int8.onnx").toString(),
                    "setVoices", dir.resolve("voices.bin").toString(),
                    "setTokens", dir.resolve("tokens.txt").toString(),
                    "setDataDir", dir.resolve("espeak-ng-data").toString(),
                    "setLang", "en-us");
            Object model = build(loader.loadClass(pkg + "OfflineTtsModelConfig"),
                    "setKokoro", kokoro,
                    "setNumThreads", Math.max(2, Runtime.getRuntime().availableProcessors() / 2),
                    "setDebug", false);
            // silenceScale must be set: the builder's default, 0.2, squashes every pause in a sentence.
            Object config = build(loader.loadClass(pkg + "OfflineTtsConfig"), "setModel", model, "setSilenceScale", 1.0f);
            Object t;
            try {
                t = loader.loadClass(pkg + "OfflineTts").getConstructor(config.getClass()).newInstance(config);
            } catch (java.lang.reflect.InvocationTargetException | ExceptionInInitializerError | UnsatisfiedLinkError e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                throw new IllegalStateException("Kokoro could not start on " + platform + ": " + cause
                        + ". Delete " + lib + " to download it again, or use a system voice or a TTS command.", cause);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try { call(t, "release"); } catch (Exception ignored) { }
            }));
            System.out.println("Kokoro voice ready: " + dir);
            return t;
        }

        /** {@code Type.builder().a(x).b(y)...build()}, called reflectively. */
        private static Object build(Class<?> type, Object... setters) throws Exception {
            Object b = call(type, "builder");
            for (int i = 0; i < setters.length; i += 2) call(b, (String) setters[i], setters[i + 1]);
            return call(b, "build");
        }

        /** Call a public method by name; a Class target means a static method. */
        private static Object call(Object target, String name, Object... args) throws Exception {
            boolean isStatic = target instanceof Class<?>;
            Class<?> type = isStatic ? (Class<?>) target : target.getClass();
            for (java.lang.reflect.Method m : type.getMethods()) {
                if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
                Class<?>[] p = m.getParameterTypes();
                boolean fits = true;
                for (int i = 0; i < p.length && fits; i++) fits = boxed(p[i]).isInstance(args[i]);
                if (!fits) continue;
                m.setAccessible(true);   // builders are nested classes
                return m.invoke(isStatic ? null : target, args);
            }
            throw new NoSuchMethodException(type.getName() + "." + name + " (sherpa-onnx " + SHERPA + " API changed?)");
        }

        private static Class<?> boxed(Class<?> c) {
            if (!c.isPrimitive()) return c;
            return c == int.class ? Integer.class : c == float.class ? Float.class : c == boolean.class ? Boolean.class
                    : c == double.class ? Double.class : c == long.class ? Long.class : c;
        }

        /** Copy the native libraries out of the jar once, so they load from a fixed place. */
        private static void unpackNative(Path jar, String prefix, Path to) throws IOException {
            Path done = to.resolve(".complete");
            if (Files.exists(done)) return;
            Files.createDirectories(to);
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
                for (var e : java.util.Collections.list(zip.entries())) {
                    if (e.isDirectory() || !e.getName().startsWith(prefix)) continue;
                    Path f = to.resolve(e.getName().substring(prefix.length()));
                    try (InputStream in = zip.getInputStream(e)) {
                        Files.copy(in, f, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            Files.writeString(done, SHERPA);
        }

        /** -Dtts.kokoroDir, or ~/.jmathanim/tts/kokoro-...; downloaded there on first use. */
        private static Path modelDir() throws Exception {
            String configured = System.getProperty("tts.kokoroDir");
            Path dir = configured != null && !configured.isBlank() ? Paths.get(configured.trim()) : home().resolve(MODEL);
            if (complete(dir)) return dir;
            if (configured != null && !configured.isBlank())
                throw new IllegalStateException("-Dtts.kokoroDir=" + dir + " does not hold the Kokoro model (needs "
                        + String.join(", ", REQUIRED) + "). Leave it out to download the model automatically.");
            Path archive = fetch(MODEL_URL, dir.getParent(), MODEL_SHA256);
            System.out.println("Unpacking the Kokoro model ...");
            // The system tar: built into Windows 10 and later, macOS and Linux, and it reads .tar.bz2.
            Process p = new ProcessBuilder("tar", "xf", archive.toString(), "-C", dir.getParent().toString()).inheritIO().start();
            if (p.waitFor() != 0) throw new IOException("tar could not unpack " + archive);
            Files.deleteIfExists(archive);
            if (!complete(dir)) throw new IOException("The Kokoro archive unpacked, but " + dir + " is missing files: "
                    + String.join(", ", REQUIRED));
            return dir;
        }

        private static boolean complete(Path dir) {
            for (String f : REQUIRED) if (!Files.isRegularFile(dir.resolve(f))) return false;
            return true;
        }

        /**
         * Download {@code url} into {@code dir} unless a copy with the right SHA-256 is already there.
         * The file is written under a temporary name and checked before it takes its real name.
         * Java ignores the HTTPS_PROXY variable that curl reads: behind a proxy, pass
         * -Dhttps.proxyHost and -Dhttps.proxyPort, which the default proxy selector uses.
         */
        private static Path fetch(String url, Path dir, String sha256) throws Exception {
            Path file = dir.resolve(url.substring(url.lastIndexOf('/') + 1));
            if (Files.exists(file) && sha256(file).equals(sha256)) return file;
            Files.createDirectories(dir);
            Path part = dir.resolve(file.getFileName() + ".part");
            HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                    .proxy(java.net.ProxySelector.getDefault()).build();
            HttpResponse<InputStream> r;
            try {
                r = http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofInputStream());
            } catch (IOException e) {
                throw new IOException(downloadHelp(url, file, sha256, "could not connect (" + e + ")"), e);
            }
            if (r.statusCode() != 200) throw new IOException(downloadHelp(url, file, sha256, "HTTP " + r.statusCode()));
            long total = r.headers().firstValueAsLong("content-length").orElse(-1), done = 0;
            System.out.printf("Downloading %s once (%s) ...", file.getFileName(), total >= 1_000_000 ? total / 1_000_000 + " MB" : total > 0 ? total / 1000 + " KB" : "size unknown");
            int lastTenth = -1;
            try (InputStream in = r.body(); OutputStream out = Files.newOutputStream(part)) {
                byte[] buf = new byte[1 << 16];
                for (int n; (n = in.read(buf)) > 0; ) {
                    out.write(buf, 0, n);
                    done += n;
                    int tenth = total > 1_000_000 ? (int) (10 * done / total) : -1;
                    if (tenth > lastTenth) System.out.print(" " + 10 * tenth + "%");
                    lastTenth = Math.max(lastTenth, tenth);
                }
            }
            System.out.println();
            String got = sha256(part);
            if (!got.equals(sha256)) {
                Files.deleteIfExists(part);
                throw new IOException("Checksum mismatch for " + url + ": expected SHA-256 " + sha256 + ", got " + got
                        + ". The file was deleted and not used.");
            }
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            return file;
        }

        /** What to do when a download fails: proxy flags, or fetch the file by hand. */
        private static String downloadHelp(String url, Path file, String sha256, String why) {
            String proxy = System.getProperty("https.proxyHost");
            return "Download failed: " + why + " from " + url + "\n"
                    + (proxy == null
                            ? "  Behind a proxy? Java does not read HTTPS_PROXY. Add -Dhttps.proxyHost=<host> -Dhttps.proxyPort=<port> to the command.\n"
                            : "  Using the proxy " + proxy + ":" + System.getProperty("https.proxyPort", "443") + ".\n")
                    + "  Or download it yourself and save it as " + file + "\n"
                    + "  It must have SHA-256 " + sha256 + "; the next run checks it and carries on.";
        }

        private static String sha256(Path f) throws Exception {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(f)) {
                byte[] buf = new byte[1 << 16];
                for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n);
            }
            return java.util.HexFormat.of().formatHex(md.digest());
        }
    }
}
```
