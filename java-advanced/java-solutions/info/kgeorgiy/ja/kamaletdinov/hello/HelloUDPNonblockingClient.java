package info.kgeorgiy.ja.kamaletdinov.hello;

import info.kgeorgiy.java.advanced.hello.HelloClient;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

import static java.nio.channels.SelectionKey.OP_READ;
import static java.nio.channels.SelectionKey.OP_WRITE;

public class HelloUDPNonblockingClient implements HelloClient {

    public static final byte[] RESPONSE = new byte[HelloUtils.CAPACITY];

    private static class Context {
        final int threadId;
        final int requests;
        final String prefix;

        int currentRequest = 1;

        final ByteBuffer buffer = ByteBuffer.allocateDirect(HelloUtils.CAPACITY);
        final ByteBuffer write = ByteBuffer.allocateDirect(HelloUtils.CAPACITY);

        Context(int threadId, int requests, String prefix) {
            this.threadId = threadId;
            this.requests = requests;
            this.prefix = prefix;
        }


        boolean finished() {
            return currentRequest > requests;
        }
    }

    @Override
    public void run(String host, int port, String prefix, int requests, int threads) {

        try (Selector selector = Selector.open()) {

            InetSocketAddress address = new InetSocketAddress(InetAddress.getByName(host), port);

            for (int i = 1; i <= threads; i++) {

                DatagramChannel channel = DatagramChannel.open();

                channel.configureBlocking(false);
                channel.connect(address);

                Context context = new Context(i, requests, prefix);

                channel.register(selector, OP_WRITE, context);
            }

            while (!selector.keys().isEmpty()) {

                if (selector.select(HelloUtils.TIMEOUT) == 0) {

                    for (SelectionKey key : selector.keys()) {
                        key.interestOps(OP_WRITE);
                    }

                    continue;
                }

                Iterator<SelectionKey> iterator = selector.selectedKeys().iterator();

                while (iterator.hasNext()) {

                    SelectionKey key = iterator.next();
                    iterator.remove();

                    try {

                        if (key.isWritable()) {
                            write(key);
                        }

                        if (key.isReadable()) {
                            read(key);
                        }

                    } catch (IOException e) {
                        close(key);
                    }
                }
            }

        } catch (IOException ignored) {
        }
    }

    private void write(SelectionKey key) throws IOException {

        DatagramChannel channel = (DatagramChannel) key.channel();

        Context context = (Context) key.attachment();

        context.write.clear();
        context.write.put(HelloUtils.getRequest(context.prefix, context.currentRequest, context.threadId).getBytes(StandardCharsets.UTF_8));
        context.write.flip();

        channel.write(context.write);

        key.interestOps(OP_READ);
    }

    private void read(SelectionKey key) throws IOException {

        DatagramChannel channel = (DatagramChannel) key.channel();

        Context context = (Context) key.attachment();

        context.buffer.clear();
        int read = channel.read(context.buffer);

        if (read <= 0) {
            return;
        }

        context.buffer.flip();
        int size = context.buffer.remaining();
        context.buffer.get(RESPONSE, 0, size);
        if (HelloUtils.isMessageValid(RESPONSE, 0, size, context.threadId, context.currentRequest)) {

            context.currentRequest++;

            if (context.finished()) {
                close(key);
            } else {
                key.interestOps(OP_WRITE);
            }

        } else {
            key.interestOps(OP_WRITE);
        }
    }

    private void close(SelectionKey key) throws IOException {
        key.cancel();
        key.channel().close();
    }
}