package BsK.client.ui.component.QueueViewPage;

import lombok.extern.slf4j.Slf4j;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The spoken call "Mời số 15 vào phòng số 2" for the waiting room. It is put together from the clips in assets/audio:
 * chime.wav, so_001.wav to so_200.wav and phong_1.wav to phong_3.wav.
 */
@Slf4j
public final class CallVoice {
    private static final String CLIPS = "/assets/audio/";

    // One thread: when two rooms call at the same moment, the second call waits for the first to end
    private static final ExecutorService SPEAKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "call-voice");
        t.setDaemon(true);
        return t;
    });
    /** Goes up with every stop. A call that was made before the last stop is not spoken any more. */
    private static final AtomicInteger STOPS = new AtomicInteger();

    private CallVoice() {}

    /** Speaks the call and returns at once. Without a sound card nothing is heard; the TV works as before. */
    public static void call(int number, int room) {
        int stops = STOPS.get();
        SPEAKER.execute(() -> {
            if (stops != STOPS.get()) {
                return;
            }
            try (AudioInputStream audio = announcement(number, room)) {
                play(audio, stops);
            } catch (Exception e) {
                log.warn("Could not speak the call of number {} into room {}", number, room, e);
            }
        });
    }

    /** Ends the call that is being spoken and forgets the ones that wait. */
    public static void stop() {
        STOPS.incrementAndGet();
    }

    /** Chime, number and room as one sound. Only the chime if there is no clip for the number or the room. */
    public static AudioInputStream announcement(int number, int room) throws IOException, UnsupportedAudioFileException {
        URL chimeClip = clip("chime");
        URL numberClip = clip(String.format("so_%03d", number));
        URL roomClip = clip("phong_" + room);
        boolean complete = numberClip != null && roomClip != null;

        AudioFormat format = null; // the same for all clips
        ByteArrayOutputStream sound = new ByteArrayOutputStream();
        for (URL url : complete ? List.of(chimeClip, numberClip, roomClip) : List.of(chimeClip)) {
            try (AudioInputStream clip = AudioSystem.getAudioInputStream(url)) {
                format = clip.getFormat();
                clip.transferTo(sound);
            }
        }
        byte[] bytes = sound.toByteArray();
        return new AudioInputStream(new ByteArrayInputStream(bytes), format, bytes.length / format.getFrameSize());
    }

    private static URL clip(String name) {
        return CallVoice.class.getResource(CLIPS + name + ".wav");
    }

    /** Returns when the sound has ended or was stopped. */
    private static void play(AudioInputStream audio, int stops) throws Exception {
        try (SourceDataLine line = AudioSystem.getSourceDataLine(audio.getFormat())) {
            line.open(audio.getFormat());
            line.start();
            byte[] buffer = new byte[8192];
            for (int n; (n = audio.read(buffer)) > 0; ) {
                if (stops != STOPS.get()) {
                    return;
                }
                line.write(buffer, 0, n);
            }
            line.drain();
        }
    }
}
