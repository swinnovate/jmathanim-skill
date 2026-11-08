import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * A stand-in TTS command for the test suite: free, offline and deterministic. Writes a tone
 * lasting 0.3 s per word, so tests can predict clip lengths. Run as a single-file program:
 *     java tests/FakeTts.java TEXT_FILE OUT_WAV
 */
public class FakeTts {
    public static void main(String[] args) throws Exception {
        int words = Files.readString(Path.of(args[0])).trim().split("\s+").length;
        int rate = 22050, n = (int) (rate * 0.3 * words);
        byte[] b = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            short v = (short) (6000 * Math.sin(2 * Math.PI * 330 * i / rate));
            b[2 * i] = (byte) v;
            b[2 * i + 1] = (byte) (v >> 8);
        }
        AudioFormat fmt = new AudioFormat(rate, 16, 1, true, false);
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(b), fmt, n), AudioFileFormat.Type.WAVE, new File(args[1]));
    }
}
