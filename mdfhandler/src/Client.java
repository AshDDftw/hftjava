import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.util.Timer;

public class Client {

    public SocketChannel client;
    public ByteBuffer buffer;

    public int clientId;
    int sequence = 0;


    MockOrderGenerator generator = new MockOrderGenerator();
    Timer t = new Timer();

    public Client(int clientId) {

        this.clientId = clientId;

        try {
            this.client = SocketChannel.open(new InetSocketAddress("localhost", 8080));
            this.client.configureBlocking(false);
            this.buffer = ByteBuffer.allocate(256);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void sendMessage() {




        Order o = generator.generate();

        String payload = "Order " + sequence + " from " + clientId;
        byte[] data = (o + payload).getBytes();

        int length = 4 + 8 + 8 + data.length;

        try {

            buffer.clear();

            buffer.putInt(length);
            buffer.putInt(clientId);
            buffer.putLong(sequence);
            buffer.putLong(System.nanoTime());
//            buffer.put(data);
            buffer.putLong(o.orderId);
            buffer.put(o.side == Side.BUY ? (byte)1 : (byte)0);
            buffer.putDouble(o.price);
            buffer.putInt(o.qty);

            buffer.flip();

            client.write(buffer);

            sequence++;

        } catch (IOException e) {
            System.out.println(e);
        }
    }

    public boolean receiveMessage() {

        try {

            buffer.clear();

            int r = client.read(buffer);

            if (r == -1) return false;

            if (r > 0) {
                System.out.println(new String(buffer.array(), 0, r));
            }

            return true;

        } catch (IOException e) {
            return false;
        }
    }
}