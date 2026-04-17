import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.util.*;

class ClientObject {
    int clientId = -1;
    ByteBuffer buffer;
    Queue<ByteBuffer> writeQueue = new ArrayDeque<>();
    long lastSeq = -1;

    ClientObject(ByteBuffer buffer){
        this.buffer = buffer;
    }
}

class ClientConnection {
    ClientObject co;
    SocketChannel channel;
}

public class Server {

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
                    answerBack(selector, key);
                }

                if (key.isWritable()) {

                    SocketChannel ch = (SocketChannel) key.channel();
                    ClientObject co = (ClientObject) key.attachment();

                    while (!co.writeQueue.isEmpty()) {

                        ByteBuffer buf = co.writeQueue.peek();

                        ch.write(buf);

                        if (buf.hasRemaining()) break;

                        co.writeQueue.poll();
                    }

                    if (co.writeQueue.isEmpty()) {
                        key.interestOps(SelectionKey.OP_READ);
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

        ByteBuffer buffer = ByteBuffer.allocate(1024);
        ClientObject co = new ClientObject(buffer);

        ClientConnection c = new ClientConnection();
        c.co = co;
        c.channel = socket;

        clients.add(c);

        socket.register(selector, SelectionKey.OP_READ, co);

        System.out.println("New connection accepted");
    }

    private static void answerBack(Selector selector, SelectionKey key) throws IOException {

        SocketChannel ch = (SocketChannel) key.channel();
        ClientObject co = (ClientObject) key.attachment();

        ByteBuffer buffer = co.buffer;

        int r = ch.read(buffer);

        if (r == -1) {
            key.cancel();
            ch.close();
            return;
        }

        buffer.flip();

        while (true) {

            if (buffer.remaining() < 4) break;

            buffer.mark();
            int length = buffer.getInt();

            if (buffer.remaining() < length - 4) {
                buffer.reset();
                break;
            }

            int clientId = buffer.getInt();
            long seq = buffer.getLong();
            long timestamp = buffer.getLong();

//            System.out.println(clientId + " " + seq + " " + timestamp);

            if (co.clientId == -1)
                co.clientId = clientId;

            long orderId = buffer.getLong();
            byte sideByte = buffer.get();

            Side side = (sideByte == 1) ? Side.BUY : Side.SELL;

            double price = buffer.getDouble();
            int qty = buffer.getInt();

            Order o = new Order(orderId, side, price, qty);

            Order broadcastOrder = engine.process(o);

            // ===== broadcast =====
            ByteBuffer msg = ByteBuffer.allocate(64);

            msg.putInt(0);
            msg.putLong(System.nanoTime());
            msg.putLong(broadcastOrder.orderId);
            msg.put(broadcastOrder.side == Side.BUY ? (byte)1 : (byte)0);
            msg.putDouble(broadcastOrder.price);
            msg.putInt(broadcastOrder.qty);

            msg.flip();

            for (ClientConnection c : clients) {
                c.co.writeQueue.add(msg.duplicate());

                SelectionKey k = c.channel.keyFor(selector);
                if (k != null)
                    k.interestOps(k.interestOps() | SelectionKey.OP_WRITE);
            }
        }

        buffer.compact();
    }
}