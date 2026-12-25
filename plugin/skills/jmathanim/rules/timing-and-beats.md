# Timing, narration and beats

A narrated video is a sequence of **beats**. A beat is one narration clip plus the visuals that play during it. The rule:

> **A beat must never end before its clip does.** If it ends early, the next beat's clip starts on top of the old one.

## The pattern

```java
say("Sunlight pours in and warms the land and the oceans.");   // speak it, start a beat as long as the clip
play.showCreation(STANDARD, sun);
play.fadeIn(QUICK, rays);
endBeat();                                                      // wait out the clip, plus a 0.1 s gap
```

**See every beat's timing with `-Dtiming=true`.** Each `endBeat()` prints one line comparing the clip with the animations played during it:

```
TIMING beat 2 at 2.3s: clip 1.53s, animations 1.00s, held 0.53s
TIMING beat 3 at 3.9s: clip 0.53s, animations 2.00s, OVERRUN by 1.47s of silence after the voice
```

An overrun is easy to miss in a silent preview, because the beat just grows. Fix one by shortening the animations or splitting the beat. Example: `examples/FirstLineSay.md`.

`endBeat()` reads the real frame counter and waits only for the remainder:
- It is never early, and at most one frame late.
- It does nothing if the animations already ran past the clip, so an extra `waitSeconds(1.5)` inside a beat is fine.
- `endBeat(0)` cuts to the next beat with no gap.

**A video with no narration** keeps the same shape: start each beat with `beat(seconds)` instead of `say()`, for how long the beat should hold at least, and end it with `endBeat()`. The audit and `-Dtiming=true` work as usual. Example: `examples/BeatTiming.md`.

```java
beat(2.5);                          // this beat lasts at least 2.5 s
play.showCreation(STANDARD, sun);
endBeat();
```

**Never subtract runtimes from the clip length by hand** (`waitSeconds(dur - STANDARD - QUICK)`). JMathAnim rounds every duration *down* to whole frames, so the sum drifts short: ten `waitSeconds(0.11)` advance 0.67 s, not 1.10 s, at 15 fps. The subtraction also breaks silently the first time someone adds an animation.

## Choosing a voice

The voices are built into the starter (`Voice.java`, from `starter/Voice.md`), in Java: nothing else to install. Pick one with `-Dtts=...` on every render command:

| `-Dtts=` | voice | cost | needs |
|---|---|---|---|
| `kokoro` | Kokoro, natural; runs on your machine | free, offline | nothing at build time: the first use downloads sherpa-onnx (about 10 MB) and the voice model (132 MB) once to `~/.jmathanim/tts/`, each checked against a pinned SHA-256. Windows, macOS and Linux, x64 and arm64; unpacking uses the system `tar` (built into Windows 10+) |
| `say` | the macOS voice | free, offline | macOS |
| `windows` | the Windows voice | free, offline, robotic | Windows |
| any command line | a cloud voice (ElevenLabs, Google Chirp 3, OpenAI, Azure), Piper, anything else | varies | a command in which `{text}` becomes a UTF-8 file holding the line and `{out}` the WAV to write. It runs without a shell, from the scene's working directory, so use absolute paths. The output must be WAV. See "Adding a cloud voice" below |

- **Default to `kokoro`.** It is free, works on every desktop OS, and sounds natural. When the user wants a cloud voice, add one as the next section shows.
- **Voice and speed:** `-Dtts.voice=...` and `-Dtts.rate=1.1`. The rate is a multiplier on each engine's normal pace. Voices: for `kokoro`, `af_heart` (default) or `af_bella` are the most natural, then `af_nicole`, `bf_emma`, `am_michael`, `bm_george`; for `say`, a macOS voice name. A command doesn't receive these settings: put its voice and speed in the command itself.
- **If the Kokoro download fails,** the error says why. Java ignores the `HTTPS_PROXY` variable that curl reads, so behind a proxy (such as a sandboxed agent shell) add `-Dhttps.proxyHost=<host> -Dhttps.proxyPort=<port>` to the render command, taken from that variable. Or download the file it names yourself, save it at the path it prints, and render again: the file is used only if its SHA-256 matches.
- **Clips are cached** in `media/voice/`, keyed by the engine (for a command, the whole command line), voice, speed and text. Re-rendering costs nothing; changing a line regenerates only that line.
- **With no voice set, or with `-Dtts=off`,** nothing is spoken. Each beat then lasts as long as the line takes to read at 2.5 words per second. Iterate on visuals this way, then render with a voice at the end.

### Adding a cloud voice

Only when the user asks for one. The skill ships no cloud voice, so write a small one for the user's project:

1. **Ask first:** which provider and voice, and how the user wants to sign in: the provider's own command-line login, or a key they keep outside the project. Never write a key into the project's files, the scene, `pom.xml` or the `-Dtts` command, and never print it.
2. **Write one single-file Java program** in the project, such as `tools/ElevenLabsVoice.java`, using only the JDK (`java.net.http`, `javax.sound.sampled`), so nothing is added to `pom.xml`. It takes two arguments, the text file and the WAV to write; reads the line as UTF-8; calls the provider's speech API; and writes a WAV to the second argument.
3. **Get a WAV out.** Ask the provider for WAV or 16-bit PCM (Google: `LINEAR16`; ElevenLabs: a `pcm_` output format). Raw PCM has no header: wrap it with `AudioSystem.write` at the sample rate you asked for. Never write MP3 bytes to the `.wav` path.
4. **Fail loudly.** On any error, print the provider's message and exit with a non-zero code. `say()` then stops the render and caches nothing, so a failed line is never saved as silence.
5. **Plug it in** with an absolute path, and put the voice in the command so a new voice makes new clips: `-Dtts="java /abs/path/tools/ElevenLabsVoice.java {text} {out} <voice-id>"`.
6. **Test one line** before rendering the whole video, and check it is audible (`ffmpeg ... volumedetect`, as in SKILL.md).
7. **Tell the user** that each narration line is sent to the provider and billed per character. Clips are cached, so only new or changed lines cost anything; iterate with `-Dtts=off`.

### Recorded narration

For clips already spoken (a voice actor, another TTS tool, a client's recording), use `narrate()` in place of `say()`. Everything else is the same: it plays the WAV and starts a beat exactly as long as it, and `endBeat()` ends the beat.

```java
narrate("clips/beat03.wav", "The AP replies after SIFS.");   // play it, beat = clip length, write the caption
play.showCreation(STANDARD, ack);
endBeat();
```

- `narrate(wav)` alone writes no caption; pass the line as the second argument to get one.
- Paths are relative to the working directory. The file must be WAV.
- Clips never overlap, because each beat lasts at least its clip; `-Dtiming=true` shows any beat that runs long.

## Planning the narration

- **Length follows the topic and the audience; there is no target length.** An explainer takes as long as the explanation needs, often several minutes. Only a platform cap is a hard limit (Shorts: 180 s), or a length the user asks for.
- **Converting words to time:** voices speak about 2.3–3 words per second, so 100 words is about 35–45 seconds. Write the script, render it silent, and check the total before polishing visuals. If it must fit a limit, cut a topic, never the context that makes the rest understandable (`motion-design.md`, "Writing the explanation").
- **Count the spoken form, not the caption.** Every spelled-out letter or digit is a word: "D N A" is three, "one zero one" is three. Scripts full of acronyms and numbers also speak slower: a natural voice at normal speed manages about 2.7 spoken words per second, or about 2.4 words of the caption, and about 3.1 and 2.75 at speed 1.1.

  The silent preview already counts the spoken form, at 2.5 words per second, so it runs only slightly long, typically under 10%. **For a hard cap (Shorts: 180 s), make the silent preview fit with room to spare**, including beat gaps and the end card. Otherwise choose the voice speed before the first paid render: the cache is keyed by the command, so changing the speed later re-synthesises every line.
- **One beat per sentence or two**, under about 12 seconds each.
- **Write for the ear:** spell out what a voice would misread ("1.2 degrees", not "1.2°"; "C O 2" or "carbon dioxide", not "CO₂").
- **Never speak a bare letter as a name.** A voice reads "A" as the article ("uh" or "ah"), so "A has made the square bigger" sounds wrong. Put the kind of thing before the letter every time it is spoken: "matrix A", "point B", "vector x", "the identity matrix I". Write symbols out as words too: "matrix A times vector x equals vector b", not "A x equals b". The caption and the screen can keep the short form.
- **Captions:** every `say(text)` also writes its line to `media/<Scene>_<height>.srt`, whatever the voice. When the written form differs from the spoken one, `say(spoken, caption)` speaks the first and captions the second, so the caption shows "CO₂" while the voice says "C O 2". The file is named like the video, so players load it automatically. Long captions are split into one-line cues of up to 42 characters (28 on 9:16): as few lines as fit, with the breaks chosen to make them about equal and preferably after punctuation, so no word is left alone on screen for a fraction of a second. Each cue gets a share of the clip's time in proportion to its letters. Silent previews write the file too, timed by the estimate.
- **Burned-in captions:** `-Dcaptions=burn` also writes `<name>_captioned.mp4` with the captions drawn in, for platforms that ignore subtitle files (Instagram, TikTok, LinkedIn autoplay). The bottom of `safeArea()` moves up to leave room for them (y −0.88 instead of −0.97 on 16:9; 28.7% of the height instead of 19.8% on 9:16), and `-Daudit=true` checks against that. Lay out with `safeArea()` rather than `SAFE_BOTTOM` and the same scene works both ways. It is drawn in Java with the ffmpeg libraries JMathAnim already ships, so nothing needs installing; the extra pass re-encodes the video once.
- **Lining visuals up with words:** never wait a guessed fraction of a clip, as in `waitSeconds(0.4 * dur)`. If a visual must land on a particular sentence, split the narration into two beats and show the visual at the start of the second.
- **Shown item by item means one clip per item.** If the picture steps through a list (three layers, four fields, the stages of a pipeline), the script names one item per line, and each item appears at the start of its own beat. A single sentence that lists them all ("the input, hidden and output layers each...") forces fixed pauses that drift away from the voice. Each line can be short, but it's still a complete sentence that says what the item is: "The first layer is the input layer, where the pixels come in." (`motion-design.md`, "Writing the explanation").
- **Section changes cost silence.** A 1 s fade-out between sections adds a second each time. End the last beat of a section with `endBeat(0)` while its content is still on screen, then clear it at the start of the next section (`remove()`, or a quick fade under the new heading). Don't fade it out *before* `endBeat()`: the stage goes blank while the narrator finishes the line, and `endBeat()` holds that blank screen for the rest of the clip. `-Daudit=true` reports an empty stage under narration.

## Pacing

- **One idea per beat.** If a beat needs more than about three animations, split it.
- **Runtimes:** `QUICK` for labels, `STANDARD` for shapes and bullet lines, `LONG` for titles and big diagrams.
- A still frame under speech is normal and reads well: fill the beat, then let `endBeat()` hold the picture.
- Leave about 1 s of stillness at the end of a section before clearing it.

## Sound effects

`playSound("whoosh.wav")` plays a file from `resources/sounds/` at the current moment. Prefix the name with `!` for an absolute path. It plays over the narration and doesn't start a beat.

Example: `examples/BeatTiming.md`. It prints the truncation, `endBeat()`, `narrate()` and `say()` measurements.
