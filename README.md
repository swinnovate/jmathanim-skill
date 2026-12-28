# JMathAnim skill

An agent skill for [JMathAnim](https://codeberg.org/davidgutierrezrubio/jmathanim), the Java animation library by David Gutiérrez Rubio. Made by [Swinnovate](https://swinnovate.com).

## What is a skill?

A folder of instructions an AI coding agent loads to write animation videos in code. It follows the open [Agent Skills](https://agentskills.io) format, so it works with Claude Code and should work with other agents that read that format: OpenAI Codex, Gemini CLI, Cursor, GitHub Copilot and OpenCode.

## What's in this skill?

- The videos are made with JMathAnim, a Java library that turns code into MP4 animations: explainers, diagrams, charts, narrated videos, vertical shorts.
- It works with JMathAnim 1.5.1 only.

The repo contains:

- **`plugin/`**: what gets installed. It includes its own `LICENSE`, `NOTICE` and `README.md`.
  - `skills/jmathanim/`: the skill itself, also with its own `LICENSE` and `NOTICE`.
    - `SKILL.md`: the file you read first, and the file an agent loads first. It explains the skill and points to the rule file for each topic.
    - `rules/`: 14 topic files with the detailed rules.
    - `starter/`: what a new project begins with, as Markdown pages whose code the agent writes out into the project, checking each file's SHA-256:
      - `StarterScene.md`: a base scene class to build on (`StarterScene.java`).
      - `LayoutAudit.md` and `BurnedCaptions.md`: the layout audit and burned-in captions it uses (`LayoutAudit.java`, `BurnedCaptions.java`).
      - `Voice.md`: the narration voices, in Java (Kokoro, macOS, Windows), and the hook for adding any other voice (`Voice.java`).
      - `maven-pom.md`: a ready-to-use project file (`pom.xml`).
    - `examples/`: 20 scenes that prove the rules work, one Markdown page each. They install with the skill, so the agent can read working code for each rule.
  - `.claude-plugin/`: the plugin's manifest and icon.
- **`.claude-plugin/marketplace.json`**: lets Claude Code install the plugin straight from this repository.
- **`tests/`**: what checks the skill; it is not installed.
  - `RunExamples.java` renders all the examples. Run it from the repository root with `java tests/RunExamples.java`. It re-checks every rule against the real library; run it after updating JMathAnim, after editing a rule, and before a release.
  - `examples-project/`: the Maven project it builds them with. The runner extracts the code from the skill's pages into `examples-project/generated/` and compiles that, so what is tested is exactly what the agent copies. It also checks that each starter page states its code's true line count and SHA-256.
  - `FakeTts.java`: a free, offline stand-in voice for the tests (it writes a tone, 0.3 s per word).

## How was it made?

- Every rule was checked by rendering a real video. Each rule has an example scene that tests it.
- It lists JMathAnim's silent bugs, where nothing throws an error but something goes missing from the video. It also provides a workaround for each such bug.
- It was built from learnings collected through building real videos in JMathAnim before this skill existed. Once the skill was written, it was tested and refined by making videos with it and fixing what went wrong.

## What do I need?

- A coding agent that runs commands on your own computer, such as Claude Code. The agent builds and renders the video with Java and Maven, which can take several minutes, so the skill does not work in a chat app such as claude.ai, which can't run those builds.
- Java 17 or newer, and Maven. Maven downloads JMathAnim itself.
- Nothing else for narration: the voices are built in. The free Kokoro voice downloads its engine and model once on first use (about 140 MB, checked against pinned SHA-256 hashes). A cloud voice, such as ElevenLabs or Google Chirp 3, needs your own account with that provider.
- Recommended: the `ffmpeg` command. Rendering does not need it, and neither does burning in captions: JMathAnim brings its own copy of ffmpeg through Maven, which encodes the video, mixes in the voice, and is reused to draw the captions in. The agent uses the command to check its work: still-frame sheets, and measuring that the voice is really audible. Without it the agent can't run those checks, and the test suite skips its audio check.

### Installing Java, Maven and ffmpeg

Check what you already have with `java -version`, `mvn -version` and `ffmpeg -version`. Install what is missing:

| System | Command |
|---|---|
| Windows | `winget install EclipseAdoptium.Temurin.21.JDK Gyan.FFmpeg`, then Maven: `scoop install maven` with [Scoop](https://scoop.sh), or download it from [maven.apache.org](https://maven.apache.org/download.cgi) and add its `bin` folder to `PATH` (winget has no official Maven package) |
| macOS | `brew install --cask temurin@21`, then `brew install maven ffmpeg` (with [Homebrew](https://brew.sh)) |
| Debian, Ubuntu | `sudo apt install openjdk-21-jdk maven ffmpeg` (on older releases without Java 21, `openjdk-17-jdk`) |

Open a new terminal afterwards, so it finds the new commands. Your coding agent can also run these for you.

## How do I install it?

**Claude Code:** install it as a plugin. Type this inside Claude Code:

```
/plugin install jmathanim-skill --marketplace swinnovate/jmathanim-skill
```

On Claude Code older than 2.1.275, use two steps instead:

```
/plugin marketplace add swinnovate/jmathanim-skill
/plugin install jmathanim-skill@swinnovate
```

This installs it for you in every project. To install it in one project only, run this in a terminal from the project folder:

```
claude plugin install jmathanim-skill --marketplace swinnovate/jmathanim-skill --scope local
```

**Gemini CLI:** type this in a terminal:

```
gemini skills install https://github.com/swinnovate/jmathanim-skill.git --path plugin/skills/jmathanim
```

**Other agents, or by hand:** copy the `plugin/skills/jmathanim/` folder into a skills folder your agent reads:

| Agent | One project | All projects |
|---|---|---|
| Claude Code | `<project>/.claude/skills/jmathanim/` | `~/.claude/skills/jmathanim/` |
| OpenAI Codex, Cursor, Gemini CLI, GitHub Copilot, OpenCode | `<project>/.agents/skills/jmathanim/` | `~/.agents/skills/jmathanim/` (Codex, Cursor, Gemini CLI) |

`.agents/skills/` is the shared folder of the Agent Skills format, so one copy there serves every agent except Claude Code. Each agent also has its own folder (`.cursor/skills/`, `.github/skills/`, `.opencode/skills/`, `~/.gemini/skills/`); see its documentation.

The skill is tested with Claude Code. The other agents load the same files and should work, but have not been tested yet; reports are welcome in Issues.

The agent uses it automatically when you ask for an animated video in Java or use JMathAnim in your code.

## How do I use it?

Just ask in plain words, for example: "Make a 60-second dark-theme explainer on how gradient descent works, narrated, as a vertical short."

<p align="center">
  <img src="docs/gradient-descent.gif" alt="A 60-second vertical explainer on gradient descent, made with the skill" width="300">
  <br>
  <em>Shown silent, with its captions.</em>
</p>

What the agent does:

1. Plans the video in 'beats', one idea and one narration line each, and checks the length.
2. Sets up the project from the starter files and writes the scene.
3. Renders a quick silent preview and fixes the layout problems it reports.
4. Checks still frames.
5. Renders the final, voiced video.

## Rendering the video yourself

One generic Maven command:

```bash
mvn compile exec:java -Dexec.mainClass=<package>.<SceneClass> [options]
```

The table lists switches you add to the render command. They change how the video comes out without touching the scene's code.

The options:

| Option | Effect |
|---|---|
| `-Dpreview=true` | small and fast, for drafts |
| `-Dsize=720` or `1080` | final size (1080 by default) |
| `-Dvertical=true` | 9:16, for Shorts, Reels and TikTok |
| `-Daudit=true` | reports layout problems: content off the safe area, overlapping text, text hidden or hard to read |
| `-Dtiming=true` | shows where animations run longer than the narration |
| `-Dtts=kokoro`, `say`, `windows` or `off`, or a command | which voice to use, or silent; `-Dtts.voice=…` and `-Dtts.rate=1.1` pick the voice and speed |
| `-Dcaptions=burn` | also makes a copy of the video with the captions drawn in, for platforms that don't show subtitle files |

**Where they go:** In the Maven command, each `-D…` switch goes on the end:

```bash
mvn compile exec:java -Dexec.mainClass=demo.Hello -Dpreview=true -Daudit=true
```

That says: build the project, run the scene class `demo.Hello`, render it small and fast, and report layout problems.

**Who reads them:** `StarterScene.java` reads them, the base class every scene builds on.

## Narration and captions

- Built-in voices, in Java, on Windows, macOS and Linux:
  - `-Dtts=kokoro`: Kokoro, natural, free and offline. Its engine (sherpa-onnx) and model download once on first use from sherpa-onnx's GitHub releases, about 140 MB.
  - `-Dtts=say` (macOS) and `-Dtts=windows`: the system voices.
- Any other voice works too: give `-Dtts` the command that makes the audio.
- **Cloud voices** (ElevenLabs, Google Chirp 3, OpenAI, Azure) are not built in. Ask the agent to add the one you use, for example "narrate with ElevenLabs". The skill tells it how: it writes a small Java program into your project that calls the provider with your own account, and plugs it in with `-Dtts`. It asks how you sign in, and never writes your key into the project.
- Voice clips are saved, so re-rendering doesn't cost anything again.
- Every narrated line is also written as a caption, to a subtitle file next to the video, whichever voice is used.
- `-Dcaptions=burn` also draws them into a copy of the video, `<name>_captioned.mp4`, white on dark themes and dark on light ones, above the Shorts title on 9:16. It is done in Java, with the ffmpeg libraries JMathAnim already brings, so there is nothing to install. It re-encodes the video once: about a third of the video's length at 1080p60 (149 s for an 8.5-minute video on an Apple-silicon Mac).

## What it downloads and sends

The skill itself is Markdown text, with its Java code in fenced blocks, and it collects nothing about you. When the agent renders a video, the project's code reaches the network only in these cases:

| When | What | From or to |
|---|---|---|
| The first build (Maven) | JMathAnim, JavaFX, JavaCV with its FFmpeg libraries, their dependencies and Maven's own plugins, once, into `~/.m2/` | Maven Central |
| `-Dtts=kokoro`, first use only | The sherpa-onnx engine for your system and the Kokoro voice model, about 140 MB, into `~/.jmathanim/tts/`. Each file is checked against a SHA-256 hash pinned in `Voice.java`, and one that doesn't match is deleted, never run. The model is unpacked with the system `tar` command | sherpa-onnx's GitHub releases (`github.com/k2-fsa/sherpa-onnx`) |

Nothing else leaves your computer:

- `-Dtts=say` and `-Dtts=windows` run the system's own voice (`say` on macOS, PowerShell's speech on Windows), offline.
- `-Dtts="<command>"` runs the command you give it, and only that. If you ask the agent to add a cloud voice, that program sends each narration line to the provider you chose, with your account; it is written into your project, where you can read it.
- Rendering, captions and burned-in captions run locally. The videos, voice clips (cached in `media/voice/`) and subtitle files stay in your project folder.

The full privacy policy is in [`PRIVACY.md`](PRIVACY.md).

## Primary features

- Explainers and diagrams: boxes, labels, arrows and connectors that stay attached when things move, braces, flowcharts, network graphs.
- Maths: LaTeX formulas, equations that rearrange with matching symbols gliding into place, crossing out terms.
- Charts: axes, function graphs, shaded area under a curve, bar charts, polar and parametric curves, contour lines.
- Timelines and Gantt-style rows, with bars growing from their start time.
- Live values: counters that tick up, a moving dot driving a label, trails, things that keep spinning or drifting.
- Vertical shorts: built-in vertical mode, larger text sizes for phones, and a safe area that keeps content clear of the YouTube Shorts buttons and title (Reels and TikTok cover a little more of the bottom).

## How to contribute

- A new rule must come with an example that proves it, as a page in `plugin/skills/jmathanim/examples/`, and the tests must pass.

## Credits

- **JMathAnim** is by **David Gutiérrez Rubio**: [the code on Codeberg](https://codeberg.org/davidgutierrezrubio/jmathanim) and [his manual](https://davidgutierrezrubio.codeberg.page/jmathanim). This skill was built for his library and would not exist without it. His manual has Groovy examples; this skill teaches the agent the Java versions. It is an independent skill, not an official part of JMathAnim.
- **The skill** is by [Swinnovate Inc.](https://swinnovate.com), which holds the copyright. Contributors: Shwetha Mahendran and Susinder Rajan Gulasekaran.
- **Voices:** [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) by the k2-fsa project runs [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) by hexgrad.
- **Video encoding:** [JavaCV](https://github.com/bytedeco/javacv) by Samuel Audet and Bytedeco, with [FFmpeg](https://ffmpeg.org).
- **Inspiration:** [Manim](https://www.manim.community), by Grant Sanderson (3Blue1Brown) and the Manim Community, whose names the `coming-from-manim` rule file maps to JMathAnim's.

## Licence

- The skill is licensed under the [Apache License 2.0](LICENSE). If you share it or build on it, keep the [`NOTICE`](NOTICE) file, which credits Swinnovate and JMathAnim. The skill folder carries its own copy of both files, so an installed skill keeps them too.
- JMathAnim itself is GPL-3.0. This repository does not contain it: Maven downloads it into each project. The same goes for the other software listed in `NOTICE`, each under its own licence.
- The videos you make are yours. Neither the skill's licence nor JMathAnim's applies to them, so you can use them however you like, including commercially. If you narrate with a cloud voice, that provider's own terms also apply to its audio.
- GPL-3.0 matters only if you distribute a program built on JMathAnim, not just its videos: that program must then follow GPL-3.0, which means sharing its source code.
