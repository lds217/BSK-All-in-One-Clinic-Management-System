package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.client.ui.component.QueueViewPage.CallVoice;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The spoken call, put together from the clips in assets/audio. */
class CallVoiceTest {
  private static byte[] samples(int number, int room) throws Exception {
    try (AudioInputStream audio = CallVoice.announcement(number, room)) {
      byte[] samples = audio.readAllBytes();
      assertEquals(samples.length, audio.getFrameLength() * audio.getFormat().getFrameSize());
      return samples;
    }
  }

  private static byte[] clips(String... names) throws Exception {
    ByteArrayOutputStream samples = new ByteArrayOutputStream();
    for (String name : names) {
      try (AudioInputStream clip = AudioSystem.getAudioInputStream(CallVoice.class.getResource("/assets/audio/" + name + ".wav"))) {
        clip.transferTo(samples);
      }
    }
    return samples.toByteArray();
  }

  @Test
  @DisplayName("a call is the chime, then the number, then the room, for 1 to 200 and rooms 1 to 3")
  void wholeCall() throws Exception {
    for (int number = 1; number <= 200; number++) {
      for (int room = 1; room <= 3; room++) {
        byte[] expected = clips("chime", String.format("so_%03d", number), "phong_" + room);
        assertArrayEquals(expected, samples(number, room), number + " into room " + room);
      }
    }
  }

  @Test
  @DisplayName("calls made at the same moment are spoken one after the other, in order and complete")
  void queued() throws Exception {
    try (SilentSoundCard card = new SilentSoundCard()) {
      CallVoice.call(7, 1);
      CallVoice.call(15, 2);
      CallVoice.call(7, 1); // called again: spoken again
      card.release(3);
      List<byte[]> heard = card.awaitSounds(3);
      assertEquals(3, heard.size());
      assertArrayEquals(samples(7, 1), heard.get(0));
      assertArrayEquals(samples(15, 2), heard.get(1));
      assertArrayEquals(samples(7, 1), heard.get(2));
      assertEquals(1, card.mostAtOnce());
    }
  }

  @Test
  @DisplayName("stopping ends the current call and forgets the waiting one; later calls are spoken again")
  void stopped() throws Exception {
    try (SilentSoundCard card = new SilentSoundCard()) {
      card.holdWrites();
      CallVoice.call(7, 1);
      assertTrue(card.started.tryAcquire(10, TimeUnit.SECONDS));
      CallVoice.call(15, 2);
      CallVoice.stop();
      CallVoice.call(200, 2);
      card.continueWrites();
      card.release(3);
      List<byte[]> heard = card.awaitSounds(2);
      assertEquals(2, heard.size());
      byte[] seven = samples(7, 1);
      assertTrue(heard.get(0).length < seven.length / 2, "7 ends early");
      assertArrayEquals(Arrays.copyOf(seven, heard.get(0).length), heard.get(0));
      assertArrayEquals(samples(200, 2), heard.get(1));
    }
  }

  @Test
  @DisplayName("without a clip for the number or the room only the chime is heard")
  void onlyChime() throws Exception {
    byte[] chime = clips("chime");
    for (int[] call : List.of(new int[] {201, 2}, new int[] {0, 2}, new int[] {-1, 2}, new int[] {15, 4})) {
      assertArrayEquals(chime, samples(call[0], call[1]), call[0] + " into room " + call[1]);
    }
  }
}
