# BurnedCaptions.java

Draws the narration captions into a copy of the video when rendering with `-Dcaptions=burn`. `StarterScene` calls it after the render; scenes never call it.

Write the code block below to `src/main/java/starter/BurnedCaptions.java` in the user's project, exactly as it is. Copy it out programmatically, taking every line between the opening and closing fence, rather than retyping it: a dropped or changed line breaks every scene. The file must come out as 118 lines with SHA-256 `1bd5f1b59d79b956e972793449f935c19d5b7c7e746d673278524efeb3e7fc02`; if it doesn't, copy it again.

```java
package starter;

/**
 * Draws narration captions into a copy of the rendered video ({@code -Dcaptions=burn}). Pure Java:
 * it reads the video with the ffmpeg libraries JMathAnim already ships (JavaCV), draws each
 * frame's caption with Java 2D, and writes a new H.264 file with the same sound. Used by
 * {@link StarterScene}; scenes never call it directly.
 */
final class BurnedCaptions {
    private final java.util.List<long[]> cueTimes;
    private final java.util.List<String> cues;
    private int cueCursor;

    private BurnedCaptions(java.util.List<long[]> cueTimes, java.util.List<String> cues) {
        this.cueTimes = cueTimes;
        this.cues = cues;
    }

    /** Writes {@code out}: {@code video} with each cue drawn at the bottom, white on dark themes and dark on light ones. */
    static void burn(java.io.File video, java.io.File out, java.util.List<long[]> cueTimes, java.util.List<String> cues, boolean darkTheme) throws Exception {
        new BurnedCaptions(cueTimes, cues).write(video, out, darkTheme);
    }

    private void write(java.io.File video, java.io.File out, boolean darkTheme) throws Exception {
        System.out.println("Burning captions into media/" + out.getName() + " ...");
        long started = System.nanoTime();
        org.bytedeco.ffmpeg.global.avutil.av_log_set_level(org.bytedeco.ffmpeg.global.avutil.AV_LOG_ERROR);
        try (org.bytedeco.javacv.FFmpegFrameGrabber in = new org.bytedeco.javacv.FFmpegFrameGrabber(video);
             org.bytedeco.javacv.Java2DFrameConverter toImage = new org.bytedeco.javacv.Java2DFrameConverter();
             org.bytedeco.javacv.Java2DFrameConverter toFrame = new org.bytedeco.javacv.Java2DFrameConverter()) {
            in.start();
            int w = in.getImageWidth(), h = in.getImageHeight();
            try (org.bytedeco.javacv.FFmpegFrameRecorder rec = new org.bytedeco.javacv.FFmpegFrameRecorder(out, w, h, in.getAudioChannels())) {
                rec.setFormat("mp4");
                rec.setVideoCodec(org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_ID_H264);
                rec.setPixelFormat(org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_YUV420P);
                rec.setFrameRate(in.getFrameRate());
                rec.setVideoOption("crf", "18");
                rec.setVideoOption("preset", "medium");
                if (in.getAudioChannels() > 0) {
                    rec.setAudioCodec(org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_ID_AAC);
                    rec.setSampleRate(in.getSampleRate());
                    rec.setAudioBitrate(192_000);
                }
                rec.start();
                CaptionPainter painter = new CaptionPainter(w, h, darkTheme);
                org.bytedeco.javacv.Frame f;
                long frame = 0;
                while ((f = in.grab()) != null) {
                    if (f.image != null) {
                        long ms = Math.round(frame++ * 1000 / in.getFrameRate());
                        String text = captionAt(ms);
                        if (text != null) {
                            java.awt.image.BufferedImage img = toImage.convert(f);
                            painter.paint(img, text);
                            rec.record(toFrame.convert(img));
                        } else rec.record(f);
                    } else if (f.samples != null) rec.record(f);
                }
                rec.stop();
            }
        }
        System.out.printf("Captioned movie created at media/%s (%.0fs)%n", out.getName(), (System.nanoTime() - started) / 1e9);
    }

    /** The caption showing at {@code ms}, or null. Frames arrive in order, so a cursor walks the cues once. */
    private String captionAt(long ms) {
        while (cueCursor < cues.size() && cueTimes.get(cueCursor)[1] <= ms) cueCursor++;
        return cueCursor < cues.size() && cueTimes.get(cueCursor)[0] <= ms ? cues.get(cueCursor) : null;
    }

    /** Draws one caption line, outlined, centred at the bottom of a frame. */
    private static final class CaptionPainter {
        final java.awt.Font font;
        final java.awt.Color fill, edge;
        final java.awt.BasicStroke stroke;
        final int width, baseline;
        final double maxWidth;

        CaptionPainter(int w, int h, boolean dark) {
            boolean vertical = h > w;
            // Sized like subtitle renderers (libass) do it: ascent + descent = the text height. Java sizes
            // by the em square, which for Arial is about 10% larger. The caption line limits were measured at this size.
            double target = StarterScene.captionTextHeight(vertical) * h;
            java.awt.font.FontRenderContext frc = new java.awt.font.FontRenderContext(null, true, true);
            java.awt.Font em = new java.awt.Font(StarterScene.FONT, java.awt.Font.PLAIN, 100);
            java.awt.font.LineMetrics m = em.getLineMetrics("Ag", frc);
            font = em.deriveFont((float) (100 * target / (m.getAscent() + m.getDescent())));
            fill = dark ? java.awt.Color.WHITE : new java.awt.Color(0x20, 0x20, 0x20);
            edge = dark ? java.awt.Color.BLACK : java.awt.Color.WHITE;
            // The outline is drawn centred on the glyph edge, so half of it shows: 1/8 of the text height outside.
            stroke = new java.awt.BasicStroke((float) (target * 0.25), java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND);
            float descent = font.getLineMetrics("Ag", frc).getDescent();
            width = w;
            // Same side margins as the safe area: on 9:16 that keeps clear of the Shorts button rail.
            maxWidth = w * (vertical ? 1 - 2 * 0.0975 : 1 - 2 * 0.01) - target * 0.25;   // less the outline on both ends
            baseline = (int) Math.round(h - StarterScene.captionMargin(vertical) * h - descent);
        }

        void paint(java.awt.image.BufferedImage img, String text) {
            java.awt.Graphics2D g = img.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(java.awt.RenderingHints.KEY_STROKE_CONTROL, java.awt.RenderingHints.VALUE_STROKE_PURE);
            java.awt.font.TextLayout layout = new java.awt.font.TextLayout(text, font, g.getFontRenderContext());
            if (layout.getAdvance() > maxWidth)   // an unusually wide line: shrink it rather than run off the safe area
                layout = new java.awt.font.TextLayout(text, font.deriveFont((float) (font.getSize2D() * maxWidth / layout.getAdvance())), g.getFontRenderContext());
            float x = (float) ((width - layout.getAdvance()) / 2);
            java.awt.Shape glyphs = layout.getOutline(java.awt.geom.AffineTransform.getTranslateInstance(x, baseline));
            g.setColor(edge);
            g.setStroke(stroke);
            g.draw(glyphs);
            g.setColor(fill);
            g.fill(glyphs);
            g.dispose();
        }
    }

}
```
