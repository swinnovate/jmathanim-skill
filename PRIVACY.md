# Privacy policy: JMathAnim Skill

Effective 24 December 2026

This policy covers the `jmathanim-skill` plugin and agent skill published by Swinnovate Inc. at [github.com/swinnovate/jmathanim-skill](https://github.com/swinnovate/jmathanim-skill). The Swinnovate website has its own [privacy policy](https://swinnovate.com/privacy), which covers the website and email you send us.

## What Swinnovate collects

Nothing. The skill is a set of Markdown instructions that your coding agent reads on your own computer. It has no servers, analytics or telemetry. Swinnovate receives no data about you, your projects or the videos you make.

## What runs on your computer

When you ask your agent for a video, the skill tells it to build and render a Java project in your own folder. The agent runs Java, Maven and ffmpeg there, and, if you choose one, a voice engine for the narration. Everything it writes (the code, voice clips, videos and subtitle files) stays in that folder.

## What is downloaded

Rendering a video downloads software to your computer. Nothing about you is sent with these requests beyond what any download involves, such as your IP address.

| When | What | From |
|---|---|---|
| The first build | JMathAnim and the libraries it needs, into `~/.m2/` | Maven Central |
| The Kokoro voice, first use only | The sherpa-onnx speech engine and the Kokoro voice model, about 140 MB, into `~/.jmathanim/tts/`, each checked against a pinned SHA-256 hash | sherpa-onnx's GitHub releases |

Those services have their own privacy policies.

## What is sent

Nothing, unless you ask for a cloud voice. The built-in voices (Kokoro, the macOS voice and the Windows voice) run offline.

If you ask the agent to narrate with a cloud voice, such as ElevenLabs or Google, it writes a small program into your project that sends each narration line to the provider you chose, using your own account. That provider's privacy policy and terms then apply to those lines. The skill tells the agent never to write your key into the project.

## Your coding agent

The agent you use (for example Claude Code) has its own privacy policy, which covers what you type to it and the files it reads. This skill does not change it.

## Your rights

Depending on where you live, you may have the right to access, correct or delete personal information we hold about you. Because the skill sends Swinnovate nothing, we hold none from using it. If you email us, the [website's privacy policy](https://swinnovate.com/privacy) covers that email.

## Changes to this policy

If the skill's handling of data changes, we will update this file and its effective date. Its history on GitHub shows every change.

## Contact us

Questions about this policy go to info@swinnovate.com. Report problems with the skill in the repository's [Issues](https://github.com/swinnovate/jmathanim-skill/issues).
