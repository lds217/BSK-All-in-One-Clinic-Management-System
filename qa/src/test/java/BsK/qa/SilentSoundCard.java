package BsK.qa;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.spi.MixerProvider;

/** Takes the place of the sound card while it is open: nothing is heard, and a test sees what was played. */
class SilentSoundCard implements AutoCloseable {
  private static final String PROPERTY = SourceDataLine.class.getName();
  private static volatile SilentSoundCard current;

  /** One permit for each sound that has begun. */
  final Semaphore started = new Semaphore(0);
  private final Semaphore mayEnd = new Semaphore(0);
  private final Semaphore mayWrite = new Semaphore(1);
  private final BlockingQueue<byte[]> sounds = new LinkedBlockingQueue<>();
  private final AtomicInteger open = new AtomicInteger();
  private final AtomicInteger mostOpen = new AtomicInteger();

  SilentSoundCard() {
    current = this;
    System.setProperty(PROPERTY, Provider.class.getName());
  }

  @Override
  public void close() {
    mayWrite.release(100);
    mayEnd.release(100);
    System.clearProperty(PROPERTY);
  }

  /** Each sound lasts until it is released. */
  void release(int sounds) {
    mayEnd.release(sounds);
  }

  int mostAtOnce() {
    return mostOpen.get();
  }

  /** The next sounds stay at their first piece until {@link #continueWrites()}. */
  void holdWrites() throws InterruptedException {
    mayWrite.acquire();
  }

  void continueWrites() {
    mayWrite.release();
  }

  /** What was played, in the order the sounds ended. One more than expected if there is one. */
  List<byte[]> awaitSounds(int expected) throws InterruptedException {
    List<byte[]> result = new ArrayList<>();
    for (int i = 0; i <= expected; i++) {
      byte[] sound = sounds.poll(i < expected ? 10_000 : 300, TimeUnit.MILLISECONDS);
      if (sound == null) {
        break;
      }
      result.add(sound);
    }
    return result;
  }

  private SourceDataLine line() {
    ByteArrayOutputStream sound = new ByteArrayOutputStream();
    return proxy(SourceDataLine.class, (self, method, args) -> {
      switch (method.getName()) {
        case "start" -> {
          mostOpen.accumulateAndGet(open.incrementAndGet(), Math::max);
          started.release();
        }
        case "write" -> {
          mayWrite.acquire();
          mayWrite.release();
          sound.write((byte[]) args[0], (int) args[1], (int) args[2]);
          return args[2];
        }
        case "drain" -> mayEnd.acquire();
        case "close" -> {
          open.decrementAndGet();
          sounds.add(sound.toByteArray());
        }
        default -> { }
      }
      return null;
    });
  }

  private static <T> T proxy(Class<T> type, InvocationHandler handler) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader() == null ? SilentSoundCard.class.getClassLoader()
        : type.getClassLoader(), new Class<?>[] {type}, handler));
  }

  /** Found by Java Sound through META-INF/services, and used only while a test has set the property. */
  public static class Provider extends MixerProvider {
    private static final Mixer.Info INFO = new Mixer.Info("silent", "BSK", "for tests", "1") { };

    @Override
    public Mixer.Info[] getMixerInfo() {
      return new Mixer.Info[] {INFO};
    }

    @Override
    public Mixer getMixer(Mixer.Info info) {
      if (!INFO.equals(info)) {
        throw new IllegalArgumentException("not this one");
      }
      return proxy(Mixer.class, (self, method, args) -> switch (method.getName()) {
        case "getMixerInfo" -> INFO;
        case "isLineSupported" -> System.getProperty(PROPERTY) != null;
        case "getMaxLines" -> -1;
        case "getLine" -> current.line();
        default -> null;
      });
    }
  }
}
