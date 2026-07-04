package info.kgeorgiy.ja.kamaletdinov.hello;

import info.kgeorgiy.java.advanced.hello.NewHelloServer;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

public class HelloUDPServer implements NewHelloServer {

    ExecutorService responseService;
    ExecutorService listeners;
    boolean running = false;
    List<DatagramSocket> sockets;


    private static class Responder implements IResponder {
        DatagramPacket request;
        DatagramSocket socket;


        Responder(DatagramSocket socket, DatagramPacket request, String responseFormat) {
            String req = new String(request.getData(), request.getOffset(), request.getLength(), StandardCharsets.UTF_8);
            byte[] data = responseFormat.replace("%%", req).getBytes(StandardCharsets.UTF_8);
            this.request = new DatagramPacket(data, data.length, request.getSocketAddress());
            this.socket = socket;
        }

        @Override
        public void respond() throws IOException {
            socket.send(request);
        }

    }

    @Override
    public void start(int threads, Map<Integer, String> map) {
        if (running) {
            throw new IllegalStateException("running already");
        }
        running = true;
        if (map.isEmpty()) {
            return;
        }
        sockets = new ArrayList<>();
        BlockingQueue<IResponder> queue = new LinkedBlockingQueue<>();
        listeners = Executors.newFixedThreadPool(map.size());
        for (Map.Entry<Integer, String> entry : map.entrySet()) {
            DatagramSocket socket;
            try {
                socket = new DatagramSocket(entry.getKey());
                socket.setSoTimeout(HelloUtils.TIMEOUT);
            } catch (SocketException e) {
                continue;
            }
            sockets.add(socket);
            listeners.submit(() -> {
                byte[] buffer;
                try {
                    buffer = new byte[socket.getReceiveBufferSize()];
                } catch (SocketException e) {
                    System.err.println("error while getting buffer size: " + e.getMessage());
                    return;
                }
                DatagramPacket response = new DatagramPacket(buffer, buffer.length);
                while (!socket.isClosed() && !Thread.currentThread().isInterrupted()) {
                    try {
                        response.setLength(buffer.length);

                        socket.receive(response);
                        queue.put(new Responder(socket, response, entry.getValue()));
                    } catch (SocketTimeoutException _) {

                    } catch (IOException e) {
                        System.err.println(e.getMessage());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
        }

        responseService = Executors.newFixedThreadPool(threads);

        for (int t = 0; t < threads; t++) {
            responseService.submit(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        IResponder responder = queue.take();
                        responder.respond();
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();

                    } catch (IOException e) {
                        System.err.println(e.getMessage());
                    }
                }
            });
        }

    }

    @Override
    public void close() {
        if (running) {
            if (sockets != null) {
                for (DatagramSocket socket : sockets) {
                    socket.close();
                }
            }

            if (listeners != null) listeners.close();
            if (responseService != null) responseService.shutdownNow();
        } else {
            throw new IllegalStateException("already closed");
        }
    }


}
