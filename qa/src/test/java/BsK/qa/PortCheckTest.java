package BsK.qa;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import BsK.server.Server;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PortCheckTest {

  /** Opened the way the server opens its port. */
  @Test
  void findsARunningServer() throws Exception {
    TestServer.start(); // the Server class reads its settings when it is first used
    var group = new NioEventLoopGroup(1);
    try {
      var channel = new ServerBootstrap().group(group).channel(NioServerSocketChannel.class)
          .childHandler(new ChannelInboundHandlerAdapter()).bind(new InetSocketAddress(0)).sync().channel();
      int port = ((InetSocketAddress) channel.localAddress()).getPort();
      assertTrue(Server.isPortUsed(port));

      channel.close().sync();
      group.shutdownGracefully(0, 5, TimeUnit.SECONDS).sync(); // only then the port is really free
      assertFalse(Server.isPortUsed(port), "free again after the server closed");
      assertFalse(Server.isPortUsed(port), "checking does not use the port itself");
    } finally {
      group.shutdownGracefully();
    }
  }
}
