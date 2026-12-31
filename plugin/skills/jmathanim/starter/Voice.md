# Voice.java

Turns each narration line into a WAV file with the macOS or Windows system voice, or a placeholder tone.

Write the code block below to `src/main/java/starter/Voice.java` in the user's project, exactly as it is. Copy it out programmatically, taking every line between the opening and closing fence, rather than retyping it: a dropped or changed line breaks every scene. The file must come out as 159 lines with SHA-256 `28fbbe66b2fb65b0f8284702872dcc9cbcd8b21ba6a7e07f984a8eb361ac8251`; if it doesn't, copy it again.

```java
package starter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Text to WAV for {@link StarterScene#say}, using the voices built into the operating system.
 *
 * <p>Pick the engine with {@code -Dtts=...}:
 * <ul>
 *   <li>{@code say}: the macOS built-in voice. Free, offline.</li>
 *   <li>{@code windows}: the Windows built-in voice (System.Speech). Free, offline, robotic.</li>
 *   <li>{@code tone}: a placeholder tone as long as the line would take to speak, for timing a
 *       script, or on a system with no built-in voice.</li>
 * </ul>
 * For any other voice, record or generate the clips yourself and play them with
 * {@code StarterScene.narrate(wav, line)}.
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
            case "say" -> macSay(text, part);
            case "windows" -> windows(text, part);
            case "tone" -> tone(text, part);
            default -> throw new IllegalArgumentException("-Dtts=" + engine
                    + " is not a voice. Use say (macOS), windows (Windows), tone (a placeholder) or off");
        }
        if (!part.exists() || part.length() < 100)
            throw new IOException("TTS engine \"" + engine + "\" wrote no audio for: " + text);
        Files.move(part.toPath(), wav.toPath(), StandardCopyOption.REPLACE_EXISTING);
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
        if (!isMac()) throw new IllegalStateException("-Dtts=say is the macOS voice. On this system use "
                + (isWindows() ? "-Dtts=windows" : "-Dtts=tone or recorded narration (narrate)"));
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
        if (!isWindows()) throw new IllegalStateException("-Dtts=windows is the Windows voice. On this system use "
                + (isMac() ? "-Dtts=say" : "-Dtts=tone or recorded narration (narrate)"));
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
        if (rc != 0) throw new IllegalStateException("The voice failed (exit " + rc + "): " + argv);
    }

    // ── placeholder tone ────────────────────────────────────────────────────

    /**
     * A quiet tone lasting 0.3 s a word (scaled by tts.rate), for timing a script before a real
     * voice is chosen, or on a system with no built-in voice. Pure Java.
     */
    private static void tone(String text, File out) throws Exception {
        int words = text.trim().isEmpty() ? 1 : text.trim().split("\\s+").length;
        int rate = 22050, n = (int) (rate * 0.3 * words / rate());
        byte[] b = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            short v = (short) (6000 * Math.sin(2 * Math.PI * 330 * i / rate));
            b[2 * i] = (byte) v;
            b[2 * i + 1] = (byte) (v >> 8);
        }
        javax.sound.sampled.AudioFormat fmt = new javax.sound.sampled.AudioFormat(rate, 16, 1, true, false);
        javax.sound.sampled.AudioSystem.write(new javax.sound.sampled.AudioInputStream(
                new java.io.ByteArrayInputStream(b), fmt, n), javax.sound.sampled.AudioFileFormat.Type.WAVE, out);
    }
}
```
