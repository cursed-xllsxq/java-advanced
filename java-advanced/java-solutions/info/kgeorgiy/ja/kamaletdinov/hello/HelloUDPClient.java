package info.kgeorgiy.ja.kamaletdinov.hello;

import info.kgeorgiy.java.advanced.hello.HelloClient;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HelloUDPClient implements HelloClient {

    @Override
    public void run(String host, int port, String prefix, int requests, int threads) {

        InetSocketAddress inetSocketAddress;
        try {
            inetSocketAddress = new InetSocketAddress(InetAddress.getByName(host), port);
        } catch (UnknownHostException e) {
            return;
        }

        ExecutorService executorService = Executors.newFixedThreadPool(threads);
        for (int id = 1; id <= threads; id++) {
            int finalId = id;
            executorService.submit(() -> receiveAndRespond(prefix, requests, finalId, inetSocketAddress));

        }
        executorService.close();
    }

    private static void receiveAndRespond(String prefix, int requests, int finalId, InetSocketAddress inetSocketAddress) {
        try (DatagramSocket datagramSocket = new DatagramSocket()) {
            datagramSocket.setSoTimeout(HelloUtils.TIMEOUT);

            DatagramPacket response = new DatagramPacket(new byte[datagramSocket.getReceiveBufferSize()], datagramSocket.getReceiveBufferSize());
            for (int t = 1; t <= requests; t++) {
                String request = HelloUtils.getRequest(prefix, t, finalId);
                byte[] requestData = request.getBytes(StandardCharsets.UTF_8);
                DatagramPacket sendPacket = new DatagramPacket(
                        requestData,
                        requestData.length,
                        inetSocketAddress
                );

                while (true) {
                    try {
                        datagramSocket.send(sendPacket);
                        datagramSocket.receive(response);
                        if (HelloUtils.isMessageValid(response.getData(), response.getOffset(), response.getLength(), finalId, t)) {
                            break;
                        }


                    } catch (IOException e) {
                        System.err.println(e.getMessage());
                    }
                }
            }


        } catch (SocketException e) {
            System.err.println(e.getMessage());
        }
    }


    // :NOTE: main
}