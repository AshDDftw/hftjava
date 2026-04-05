import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.*;
import java.nio.channels.*;
import java.util.*;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Queue;

class ClientObject {

    int clientId = -1;

    ByteBuffer buffer;

    Queue<ByteBuffer> writeQueue =
            new ArrayDeque<>();

    long lastSeq = -1;

    ClientObject(ByteBuffer buffer){
        this.buffer = buffer;
    }
}

class ClientConnection{
    ClientObject co;
    SocketChannel channel;
}

public class Server {

    // ===== stats =====
    static long lostMessages = 0;
    static long totalMessages = 0;
    static long totalLatency = 0;

    static long startTime = System.nanoTime();
    static long lastReport = System.nanoTime();

    static MatchingEngine engine = new MatchingEngine();


    static List<ClientConnection> clients = new ArrayList<>();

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

                if (key.isWritable()) {
                    SocketChannel channel = (SocketChannel) key.channel();
                    ClientObject co = (ClientObject) key.attachment();

                    ByteBuffer buffer = co.writeQueue.peek();

                    channel.write(buffer);


                    if(!buffer.hasRemaining()){
                        co.writeQueue.poll();
                    }
                }
            }
        }
    }

    private static void register(Selector selector, ServerSocketChannel serverSocket)
            throws IOException {

        SocketChannel socket = serverSocket.accept();
        if (socket == null) return;

        socket.configureBlocking(false);

        ByteBuffer buffer = ByteBuffer.allocate(256);
        ClientObject co = new ClientObject(buffer);

        ClientConnection c = new ClientConnection();
        c.co = co;
        c.channel = socket;

        clients.add(c);

        socket.register(selector, SelectionKey.OP_READ, co);

        System.out.println("New connection accepted");
    }

    private static void answerBack(SelectionKey key) throws IOException {

        SocketChannel clientSocket = (SocketChannel) key.channel();
        ClientObject object = (ClientObject) key.attachment();

        ByteBuffer buffer = object.buffer;

        buffer.clear();

        int r = clientSocket.read(buffer);

        if (r == -1) {
            key.cancel();
            clientSocket.close();
            System.out.println("Closing ClientConnection " + object.clientId);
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

        long orderId = buffer.getLong();
        byte sideByte = buffer.get();

        Side side = (sideByte == 1) ? Side.BUY : Side.SELL;

        double price = buffer.getDouble();
        int qty = buffer.getInt();

        Order o = new Order(orderId, side, price, qty);

        Order broadcastOrder = engine.process(o);

        ByteBuffer broadcastBuffer = ByteBuffer.allocate(64);

        broadcastBuffer.putInt(0);
        broadcastBuffer.putLong(System.nanoTime());

        broadcastBuffer.putLong(broadcastOrder.orderId);
        broadcastBuffer.put(
                broadcastOrder.side==Side.BUY?(byte)1:(byte)0
        );

        broadcastBuffer.putDouble(broadcastOrder.price);
        broadcastBuffer.putInt(broadcastOrder.qty);

        broadcastBuffer.flip();

        for(ClientConnection c : clients){

            c.co.writeQueue.add(broadcastBuffer.duplicate());

            SelectionKey k = c.channel.keyFor(SpawnClient.selector);
            k.interestOps(k.interestOps() | SelectionKey.OP_WRITE);
        }
        System.out.println(
                "ClientConnection " + clientId +
                        " orderId=" + orderId +
                        " side=" + side +
                        " price=" + price +
                        " qty=" + qty
        );



        // ===== reply =====
        buffer.clear();

        String reply = "replying to ClientConnection " + object.clientId + "\n";

        buffer.put(reply.getBytes());
        buffer.flip();

        clientSocket.write(buffer);


    }
}