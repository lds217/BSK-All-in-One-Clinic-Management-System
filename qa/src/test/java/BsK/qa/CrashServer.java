package BsK.qa;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Server in its own process, so that a test can kill it. Writes its port to the file "port". */
final class CrashServer {
  public static void main(String[] args) throws Exception {
    int port = TestServer.start();
    Files.writeString(Path.of("port.tmp"), "" + port);
    Files.move(Path.of("port.tmp"), Path.of("port"), StandardCopyOption.ATOMIC_MOVE);
    Thread.currentThread().join();
  }
}
