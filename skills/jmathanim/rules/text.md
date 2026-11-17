# Text

There are two text classes. Pick one per string.

| use | class | why |
|---|---|---|
| plain one-line text: labels, bullets, captions, titles | `TextMathObject` | one native text node; reveals about 2.5× faster than LaTeX |
| anything with math markup: `\frac`, sub/superscripts, Greek letters, symbols | `LatexMathObject` | real LaTeX layout (JLaTeXMath, pure Java, no TeX install needed) |

## TextMathObject

```java
TextMathObject t = TextMathObject.make("Gradient descent", 0.058)   // 2nd arg = height in math units
        .setFont("Arial")
        .setColor("#222222");
t.setBold(true);   // also setItalic(true)
```

- **Always name a concrete font** (`"Arial"`, `"Verdana"`, `"Tahoma"`). The default `"SansSerif"` is a logical name that the AWT outline (used during the reveal) and JavaFX (used for the final text) resolve to different fonts. The text visibly jumps about 8% in width when the animation ends.
- It holds a single line only. Make one object per line and stack them (see `layout.md`).
- `play.showCreation` on it runs the library's glyph crossfade. A plain `fadeIn` looks the same and renders about 1.6× faster. `StarterScene.configure()` registers that swap for you.
- It has no baseline anchors. Text-to-text alignment uses its line box.
- `t.setText("new words")` replaces the content in place.
- Numbers that change during the video go in a `{#0}` placeholder (see `dynamic.md`).

## LatexMathObject

```java
LatexMathObject f = LatexMathObject.make("$E = mc^2$").scale(0.35);
LatexMathObject words = LatexMathObject.make("plain words are text mode").scale(0.35);
f.setLatex("$E^2 = (pc)^2 + (mc^2)^2$");      // replace content in place
```

- **Double every backslash** in Java strings: `"$\\frac{a}{b}$"`. A single one before `f`, `n`, `t`, `b` or `r` is a valid Java escape, so `"$\frac{a}{b}$"` compiles without a warning, and the formula comes out wrong. Take extra care when a script generates the Java source.
- `\dfrac` throws a NullPointerException, so use `\frac`. Inside `$...$`, `\frac` is set small, at about 0.64 of full height; for a full-size fraction write `\displaystyle\frac{n(n+1)}{2}`.
- `align` environments, TikZ and most packages are **not** supported. `\\` does break lines, in text, in math and inside `pmatrix`. But the lines come out centred, so for left-aligned text use one object per line.
- `\jlmText{...}` puts plain words inside a formula: `"$v = \\jlmText{speed}$"`. Prefer it to `\text{...}`, which spaces a colon like math ("Example :  Two"); `\jlmText{Example: Two}` sets it as normal text.
- **Leading spaces are dropped**, both in text mode and inside `\jlmText`. To indent, `shift()` the object.
- To colour part of a formula without counting glyphs, use `"$\\jmtag{lhs}{a^2+b^2} = c^2$"` and then `f.getShapesOfTag("lhs").setColor("red")`. Don't put a tag across a structural boundary such as half of a `\frac`.
- **Animating a tagged part adds a copy.** `getShapesOfTag()` returns the part as an object of its own. `Commands.highlight(QUICK, f.getShapesOfTag("lhs"))` works, but it leaves that object on stage, on top of the formula. Keep a reference and `remove()` it afterwards; the formula keeps its glyphs. Example: `examples/TextBasics.java`.

## Crossing out

Use `CrossOutMathElements` rather than drawing lines over the text yourself:

```java
playAnimation(CrossOutMathElements.make(QUICK, f, 2, 3));                    // a red slash over glyphs 2 and 3
playAnimation(CrossOutMathElements.make(QUICK, row).addBigCross(0, 1, 2, 3)  // one slash across glyphs 0..3
        .crossRatioWidth(0.004));
```

- Each mark is a single diagonal slash, not an X. The slashes are added to the formula as extra glyphs at the end, which changes its glyph count.
- **On a wide row, set `crossRatioWidth(0.004)`.** The stroke scales with the row's width, and at the default 0.05 the slash fills the row as a solid bar.
- It only takes LaTeX objects. For a `TextMathObject`, build the same slash and draw it yourself:

```java
Shape x = CrossOutMathElements.buildCrossShape(t.getBoundingBox(), 0.004).setColor("#E53935").setLayer(1);
```

- Avoid `Commands.crossOut`: its red X stays on stage after the crossed-out object is gone (see `known-bugs.md`).

## Rearranging an equation

`StarterScene.matchingTransform` morphs one formula into another. Each symbol glides to the same symbol in the new formula, and anything without a partner fades out or in:

```java
LatexMathObject from = LatexMathObject.make("$a+b=c$").scale(0.6), to = LatexMathObject.make("$a=c-b$").scale(0.6);
to.moveTo(from.getCenter());
add(from);
playAnimation(matchingTransform(LONG, from, to));    // afterwards from is gone, to is on stage
```

- Repeated symbols pair up in order: the first `x` goes to the first `x`. To override one, call `tr.map(i, j)` on the result before playing it. Glyph indices count every drawn symbol from 0, left to right.
- `tr.map(i, j).addJumpEffect(0.2)` makes one glyph hop over the others. Use it for the term that changes sides.
- Both formulas must be LaTeX.

## Sizes

| role | TextMathObject height | LatexMathObject scale |
|---|---|---|
| title | 0.092 | 0.55 |
| labels in a diagram, next to big shapes | 0.065–0.075 | 0.40–0.45 |
| body, labels | 0.058 | 0.35 |
| **minimum readable** | 0.050 | 0.30 |

**On 9:16, use about 2.5 times these sizes.** A phone is held closer, but its frame is much smaller, so 0.058 is too small to read. `StarterScene` has `V_TITLE` 0.23, `V_BODY` 0.145 and `V_SMALL` 0.125, the vertical minimum. At `V_BODY` a line holds about 49 characters across the 3.22-unit vertical safe width. At `V_TITLE` it holds about 29, so a headline usually takes two lines. LaTeX scales go up by the same factor: about 1.4 for a title, 0.9 for body and 0.75 at the minimum. That keeps formulas in proportion with the `V_` text. Fractions draw their numerator and denominator smaller, so check them in the preview.

Never go below the minimum. If something doesn't fit, cut words, wrap or split the beat. That includes scaling a whole row or group down to fit: its text shrinks with it.

## Predicting width before you place it

`width ≈ characters × size × k`, where size is the height for `TextMathObject` and the scale for `LatexMathObject`.

| string kind | k, TextMathObject (per unit height) | k, LatexMathObject (per unit scale) |
|---|---|---|
| short mixed case / digits | 0.48 | 0.095 |
| sentences | 0.45 | 0.09 |
| ALL CAPS | 0.63 | 0.13 |

These k values sit near the measured maximum on purpose. The estimate comes out 0–12% wider than the real text, so a row that passes the check really fits.

Worked example: at body size (0.058), a 40-character sentence is about 40 × 0.058 × 0.45 ≈ 1.04 units wide. The usable width is 3.92, so about 150 characters fit on one line.

The bounding box is known as soon as the object is constructed, so measure it to be exact. No `add()` is needed:

```java
double w = TextMathObject.make(s, 0.058).setFont("Arial").getBoundingBox().getWidth();
```

## Wrapping a paragraph

Neither class wraps. Fill each line up to the width you have, then start a new object:

```java
List<TextMathObject> lines = new ArrayList<>();
StringBuilder cur = new StringBuilder();
for (String word : paragraph.split(" ")) {
    String trial = cur.isEmpty() ? word : cur + " " + word;
    if (!cur.isEmpty() && text(trial, BODY).getWidth() > maxWidth) {
        lines.add(text(cur.toString(), BODY));
        cur = new StringBuilder(word);
    } else cur = new StringBuilder(trial);
}
lines.add(text(cur.toString(), BODY));
```

Then stack the lines with `LayoutType.LLOWER` (see `layout.md`). Left-align body text; don't centre multi-line paragraphs.

Example: `examples/TextBasics.java`.
