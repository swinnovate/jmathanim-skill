# Coordinates and the safe area

## The view

On a 16:9 video the camera shows **x ∈ [−2, 2], y ∈ [−1.125, 1.125]**:
- The origin is the centre.
- y points **up**.
- Units are "math units", not pixels: 1 unit = 480 px at 1080p.

The width is always 4. The height follows the aspect ratio, so a 9:16 vertical video shows y ∈ [−3.56, 3.56]. Read the live rectangle instead of hard-coding it:

```java
Rect view = getMathView();     // view.xmin, view.xmax, view.ymin, view.ymax
```

## Vec and Point

- `Vec.to(x, y)` is a plain coordinate and is not drawable. Use it for positions, shifts and corners.
- `Point.at(x, y)` is a drawable dot. Only use it when you want to see a dot.

Read a shape's coordinates with `getBoundingBox()` or `getCenter()`. The two are read differently, and guessing gives a compile error:

| type | how to read it |
|---|---|
| `Rect` (from `getBoundingBox()`) | public fields: `r.xmin`, `r.xmax`, `r.ymin`, `r.ymax`; plus `getWidth()`, `getHeight()`, `getCenter()` |
| `Vec` (from `getCenter()`, `Vec.to`) and `Point` | methods: `v.getX()`, `v.getY()`. The fields are private, so `v.x` does not compile. `Vec` has `add()` but no multiply by a number: build the result, `Vec.to(p.getX() + k * u.getX(), p.getY() + k * u.getY())` |

Example: `examples/LayoutBasics.java`.

## Safe area

Keep all readable content inside this box:

| edge | limit | why |
|---|---|---|
| bottom | y ≥ −0.97 | player controls and subtitles cover roughly the bottom 6% of the frame |
| top | y ≤ 1.075 | room for the title with a 0.05 gap to the edge |
| left/right | \|x\| ≤ 1.96 | 2% side margin, so the usable width is 3.92 |

The bottom limit is the one that actually gets broken. When a block is too tall, shorten or rewrap the text. Don't let it sink below the line.

**Place against `safeArea()`, not the constants:** `title.align(safeArea(), AlignType.UPPER)`. It returns the live safe box for whatever view is on, 16:9 or 9:16. With `-Dcaptions=burn` its bottom also rises above the burned-in captions (`timing-and-beats.md`).

## Vertical shorts (9:16)

Render with `-Dvertical=true`. The view is 4 × 7.11, and one unit is 270 px on a 1080 × 1920 frame. YouTube Shorts draws over part of the video: a button rail on the right and the title and channel at the bottom. On a vertical view `safeArea()` clears them:

| edge | limit | why |
|---|---|---|
| left/right | \|x\| ≤ 1.61 | the Shorts button rail covers about 105 px on the right; the left gets the same margin |
| bottom | y ≥ −2.148 | title, channel and subscribe cover the bottom 19.8% |
| top | y ≤ 3.200 | the top bar covers about 5% |

**Centre the main content in the room under the heading.** The safe box is lopsided on purpose (5% off the top, 19.8% off the bottom), so its middle is 0.53 above the screen's. Put the heading at the top of the safe area, then centre the chart, diagram or card in what is left: `Rect room = Rect.make(safe.xmin, safe.ymin, safe.xmax, heading.getBoundingBox().ymin - 0.3); chart.stack().withDestinyAnchor(AnchorType.CENTER).toObject(room);`. Stacking it straight under the heading leaves the lower half of the screen empty. Content that fills the room needs neither.

So the safe box is 3.22 units (870 px) wide and **centred**. Keep the margin the same on both sides. A box that only cut the right side would put its centre left of the screen's centre, and every title, CTA, or centred group aligned to it would sit visibly left. Reels and TikTok cover more of the bottom (up to about 35%), and no platform publishes an official spec. If you cross-post, keep text higher still, and check the upload in each app's preview. Use the vertical text sizes in `text.md`. Example: `examples/VerticalShort.java`.

With `-Daudit=true`, `StarterScene` checks at every `endBeat()`. It prints an `AUDIT` line for every object outside these limits, for every pair of texts that overlap, and for text that is covered by a shape or has too little contrast with the shape behind it (`shapes-and-styling.md`). On a vertical video it uses the Shorts limits above.
