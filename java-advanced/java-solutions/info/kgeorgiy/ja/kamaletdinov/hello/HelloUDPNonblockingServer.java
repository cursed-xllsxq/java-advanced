package info.kgeorgiy.ja.kamaletdinov.hello;

import info.kgeorgiy.java.advanced.hello.NewHelloServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.Channel;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static java.nio.channels.SelectionKey.OP_READ;
import static java.nio.channels.SelectionKey.OP_WRITE;
import static java.nio.charset.StandardCharsets.UTF_8;

public class HelloUDPNonblockingServer implements NewHelloServer {
    ExecutorService responseBuilders;
    ExecutorService selectorThread;
    List<DatagramChannel> channels;
    ConcurrentLinkedQueue<Responder> responders = new ConcurrentLinkedQueue<>();
    Selector selector;
    boolean running = false;
    ConcurrentLinkedQueue<ByteBuffer> freeWriteBuffers = new ConcurrentLinkedQueue<>();
    ConcurrentLinkedQueue<ByteBuffer> freeReadBuffers = new ConcurrentLinkedQueue<>();

    Map<Integer, StringFormat> stringFormats = new HashMap<>();

    private static class StringFormat {

        private final byte[][] parts;

        StringFormat(String format) {
            String[] split = format.split("%%", -1);

            parts = new byte[split.length][];

            for (int i = 0; i < split.length; i++) {
                parts[i] = split[i].getBytes(UTF_8);
            }
        }

        void apply(ByteBuffer out, ByteBuffer request) {
            for (int i = 0; i < parts.length; i++) {
                out.put(parts[i]);
                if (i + 1 < parts.length) {
                    ByteBuffer duplicate = request.asReadOnlyBuffer();
                    duplicate.rewind();
                    out.put(duplicate);
                }
            }
            out.flip();
        }
    }

    private class Responder implements IResponder {
        ByteBuffer response;
        DatagramChannel channel;
        SocketAddress address;

        private Responder(ByteBuffer response, DatagramChannel channel, SocketAddress address) {
            this.address = address;
            this.response = response;
            this.channel = channel;
        }

        @Override
        public void respond() throws IOException {
            channel.send(response, address);
            freeWriteBuffers.add(response);
        }
    }

    @Override
    public void start(int threads, Map<Integer, String> map) {
        if (running) {
            throw new IllegalStateException("already running");
        }
        running = true;
        if (map.isEmpty()) {
            return;
        }
        responseBuilders = Executors.newFixedThreadPool(threads);
        selectorThread = Executors.newSingleThreadExecutor();
        channels = new ArrayList<>();
        try {
            selector = Selector.open();
            for (Map.Entry<Integer, String> entry : map.entrySet()) {
                configure(entry);
            }
        } catch (IOException e) {
            System.err.println(e.getMessage());
        }
        selectorThread.submit(this::selectorLoop);


    }

    private void configure(Map.Entry<Integer, String> entry) throws IOException {
        stringFormats.put(entry.getKey(), new StringFormat(entry.getValue()));

        freeReadBuffers.add(ByteBuffer.allocateDirect(HelloUtils.CAPACITY));
        freeWriteBuffers.add(ByteBuffer.allocateDirect(HelloUtils.CAPACITY));

        DatagramChannel channel = DatagramChannel.open();
        channel.configureBlocking(false);
        channel.bind(new InetSocketAddress(entry.getKey()));
        channels.add(channel);
        channel.register(selector, OP_READ | OP_WRITE, entry.getKey());
    }

    private void selectorLoop() {
        while (!Thread.currentThread().isInterrupted() && selector.isOpen()) {
            try {
                selector.select(HelloUtils.TIMEOUT);
                processKeys();
            } catch (IOException e) {
                System.err.println(e.getMessage());
            }
        }
    }

    private void processKeys() throws IOException {
        for (final Iterator<SelectionKey> i = selector.selectedKeys().iterator(); i.hasNext(); ) {
            final SelectionKey key = i.next();
            if (key.isReadable()) {
                receive(key);
            }
            if (key.isWritable()) {
                respond();
            }
            i.remove();
        }
    }

    private void respond() throws IOException {
        if (!responders.isEmpty()) {
            Responder responder = responders.poll();
            responder.respond();
        }
    }


    private void receive(SelectionKey key) throws IOException {
        ByteBuffer readBuffer = freeReadBuffers.poll();
        ByteBuffer writeBuffer = freeWriteBuffers.poll();
        if (readBuffer == null || writeBuffer == null) {
            if (readBuffer != null) freeReadBuffers.add(readBuffer);
            if (writeBuffer != null) freeWriteBuffers.add(writeBuffer);
            return;
        }
        readBuffer.clear();
        writeBuffer.clear();

        DatagramChannel channel = (DatagramChannel) key.channel();
        SocketAddress address = channel.receive(readBuffer);
        Integer port = (Integer) key.attachment();
        readBuffer.flip();

        responseBuilders.submit(() -> {
            stringFormats.get(port).apply(writeBuffer, readBuffer);
            freeReadBuffers.add(readBuffer);
            responders.add(new Responder(writeBuffer, channel, address));
        });

    }


    @Override
    public void close() {
        if (responseBuilders != null) responseBuilders.close();
        if (channels != null) {
            for (Channel channel : channels) {
                try {
                    channel.close();
                } catch (IOException e) {
                    System.err.println(e.getMessage());
                }
            }
        }
        if (selector != null) {
            try {
                selector.close();
            } catch (IOException e) {
                System.err.println(e.getMessage());
            }
        }
        if (selectorThread != null) selectorThread.close();
    }
}
