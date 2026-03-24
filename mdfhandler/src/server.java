import java.io.*;
import java.net.InetSocketAddress;
import java.nio.*;
import java.nio.channels.*;
import java.util.*;

class ClientObject {

    int clientId = -1; // set after first message
    ByteBuffer buffer;

    long lastSeq = -1;

    ClientObject(ByteBuffer buffer) {
        this.buffer = buffer;
    }
}

public class server {

    // ===== stats =====
    static long lostMessages = 0;
    static long totalMessages = 0;
    static long totalLatency = 0;

    static long startTime = System.nanoTime();
    static long lastReport = System.nanoTime();

    public static void main(String args[]) throws IOException {

        Selector selector = Selector.open();

        ServerSocketChannel serverSocket = ServerSocketChannel.open();
        serverSocket.bind(new InetSocketAddress("localhost", 8080));
        serverSocket.configureBlocking(false);

        serverSocket.register(selector, SelectionKey.OP_ACCEPT);

        while (true) {

            selector.select();

            Iterator<SelectionKey> iter = selector.selectedKeys().iterator();

            while (iter.hasNext()) {

                SelectionKey key = iter.next();
                iter.remove();

                if (key.isAcceptable()) {
                    register(selector, serverSocket);
                }

                if (key.isReadable()) {
                    answerBack(key);
                }
            }
        }
    }

    private static void register(Selector selector, ServerSocketChannel serverSocket)
            throws IOException {

        SocketChannel client = serverSocket.accept();
        if (client == null) return;

        client.configureBlocking(false);

        ByteBuffer buffer = ByteBuffer.allocate(256);
        ClientObject co = new ClientObject(buffer);

        client.register(selector, SelectionKey.OP_READ, co);

        System.out.println("New connection accepted");
    }

    private static void answerBack(SelectionKey key) throws IOException {

        SocketChannel client = (SocketChannel) key.channel();
        ClientObject object = (ClientObject) key.attachment();

        ByteBuffer buffer = object.buffer;

        buffer.clear();

        int r = client.read(buffer);

        if (r == -1) {
            key.cancel();
            client.close();
            System.out.println("Closing client " + object.clientId);
            return;
        }

        buffer.flip();

        // ===== safety: check header =====
        if (buffer.remaining() < 24) return;

        int length = buffer.getInt();

        if (length < 24 || length > 256) return;

        int clientId = buffer.getInt();
        long seq = buffer.getLong();
        long timestamp = buffer.getLong();


        // set clientId once
        if (object.clientId == -1) {
            object.clientId = clientId;
            System.out.println("Registered clientId: " + clientId);
        }

        byte[] payload = new byte[length - 24];
        buffer.get(payload);

        String msg = new String(payload);

        System.out.println("client " + object.clientId + " : " + msg);

        // ===== latency =====
        long now = System.nanoTime();
        long latency = now - timestamp;

        totalLatency += latency;
        totalMessages++;

        // ===== loss detection (per client) =====
        if (object.lastSeq != -1 && seq != object.lastSeq + 1) {
            lostMessages += (seq - object.lastSeq - 1);
        }

        object.lastSeq = seq;

        // ===== reply =====
        buffer.clear();

        String reply = "replying to client " + object.clientId + "\n";

        buffer.put(reply.getBytes());
        buffer.flip();

        client.write(buffer);

        // ===== periodic stats =====
        long current = System.nanoTime();

        if ((current - lastReport) > 2_000_000_000L) {

            double seconds = (current - startTime) / 1e9;
            double throughput = totalMessages / seconds;
            double avgLatency = (totalLatency / (double) totalMessages) / 1000.0;

            System.out.println("\n===== FEED STATS =====");
            System.out.printf("messages received : %d\n", totalMessages);
            System.out.printf("messages lost     : %d\n", lostMessages);
            System.out.printf("throughput msg/s  : %.2f\n", throughput);
            System.out.printf("avg latency (us)  : %.2f\n", avgLatency);
            System.out.println("======================\n");

            lastReport = current;
        }
    }
}