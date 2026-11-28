// ============================================================================
//  Audio.java  -  music and sound effects
// ============================================================================
//  Java's built-in sound system (javax.sound.sampled) can only play raw audio
//  like .wav files. It can't read .mp3. So for mp3s we use JLayer
//  (lib/jlayer-1.0.1.jar), a small free mp3 DECODER: it turns mp3 data into raw
//  sound samples, and then Java's own sound system plays those samples.
//
//  Two kinds of sound:
//    * Sound effects (death sounds): short, so we decode them fully into memory
//      once and play them with a "Clip" (like CMU's Sound().play()).
//    * Music: minutes long, so a background THREAD decodes it bit by bit and
//      feeds it to the speakers ("streaming").
//
//  A THREAD is a second line of code running at the same time as the game, so
//  feeding the speakers never freezes the game loop.
//
//  If a file is missing or there are no speakers, the game keeps running silently.
// ============================================================================

package darkmoon;

import java.io.BufferedInputStream;     // makes file reading faster
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;   // a growable list of bytes in memory
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;             // ArrayList = Python's list
import java.util.List;
import java.util.Random;
import javax.sound.sampled.AudioFormat;       // describes raw audio (rate, channels...)
import javax.sound.sampled.AudioInputStream;  // a stream of raw audio
import javax.sound.sampled.AudioSystem;       // entry point to Java's sound system
import javax.sound.sampled.Clip;              // a short sound loaded into memory
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;    // a "pipe" to the speakers we write into
// These four come from the JLayer jar, not from Java itself:
import javazoom.jl.decoder.Bitstream;         // reads mp3 frames from a file
import javazoom.jl.decoder.Decoder;           // turns an mp3 frame into samples
import javazoom.jl.decoder.Header;            // info about one mp3 frame
import javazoom.jl.decoder.SampleBuffer;      // the decoded samples

public final class Audio {

    /** The death sounds from the original game; one plays at random when you die. */
    private static final String[] DEATH_SOUNDS = {
        "Deepwoken Wipe.mp3",
        "GTA V Wasted Busted.mp3",
        "retired-sfxasb.mp3",
        "geometry-dash-death-sound-effect.mp3",
        "undertale-soul-shatter.mp3",
        "Minecraft-death-sound.mp3",
    };

    private static final Random RNG = new Random();
    private static List<Clip> death_clips;

    /** Start loading the death sounds in the background so the first death isn't laggy. */
    public static void preload() {
        // "Audio::death_clips" is a METHOD REFERENCE: shorthand for
        // "() -> death_clips()". The new thread runs that method.
        Thread t = new Thread(Audio::death_clips, "DarkMoon-sfx-load");
        t.setDaemon(true);   // daemon = don't keep the program alive just for this thread
        t.start();
    }

    private static synchronized List<Clip> death_clips() {
        if (death_clips == null) {
            death_clips = new ArrayList<>();
            for (String name : DEATH_SOUNDS) {
                Clip c = load_clip(Assets.file("audio/sfx/" + name));
                if (c != null) death_clips.add(c);
            }
        }
        return death_clips;
    }

    /** Like random.choice(death_sounds).play() in the original. */
    public static void play_random_death_sound() {
        List<Clip> clips = death_clips();
        if (clips.isEmpty()) return;
        Clip clip = clips.get(RNG.nextInt(clips.size()));   // nextInt(n) = 0..n-1
        clip.stop();
        clip.setFramePosition(0);   // rewind
        clip.start();
    }

    private static Clip load_clip(File f) {
        try {
            AudioInputStream in;
            if (is_mp3(f)) {
                ByteArrayOutputStream pcm = new ByteArrayOutputStream();
                AudioFormat format = decode_whole_mp3(f, pcm);
                if (format == null) return null;
                byte[] data = pcm.toByteArray();
                in = new AudioInputStream(new ByteArrayInputStream(data), format, data.length / format.getFrameSize());
            } else {
                in = AudioSystem.getAudioInputStream(new BufferedInputStream(new FileInputStream(f)));
            }
            try (AudioInputStream stream = in) {
                Clip clip = AudioSystem.getClip();
                clip.open(stream);
                return clip;
            }
        } catch (Exception e) {
            System.err.println("[Dark Moon] Couldn't load sound " + f + ": " + e.getMessage());
            return null;
        }
    }

    private static boolean is_mp3(File f) { return f.getName().toLowerCase().endsWith(".mp3"); }

    /** "16-bit, little-endian, signed" raw audio: the format speakers understand. */
    private static AudioFormat pcm_format(float rate, int channels) {
        return new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, channels, channels * 2, rate, false);
    }

    /** Copies decoded samples (16-bit numbers) into bytes, low byte first. */
    private static int to_bytes(SampleBuffer samples, byte[] dest) {
        short[] values = samples.getBuffer();   // short = 16-bit whole number
        int count = samples.getBufferLength();
        for (int i = 0; i < count; i++) {
            dest[2 * i] = (byte) values[i];             // low 8 bits
            dest[2 * i + 1] = (byte) (values[i] >> 8);  // high 8 bits (">>" shifts bits right)
        }
        return count * 2;
    }

    /** Decodes a whole (short) mp3 into "out"; returns its format. */
    private static AudioFormat decode_whole_mp3(File f, ByteArrayOutputStream out) throws Exception {
        // "throws Exception" = this method may raise an error; the caller must handle it.
        try (InputStream in = new BufferedInputStream(new FileInputStream(f))) {
            Bitstream mp3 = new Bitstream(in);
            Decoder decoder = new Decoder();
            AudioFormat format = null;
            byte[] bytes = new byte[2 * 2 * 1152 * 2];   // room for one decoded frame
            Header frame;
            // "(frame = mp3.readFrame()) != null" reads the next frame AND checks
            // it isn't the end of the file, in one line.
            while ((frame = mp3.readFrame()) != null) {
                SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(frame, mp3);
                if (format == null) format = pcm_format(samples.getSampleFrequency(), samples.getChannelCount());
                out.write(bytes, 0, to_bytes(samples, bytes));
                mp3.closeFrame();
            }
            mp3.close();
            return format;
        }
    }

    // ------------------------------------------------------------------------
    //  Music: a song streamed on its own thread. A "static class" inside a class
    //  is just a class that lives inside another for neatness: Audio.Music.
    // ------------------------------------------------------------------------
    public static final class Music {
        private final File file;
        // "volatile" = this variable is shared between threads; always read the
        // latest value instead of a cached copy.
        private volatile boolean stopped;
        private volatile boolean paused;
        private volatile SourceDataLine line;
        private Thread thread;

        public Music(String relative_path) { this.file = Assets.file(relative_path); }

        public void play() {
            if (thread != null) return;   // already playing
            thread = new Thread(this::run, "DarkMoon-music");
            thread.setDaemon(true);
            thread.start();
        }

        public void pause() {
            paused = true;
            SourceDataLine l = line;
            if (l != null) l.stop();
        }

        public void resume() {
            paused = false;
            SourceDataLine l = line;
            if (l != null) l.start();
            // Wake the music thread up if it's waiting (see wait_while_paused).
            synchronized (this) { notifyAll(); }
        }

        public void stop() {
            stopped = true;
            SourceDataLine l = line;
            if (l != null) {
                l.stop();
                l.flush();   // throw away anything not played yet
            }
            synchronized (this) { notifyAll(); }
        }

        /**
         * How far into the song the speakers are, in seconds, or -1 if the song
         * isn't playing (missing file, no speakers). GameScreen uses this to keep
         * the stage timer locked to the music.
         */
        public double position_seconds() {
            SourceDataLine l = line;
            if (l == null) return -1;
            return l.getMicrosecondPosition() / 1_000_000.0;
        }

        /** Sleeps while paused. Returns false once the song is stopped. */
        private boolean wait_while_paused() throws InterruptedException {
            synchronized (this) {
                while (paused && !stopped) wait();   // wait() sleeps until notifyAll()
            }
            return !stopped;
        }

        private SourceDataLine open_line(AudioFormat format) throws Exception {
            SourceDataLine l = (SourceDataLine) AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, format));
            // Buffer of 1/4 second: small enough that pausing feels instant.
            l.open(format, (int) format.getSampleRate() * format.getFrameSize() / 4);
            line = l;
            if (!paused) l.start();
            return l;
        }

        /** Runs on the music thread: decode a bit, send it to the speakers, repeat. */
        private void run() {
            if (!file.isFile()) {
                System.err.println("[Dark Moon] Song not found: " + file.getAbsolutePath());
                return;
            }
            SourceDataLine l = null;
            try {
                if (is_mp3(file)) {
                    try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
                        Bitstream mp3 = new Bitstream(in);
                        Decoder decoder = new Decoder();
                        byte[] bytes = new byte[2 * 2 * 1152 * 2];
                        Header frame;
                        while (wait_while_paused() && (frame = mp3.readFrame()) != null) {
                            SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(frame, mp3);
                            if (l == null) l = open_line(pcm_format(samples.getSampleFrequency(), samples.getChannelCount()));
                            int n = to_bytes(samples, bytes);
                            mp3.closeFrame();
                            if (stopped) break;
                            l.write(bytes, 0, n);   // blocks until the speakers have room
                        }
                        mp3.close();
                    }
                } else {
                    // .wav (or other formats Java understands natively)
                    try (AudioInputStream raw = AudioSystem.getAudioInputStream(new BufferedInputStream(new FileInputStream(file)))) {
                        AudioFormat pcm = pcm_format(raw.getFormat().getSampleRate(), raw.getFormat().getChannels());
                        try (AudioInputStream in = AudioSystem.getAudioInputStream(pcm, raw)) {
                            l = open_line(pcm);
                            byte[] buffer = new byte[pcm.getFrameSize() * 2048];
                            int n;
                            while (wait_while_paused() && (n = in.read(buffer, 0, buffer.length)) > 0) {
                                l.write(buffer, 0, n);
                            }
                        }
                    }
                }
                if (l != null && !stopped) l.drain();   // let the last bit finish playing
            } catch (Exception e) {
                System.err.println("[Dark Moon] Couldn't play " + file + ": " + e.getMessage());
            } finally {
                // "finally" always runs, error or not (same as Python).
                if (l != null) l.close();
                line = null;
            }
        }
    }

    private Audio() { }
}
