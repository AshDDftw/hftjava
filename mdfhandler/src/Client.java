import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

public class Client {

    SocketChannel client;
    ByteBuffer buffer;

    int clientId;
    long sequence = 0;

    MockOrderGenerator generator =
            new MockOrderGenerator();

    StrategyEngine strategy =
            new StrategyEngine();

    public Client(int id){

        this.clientId = id;

        try {

            client = SocketChannel.open(
                    new InetSocketAddress("localhost",8080));

            client.configureBlocking(false);

            buffer = ByteBuffer.allocate(256);

        }catch(Exception e){
            throw new RuntimeException(e);
        }
    }


    public void sendMessage(){

        Order o = generator.generate(2);

        try{

            buffer.clear();

            buffer.putInt(0);
            buffer.putInt(clientId);
            buffer.putLong(sequence);
            buffer.putLong(System.nanoTime());

            buffer.putLong(o.orderId);
            buffer.put(o.side==Side.BUY?(byte)1:(byte)0);
            buffer.putDouble(o.price);
            buffer.putInt(o.qty);

            buffer.flip();

            client.write(buffer);

            sequence++;

        }catch(IOException e){
            e.printStackTrace();
        }
    }


    public boolean receiveMessage(){

        try{

            buffer.clear();

            int r = client.read(buffer);

            if(r <= 0) return false;

            buffer.flip();

            int type = buffer.getInt();

            if(type == 0){

                long ts = buffer.getLong();
                long orderId = buffer.getLong();
                byte side = buffer.get();
                double price = buffer.getDouble();
                int qty = buffer.getInt();

                Order update = new Order(
                        orderId,
                        side==1?Side.BUY:Side.SELL,
                        price,
                        qty
                );

                strategy.onUpdate(update);

//                return true;
            }

        }catch(Exception e){
            e.printStackTrace();

        }
        return true;
    }
}